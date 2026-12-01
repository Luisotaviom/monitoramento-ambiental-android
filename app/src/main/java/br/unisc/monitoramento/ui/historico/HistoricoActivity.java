package br.unisc.monitoramento.ui.historico;

import android.graphics.Bitmap;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.unisc.monitoramento.camera.CameraHelper;
import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.Tarefas;
import br.unisc.monitoramento.data.model.Alteracao;
import br.unisc.monitoramento.data.model.PontoColeta;
import br.unisc.monitoramento.data.model.RegistroCampo;
import br.unisc.monitoramento.data.repository.CatalogoRepository.Catalogo;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.sync.Datas;
import br.unisc.monitoramento.sync.RegistroRemoto;
import br.unisc.monitoramento.ui.comum.Tela;
import br.unisc.monitoramento.ui.formulario.FormularioActivity;

/** Registros de campo com status, autoria, datas, histórico e conflitos (AM-04, AM-11). */
public class HistoricoActivity extends Tela {

    private static class Dados {
        Catalogo catalogo;
        List<RegistroCampo> registros;
    }

    private Catalogo catalogo;

    @Override
    protected void onResume() {
        super.onResume();
        atualizar();
    }

    private void atualizar() {
        carregar(() -> {
            Dados d = new Dados();
            d.catalogo = Repositorios.catalogo().catalogo();
            d.registros = Repositorios.catalogo().registros();
            return d;
        }, d -> {
            catalogo = d.catalogo;
            titulo(conteudo, "Registros e histórico");
            botao(conteudo, "Atualizar", this::atualizar);
            if (d.registros.isEmpty()) {
                texto(conteudo, "Nenhum registro de campo.");
            }
            for (RegistroCampo r : d.registros) {
                botao(conteudo, nomeDoPonto(r) + "\n" + r.getStatus() + " · "
                        + Datas.exibir(r.getCriadoEm()), () -> detalhar(r));
            }
        });
    }

    private String nomeDoPonto(RegistroCampo r) {
        PontoColeta p = catalogo.ponto(r.getPontoId());
        return p == null ? r.getPontoId() : p.getNome();
    }

    private static String campos(Map<String, String> campos) {
        StringBuilder s = new StringBuilder();
        for (Map.Entry<String, String> c : campos.entrySet()) {
            if (!c.getValue().isEmpty()) {
                s.append(c.getKey()).append(": ").append(c.getValue()).append('\n');
            }
        }
        return s.toString();
    }

    private void detalhar(RegistroCampo r) {
        Tarefas.executar(() -> {
            StringBuilder s = new StringBuilder(campos(r.getCampos()));
            s.append(String.format(Locale.US, "\nCoordenadas: %.6f, %.6f",
                    r.getLatitude(), r.getLongitude()));
            s.append("\nFoto: ").append(r.getFotoPath() == null ? "não" : "sim");
            s.append("\nStatus: ").append(r.getStatus());
            s.append("\nAutor: ").append(r.getAutorNome());
            s.append("\nCriado em: ").append(Datas.exibir(r.getCriadoEm()));
            s.append("\nAlterado em: ").append(Datas.exibir(r.getAtualizadoEm()));
            s.append("\nSincronizado em: ").append(Datas.exibir(r.getSincronizadoEm()));
            if (r.getErro() != null) {
                s.append("\nÚltima falha: ").append(r.getErro());
            }
            try {
                for (Alteracao a : Repositorios.catalogo().historico(r.getUuidLocal())) {
                    s.append("\n• v").append(a.versao).append(' ').append(a.acao)
                            .append(" por ").append(a.autorNome).append(" em ")
                            .append(Datas.exibir(Datas.deIso(a.em, 0)));
                }
            } catch (IOException semHistorico) {
                s.append("\nHistórico do servidor indisponível sem conexão.");
            }
            return s.toString();
        }, new Callback<String>() {
            @Override
            public void onSucesso(String detalhes) {
                mostrar(r, detalhes);
            }

            @Override
            public void onErro(String mensagem) {
                avisar(mensagem);
            }
        });
    }

    private void mostrar(RegistroCampo r, String detalhes) {
        if (isDestroyed()) {
            return;
        }
        AlertDialog.Builder janela = new AlertDialog.Builder(this)
                .setTitle(nomeDoPonto(r))
                .setMessage(detalhes)
                .setNegativeButton("Fechar", null);
        boolean coleta = Repositorios.sessao().usuario().getPerfil().podeColetar();
        if (coleta && r.getStatus() == RegistroCampo.Status.CONFLITO) {
            janela.setPositiveButton("Resolver conflito", (d, i) -> resolver(r));
        } else if (coleta && r.getStatus() != RegistroCampo.Status.ENVIANDO) {
            janela.setPositiveButton("Editar",
                    (d, i) -> startActivity(FormularioActivity.editar(this, r)));
        }
        if (r.getFotoPath() != null) {
            janela.setNeutralButton("Ver foto", (d, i) -> verFoto(r));
        }
        janela.show();
    }

    private void verFoto(RegistroCampo r) {
        Tarefas.executar(() -> {
            File arquivo = new File(r.getFotoPath());
            if (!arquivo.isAbsolute()) {
                arquivo = new File(getCacheDir(), "foto-servidor.jpg");
                try (FileOutputStream out = new FileOutputStream(arquivo)) {
                    out.write(Repositorios.cliente().baixarArquivo(r.getFotoPath()));
                }
            }
            Bitmap imagem = CameraHelper.miniatura(arquivo.getAbsolutePath(), 1080);
            if (imagem == null) {
                throw new IOException("Foto indisponível.");
            }
            return imagem;
        }, new Callback<Bitmap>() {
            @Override
            public void onSucesso(Bitmap imagem) {
                if (isDestroyed()) {
                    return;
                }
                ImageView v = new ImageView(HistoricoActivity.this);
                v.setAdjustViewBounds(true);
                v.setImageBitmap(imagem);
                new AlertDialog.Builder(HistoricoActivity.this)
                        .setView(v).setPositiveButton("Fechar", null).show();
            }

            @Override
            public void onErro(String mensagem) {
                avisar(mensagem);
            }
        });
    }

    /** Mostra a versão do servidor e deixa o usuário escolher qual vale. */
    private void resolver(RegistroCampo local) {
        Tarefas.executar(() -> {
            List<RegistroRemoto> linhas = RegistroRemoto.buscar(Repositorios.cliente(),
                    "&uuid_local=eq." + local.getUuidLocal());
            if (linhas.isEmpty()) {
                throw new IOException("O registro não existe mais no servidor.");
            }
            return linhas.get(0).paraModelo();
        }, new Callback<RegistroCampo>() {
            @Override
            public void onSucesso(RegistroCampo servidor) {
                if (isDestroyed()) {
                    return;
                }
                new AlertDialog.Builder(HistoricoActivity.this)
                        .setTitle("Conflito de versões")
                        .setMessage("NO SERVIDOR (" + servidor.getAutorNome() + ")\n"
                                + campos(servidor.getCampos())
                                + "\nNESTE APARELHO\n" + campos(local.getCampos()))
                        .setPositiveButton("Manter o meu", (d, i) -> {
                            local.setVersaoBase(servidor.getVersaoBase());
                            local.setErro(null);
                            local.restaurar(RegistroCampo.Status.PENDENTE,
                                    System.currentTimeMillis(), local.getSincronizadoEm());
                            gravar(local);
                        })
                        .setNegativeButton("Usar o do servidor", (d, i) -> {
                            // Continua na fila deste usuário, já como enviado.
                            servidor.setAutor(local.getAutorId(), servidor.getAutorNome());
                            gravar(servidor);
                        })
                        .setNeutralButton("Cancelar", null)
                        .show();
            }

            @Override
            public void onErro(String mensagem) {
                avisar(mensagem);
            }
        });
    }

    private void gravar(RegistroCampo r) {
        Repositorios.registros().atualizar(r, new Callback<RegistroCampo>() {
            @Override
            public void onSucesso(RegistroCampo salvo) {
                atualizar();
            }

            @Override
            public void onErro(String mensagem) {
                avisar(mensagem);
            }
        });
    }

    private void avisar(String mensagem) {
        Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show();
    }
}
