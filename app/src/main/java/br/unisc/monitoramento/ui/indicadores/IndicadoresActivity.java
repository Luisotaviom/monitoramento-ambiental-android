package br.unisc.monitoramento.ui.indicadores;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.Spinner;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.unisc.monitoramento.data.model.AnaliseAgua;
import br.unisc.monitoramento.data.model.Area;
import br.unisc.monitoramento.data.model.Etapa;
import br.unisc.monitoramento.data.model.LimiteConama;
import br.unisc.monitoramento.data.model.PontoColeta;
import br.unisc.monitoramento.data.model.Projeto;
import br.unisc.monitoramento.data.model.Propriedade;
import br.unisc.monitoramento.data.model.RegistroCampo;
import br.unisc.monitoramento.data.repository.CatalogoRepository.Catalogo;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.ui.comum.Tela;
import br.unisc.monitoramento.ui.comum.UnirAnalises;
import br.unisc.monitoramento.util.Conama;
import br.unisc.monitoramento.util.Indicadores;

/** Indicadores por projeto, conforme o perfil (AM-08). */
public class IndicadoresActivity extends Tela {

    private static class Dados {
        Catalogo catalogo;
        List<RegistroCampo> registros;
        List<AnaliseAgua> analises;
        List<LimiteConama> limites;
        final List<List<Etapa>> etapas = new ArrayList<>();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        carregar(() -> {
            Dados d = new Dados();
            d.catalogo = Repositorios.catalogo().catalogo();
            d.registros = Repositorios.catalogo().registros();
            d.analises = UnirAnalises.todas();
            d.limites = Repositorios.catalogo().limites();
            for (Projeto p : d.catalogo.projetos) {
                d.etapas.add(Repositorios.catalogo().etapas(p.getId()));
            }
            return d;
        }, this::desenhar);
    }

    private void desenhar(Dados d) {
        titulo(conteudo, "Indicadores por projeto");
        if (d.catalogo.projetos.isEmpty()) {
            texto(conteudo, "Nenhum projeto disponível.");
            return;
        }
        List<String> nomes = new ArrayList<>();
        for (Projeto p : d.catalogo.projetos) {
            nomes.add(p.getNome());
        }
        Spinner escolha = lista(conteudo, nomes);
        LinearLayout quadro = por(conteudo, coluna());
        escolha.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> pai, View v, int posicao, long id) {
                quadro.removeAllViews();
                mostrar(quadro, d, posicao);
            }

            @Override
            public void onNothingSelected(AdapterView<?> pai) {
                quadro.removeAllViews();
            }
        });
    }

    private void mostrar(LinearLayout quadro, Dados d, int posicao) {
        Projeto projeto = d.catalogo.projetos.get(posicao);
        int propriedades = 0;
        int areas = 0;
        double hectares = 0;
        for (Propriedade p : d.catalogo.propriedades) {
            if (!p.getProjetoId().equals(projeto.getId())) {
                continue;
            }
            propriedades++;
            for (Area a : d.catalogo.areas) {
                if (a.getPropriedadeId().equals(p.getId())) {
                    areas++;
                    hectares += a.getHectares();
                }
            }
        }
        List<PontoColeta> pontos = d.catalogo.pontosDoProjeto(projeto.getId());
        texto(quadro, String.format(Locale.US,
                "Propriedades: %d\nÁreas: %d (%.1f ha)\nPontos de coleta: %d",
                propriedades, areas, hectares, pontos.size()));

        titulo(quadro, "Atividades");
        List<Etapa> etapas = d.etapas.get(posicao);
        int concluidas = 0;
        for (Etapa e : etapas) {
            if ("CONCLUIDA".equals(e.getSituacao())) {
                concluidas++;
            }
        }
        proporcao(quadro, "Etapas concluídas", concluidas, etapas.size());

        int pontosVisitados = 0;
        for (PontoColeta p : pontos) {
            if (d.registros.stream().anyMatch(r -> r.getPontoId().equals(p.getId()))) {
                pontosVisitados++;
            }
        }
        proporcao(quadro, "Pontos com coleta registrada", pontosVisitados, pontos.size());

        List<RegistroCampo> doProjeto = new ArrayList<>(d.registros);
        doProjeto.removeIf(r -> !projeto.getId().equals(r.getProjetoId()));
        texto(quadro, "Registros de campo: " + doProjeto.size());
        for (RegistroCampo.Status status : RegistroCampo.Status.values()) {
            int n = 0;
            for (RegistroCampo r : doProjeto) {
                if (r.getStatus() == status) {
                    n++;
                }
            }
            proporcao(quadro, status.name(), n, doProjeto.size());
        }

        titulo(quadro, "Resultados da água");
        int comparadas = 0;
        int dentro = 0;
        for (AnaliseAgua a : d.analises) {
            if (!projeto.getId().equals(d.catalogo.projetoDoPonto(a.pontoId))) {
                continue;
            }
            Conama.Situacao s = Conama.comparar(a.valor, UnirAnalises.limite(d.limites, a.parametro));
            if (s != Conama.Situacao.SEM_LIMITE) {
                comparadas++;
                dentro += s == Conama.Situacao.DENTRO ? 1 : 0;
            }
        }
        proporcao(quadro, "Análises dentro do limite", dentro, comparadas);
    }

    private void proporcao(LinearLayout pai, String rotulo, int parte, int total) {
        int pct = Indicadores.percentual(parte, total);
        barra(pai, String.format(Locale.US, "%s: %d de %d (%d%%)", rotulo, parte, total, pct), pct);
    }
}
