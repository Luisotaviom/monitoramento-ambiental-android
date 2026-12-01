package br.unisc.monitoramento.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.io.File;
import java.util.List;

import br.unisc.monitoramento.data.model.Projeto;
import br.unisc.monitoramento.data.model.RegistroCampo;
import br.unisc.monitoramento.data.model.Usuario;
import br.unisc.monitoramento.data.repository.CatalogoRepository.Catalogo;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.sync.SincronizacaoWorker;
import br.unisc.monitoramento.ui.analises.AnalisesAguaActivity;
import br.unisc.monitoramento.ui.comum.Tela;
import br.unisc.monitoramento.ui.estrutura.ListaEstruturaActivity;
import br.unisc.monitoramento.ui.estrutura.ListaEstruturaActivity.Nivel;
import br.unisc.monitoramento.ui.historico.HistoricoActivity;
import br.unisc.monitoramento.ui.indicadores.IndicadoresActivity;
import br.unisc.monitoramento.ui.login.LoginActivity;
import br.unisc.monitoramento.ui.mapa.MapaActivity;
import br.unisc.monitoramento.ui.relatorios.RelatoriosActivity;

/** Tela inicial: atalhos, situação da fila e projetos Muda e PSA do usuário (AM-02). */
public class HomeActivity extends Tela {

    private static class Dados {
        Catalogo catalogo;
        List<RegistroCampo> locais;
        boolean semRede;
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizar();
    }

    private void atualizar() {
        carregar(() -> {
            Dados d = new Dados();
            d.catalogo = Repositorios.catalogo().catalogo();
            d.semRede = Repositorios.catalogo().usandoCache();
            d.locais = Repositorios.registros().locais();
            if (!d.semRede) {
                Repositorios.catalogo().preCarregar();
            }
            return d;
        }, this::desenhar);
    }

    @Override
    protected void aoFalhar() {
        // Permite entrar de novo se a sessão expirou.
        botao(conteudo, "Sair", () -> confirmarSaida(0));
    }

    private void desenhar(Dados d) {
        Usuario u = Repositorios.sessao().usuario();
        titulo(conteudo, "Olá, " + u.getLogin());
        texto(conteudo, u.getPerfil().getRotulo()
                + (Repositorios.modoDemo() ? " · modo demonstração" : ""));
        if (d.semRede) {
            erro(conteudo, "Sem conexão: mostrando os dados salvos no aparelho.");
        }
        int pendentes = contar(d.locais, RegistroCampo.Status.PENDENTE)
                + contar(d.locais, RegistroCampo.Status.ENVIANDO);
        int conflitos = contar(d.locais, RegistroCampo.Status.CONFLITO);
        texto(conteudo, "Envios pendentes: " + pendentes + " · Conflitos: " + conflitos);

        botao(conteudo, "Mapa", () -> abrir(MapaActivity.class));
        botao(conteudo, "Análises de água", () -> abrir(AnalisesAguaActivity.class));
        botao(conteudo, "Indicadores", () -> abrir(IndicadoresActivity.class));
        botao(conteudo, "Relatórios", () -> abrir(RelatoriosActivity.class));
        botao(conteudo, "Registros e histórico", () -> abrir(HistoricoActivity.class));
        botao(conteudo, "Sincronizar agora", () -> {
            SincronizacaoWorker.agendarAgora(this);
            Toast.makeText(this, "Sincronização solicitada. Requer conexão.",
                    Toast.LENGTH_SHORT).show();
            conteudo.postDelayed(this::atualizar, 2000);
        });
        botao(conteudo, "Sair", () -> confirmarSaida(pendentes + conflitos));

        titulo(conteudo, "Projetos");
        if (d.catalogo.projetos.isEmpty()) {
            texto(conteudo, "Nenhum projeto disponível para o seu perfil.");
        }
        for (Projeto p : d.catalogo.projetos) {
            botao(conteudo, p.getNome() + "\n" + p.getTipo().getRotulo(), () -> abrirProjeto(p));
        }
    }

    private static int contar(List<RegistroCampo> registros, RegistroCampo.Status status) {
        int n = 0;
        for (RegistroCampo r : registros) {
            if (r.getStatus() == status) {
                n++;
            }
        }
        return n;
    }

    private void abrir(Class<?> tela) {
        startActivity(new Intent(this, tela));
    }

    private void abrirProjeto(Projeto p) {
        dialogo(p.getNome(),
                new String[]{"Propriedades e áreas", "Etapas e cronograma", "Documentos"},
                () -> abrirNivel(Nivel.PROPRIEDADES, p),
                () -> abrirNivel(Nivel.ETAPAS, p),
                () -> abrirNivel(Nivel.DOCUMENTOS, p));
    }

    private void abrirNivel(Nivel nivel, Projeto p) {
        startActivity(ListaEstruturaActivity.intent(this, nivel, p.getId(), p.getNome()));
    }

    private void confirmarSaida(int naoEnviados) {
        new AlertDialog.Builder(this)
                .setTitle("Sair da conta?")
                .setMessage(naoEnviados == 0 ? "Os dados consultados serão apagados do aparelho. "
                        + "Registros não enviados continuam guardados."
                        : naoEnviados + " registro(s) ainda não enviado(s). Eles ficam guardados "
                        + "e serão enviados quando você entrar novamente.")
                .setPositiveButton("Sair", (d, i) -> {
                    Repositorios.sessao().sair();
                    apagar(new File(getFilesDir(), "cache"));
                    apagar(new File(getCacheDir(), "relatorios"));
                    abrir(LoginActivity.class);
                    finish();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static void apagar(File alvo) {
        File[] filhos = alvo.listFiles();
        if (filhos != null) {
            for (File f : filhos) {
                apagar(f);
            }
        }
        // Se não existir, não há o que apagar.
        alvo.delete();
    }
}
