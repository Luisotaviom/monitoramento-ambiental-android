package br.unisc.monitoramento.data.repository;

import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.Sessao;
import br.unisc.monitoramento.data.Tarefas;
import br.unisc.monitoramento.data.local.FilaDao;
import br.unisc.monitoramento.data.local.RegistroEntity;
import br.unisc.monitoramento.data.model.RegistroCampo;

/** Fila local em Room. Cada gravação pede uma sincronização. */
public class RoomRegistroRepository implements RegistroCampoRepository {

    private final FilaDao dao;
    private final Sessao sessao;
    private final Runnable pedirSincronizacao;

    public RoomRegistroRepository(FilaDao dao, Sessao sessao, Runnable pedirSincronizacao) {
        this.dao = dao;
        this.sessao = sessao;
        this.pedirSincronizacao = pedirSincronizacao;
    }

    @Override
    public void salvar(RegistroCampo registro, Callback<RegistroCampo> callback) {
        Tarefas.executar(() -> {
            if (dao.inserir(paraEntidade(registro)) == -1) {
                throw new IOException("Registro já existe: " + registro.getUuidLocal());
            }
            pedirSincronizacao.run();
            return registro;
        }, callback);
    }

    @Override
    public void atualizar(RegistroCampo registro, Callback<RegistroCampo> callback) {
        Tarefas.executar(() -> {
            RegistroEntity e = paraEntidade(registro);
            if (dao.porUuid(e.uuidLocal) == null) {
                dao.inserir(e);
            } else {
                dao.atualizar(e);
            }
            pedirSincronizacao.run();
            return registro;
        }, callback);
    }

    /** Registros do usuário atual guardados no aparelho. Use fora da thread principal. */
    public List<RegistroCampo> locais() {
        List<RegistroCampo> lista = new ArrayList<>();
        for (RegistroEntity e : dao.doAutor(sessao.usuario().getId())) {
            lista.add(paraModelo(e));
        }
        return lista;
    }

    @Override
    public void listarTodos(Callback<List<RegistroCampo>> callback) {
        Tarefas.executar(this::locais, callback);
    }

    @Override
    public void listarPorStatus(RegistroCampo.Status status, Callback<List<RegistroCampo>> callback) {
        Tarefas.executar(() -> {
            List<RegistroCampo> lista = locais();
            lista.removeIf(r -> r.getStatus() != status);
            return lista;
        }, callback);
    }

    public static RegistroEntity paraEntidade(RegistroCampo r) {
        RegistroEntity e = new RegistroEntity();
        e.uuidLocal = r.getUuidLocal();
        e.pontoId = r.getPontoId();
        e.projetoId = r.getProjetoId();
        e.camposJson = CatalogoRepository.GSON.toJson(r.getCampos());
        e.latitude = r.getLatitude();
        e.longitude = r.getLongitude();
        e.fotoPath = r.getFotoPath();
        e.criadoEm = r.getCriadoEm();
        e.atualizadoEm = r.getAtualizadoEm();
        e.sincronizadoEm = r.getSincronizadoEm();
        e.status = r.getStatus().name();
        e.autorId = r.getAutorId();
        e.autorNome = r.getAutorNome();
        e.versaoBase = r.getVersaoBase();
        e.erro = r.getErro();
        return e;
    }

    public static RegistroCampo paraModelo(RegistroEntity e) {
        Map<String, String> campos = CatalogoRepository.GSON.fromJson(
                e.camposJson, new TypeToken<Map<String, String>>() { }.getType());
        RegistroCampo r = new RegistroCampo(e.uuidLocal, e.pontoId, campos,
                e.latitude, e.longitude, e.fotoPath, e.criadoEm);
        r.restaurar(RegistroCampo.Status.valueOf(e.status), e.atualizadoEm, e.sincronizadoEm);
        r.setProjetoId(e.projetoId);
        r.setAutor(e.autorId, e.autorNome);
        r.setVersaoBase(e.versaoBase);
        r.setErro(e.erro);
        return r;
    }
}
