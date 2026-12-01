package br.unisc.monitoramento.sync;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.TimeUnit;

import br.unisc.monitoramento.data.FonteDados;
import br.unisc.monitoramento.data.local.AnaliseEntity;
import br.unisc.monitoramento.data.local.FilaDao;
import br.unisc.monitoramento.data.local.RegistroEntity;
import br.unisc.monitoramento.data.model.RegistroCampo.Status;
import br.unisc.monitoramento.data.model.Usuario;
import br.unisc.monitoramento.data.remote.SupabaseClient;
import br.unisc.monitoramento.data.repository.CatalogoRepository;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.data.repository.RoomRegistroRepository;

/** Envia a fila local quando há rede, mesmo com o app fechado (AM-04). */
public class SincronizacaoWorker extends Worker {

    private static final String NOME = "sincronizacao";

    public SincronizacaoWorker(@NonNull Context contexto, @NonNull WorkerParameters parametros) {
        super(contexto, parametros);
    }

    public static void agendar(Context contexto) {
        // APPEND garante que um registro salvo durante um envio também seja enviado.
        enfileirar(contexto, ExistingWorkPolicy.APPEND_OR_REPLACE);
    }

    /** Pedido manual: não espera o intervalo de uma nova tentativa agendada. */
    public static void agendarAgora(Context contexto) {
        enfileirar(contexto, ExistingWorkPolicy.REPLACE);
    }

    private static void enfileirar(Context contexto, ExistingWorkPolicy politica) {
        OneTimeWorkRequest pedido = new OneTimeWorkRequest.Builder(SincronizacaoWorker.class)
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build();
        WorkManager.getInstance(contexto).enqueueUniqueWork(NOME, politica, pedido);
    }

    @NonNull
    @Override
    public Result doWork() {
        Repositorios.iniciar(getApplicationContext());
        Usuario usuario = Repositorios.sessao().usuario();
        if (usuario == null) {
            return Result.success();
        }
        FilaDao dao = Repositorios.banco().fila();
        boolean repetir = false;

        for (RegistroEntity e : dao.doAutor(usuario.getId())) {
            Status status = Status.valueOf(e.status);
            if (status != Status.PENDENTE && status != Status.ENVIANDO) {
                continue;
            }
            marcar(dao, e, Status.ENVIANDO, null, e.versaoBase);
            try {
                enviar(dao, e);
            } catch (SupabaseClient.ErroHttp erro) {
                marcar(dao, e, Status.PENDENTE, erro.getMessage(), e.versaoBase);
                repetir |= erro.codigo >= 500;
            } catch (IOException semRede) {
                marcar(dao, e, Status.PENDENTE, "Sem conexão: " + semRede.getMessage(),
                        e.versaoBase);
                repetir = true;
            }
        }

        for (AnaliseEntity a : dao.analisesDoAutor(usuario.getId())) {
            if (a.sincronizado) {
                continue;
            }
            try {
                if (!Repositorios.modoDemo()) {
                    JsonObject json = CatalogoRepository.GSON.toJsonTree(a).getAsJsonObject();
                    json.remove("sincronizado");
                    Repositorios.cliente().inserir("analises_agua", json.toString());
                }
                a.sincronizado = true;
                dao.atualizarAnalise(a);
            } catch (SupabaseClient.ErroHttp erro) {
                repetir |= erro.codigo >= 500;
            } catch (IOException semRede) {
                repetir = true;
            }
        }
        return repetir ? Result.retry() : Result.success();
    }

    private static void marcar(FilaDao dao, RegistroEntity e, Status status, String erro, int versao) {
        Long quando = status == Status.SINCRONIZADO
                ? Long.valueOf(System.currentTimeMillis()) : e.sincronizadoEm;
        dao.marcar(e.uuidLocal, e.atualizadoEm, status.name(), erro, versao, quando);
    }

    private void enviar(FilaDao dao, RegistroEntity e) throws IOException {
        if (Repositorios.modoDemo()) {
            // Sem servidor: simula o aceite para demonstrar a fila.
            marcar(dao, e, Status.SINCRONIZADO, null, e.versaoBase + 1);
            return;
        }
        SupabaseClient cliente = Repositorios.cliente();
        String filtro = "&uuid_local=eq." + e.uuidLocal;
        List<RegistroRemoto> remotos = RegistroRemoto.buscar(cliente, filtro);
        RegistroRemoto remoto = remotos.isEmpty() ? null : remotos.get(0);

        RegraSincronizacao.Acao acao = RegraSincronizacao.decidir(
                remoto == null ? null : remoto.versao,
                remoto == null ? 0 : remoto.atualizadoEm,
                e.versaoBase, e.atualizadoEm);

        if (acao == RegraSincronizacao.Acao.CONFLITO) {
            marcar(dao, e, Status.CONFLITO, "O servidor tem uma versão mais nova.", e.versaoBase);
            return;
        }
        if (acao == RegraSincronizacao.Acao.JA_ENVIADO) {
            marcar(dao, e, Status.SINCRONIZADO, null, remoto.versao);
            return;
        }

        RegistroRemoto envio = CatalogoRepository.GSON.fromJson(
                CatalogoRepository.GSON.toJson(RoomRegistroRepository.paraModelo(e)),
                RegistroRemoto.class);
        envio.fotoPath = enviarFoto(cliente, e);
        JsonObject json = CatalogoRepository.GSON.toJsonTree(envio).getAsJsonObject();
        // Campos que o servidor controla.
        json.remove("versao");
        json.remove("sincronizado_em");
        json.remove("autor_id");

        if (acao == RegraSincronizacao.Acao.INSERIR) {
            cliente.inserir("registros_campo", json.toString());
            marcar(dao, e, Status.SINCRONIZADO, null, 1);
        } else {
            json.remove("autor_nome");
            List<RegistroRemoto> alterados = RegistroRemoto.lista(cliente.atualizar(
                    "/rest/v1/registros_campo?uuid_local=eq." + e.uuidLocal
                            + "&versao=eq." + e.versaoBase, json.toString()));
            if (alterados.isEmpty()) {
                marcar(dao, e, Status.CONFLITO, "O servidor recusou a atualização.", e.versaoBase);
            } else {
                marcar(dao, e, Status.SINCRONIZADO, null, alterados.get(0).versao);
            }
        }
    }

    /** Envia a foto antes do registro e devolve o caminho dela no Storage. */
    private String enviarFoto(SupabaseClient cliente, RegistroEntity e) throws IOException {
        if (e.fotoPath == null) {
            return null;
        }
        File arquivo = new File(e.fotoPath);
        if (!arquivo.isAbsolute()) {
            return e.fotoPath; // já é um caminho do Storage
        }
        if (!arquivo.exists()) {
            return null;
        }
        // O nome do arquivo é único por foto; reenviar a mesma não duplica.
        String destino = "fotos/" + e.projetoId + "/" + e.uuidLocal + "/" + arquivo.getName();
        try (InputStream in = new FileInputStream(arquivo)) {
            cliente.enviarArquivo(destino, FonteDados.bytes(in), "image/jpeg");
        }
        return destino;
    }
}
