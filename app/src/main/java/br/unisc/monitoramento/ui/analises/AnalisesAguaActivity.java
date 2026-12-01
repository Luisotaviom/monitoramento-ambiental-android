package br.unisc.monitoramento.ui.analises;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import br.unisc.monitoramento.R;
import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.Tarefas;
import br.unisc.monitoramento.data.local.AnaliseEntity;
import br.unisc.monitoramento.data.model.AnaliseAgua;
import br.unisc.monitoramento.data.model.LimiteConama;
import br.unisc.monitoramento.data.model.PontoColeta;
import br.unisc.monitoramento.data.model.Usuario;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.sync.SincronizacaoWorker;
import br.unisc.monitoramento.ui.comum.Tela;
import br.unisc.monitoramento.ui.comum.UnirAnalises;
import br.unisc.monitoramento.util.Conama;
import br.unisc.monitoramento.util.ValidadorFormulario;

/** Laudos de água por ponto: registro, histórico e comparação com os limites (AM-07). */
public class AnalisesAguaActivity extends Tela {

    private static final String EXTRA_PONTO = "extra_ponto";

    private static class Dados {
        List<PontoColeta> pontos;
        List<LimiteConama> limites;
        List<AnaliseAgua> analises;
    }

    private int selecionado;

    public static Intent doPonto(Context contexto, String pontoId) {
        return new Intent(contexto, AnalisesAguaActivity.class).putExtra(EXTRA_PONTO, pontoId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        selecionado = savedInstanceState == null ? -1 : savedInstanceState.getInt("ponto", -1);
        atualizar();
    }

    @Override
    protected void onSaveInstanceState(Bundle saida) {
        super.onSaveInstanceState(saida);
        saida.putInt("ponto", selecionado);
    }

    private void atualizar() {
        carregar(() -> {
            Dados d = new Dados();
            d.pontos = Repositorios.catalogo().catalogo().pontos;
            d.limites = Repositorios.catalogo().limites();
            d.analises = UnirAnalises.todas();
            return d;
        }, this::desenhar);
    }

    private void desenhar(Dados d) {
        titulo(conteudo, "Análises de água");
        if (d.pontos.isEmpty()) {
            texto(conteudo, "Nenhum ponto de coleta disponível.");
            return;
        }
        List<String> nomes = new ArrayList<>();
        for (PontoColeta p : d.pontos) {
            nomes.add(p.getNome());
        }
        Spinner ponto = lista(conteudo, nomes);
        if (selecionado < 0) {
            String pedido = getIntent().getStringExtra(EXTRA_PONTO);
            for (int i = 0; i < d.pontos.size(); i++) {
                if (d.pontos.get(i).getId().equals(pedido)) {
                    selecionado = i;
                }
            }
        }
        ponto.setSelection(Math.max(0, Math.min(selecionado, d.pontos.size() - 1)));

        if (Repositorios.sessao().usuario().getPerfil().podeColetar() && !d.limites.isEmpty()) {
            formulario(d, ponto);
        }
        titulo(conteudo, "Histórico do ponto");
        LinearLayout historico = por(conteudo, coluna());
        ponto.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> pai, View v, int posicao, long id) {
                selecionado = posicao;
                historico.removeAllViews();
                mostrarHistorico(historico, d, d.pontos.get(posicao).getId());
            }

            @Override
            public void onNothingSelected(AdapterView<?> pai) {
                historico.removeAllViews();
            }
        });
    }

    private void formulario(Dados d, Spinner ponto) {
        List<String> parametros = new ArrayList<>();
        for (LimiteConama l : d.limites) {
            parametros.add(l.parametro);
        }
        Spinner parametro = lista(conteudo, parametros);
        EditText valor = campo(conteudo, "Valor medido", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        EditText data = campo(conteudo, "Data da coleta (AAAA-MM-DD)", InputType.TYPE_CLASS_TEXT);
        data.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
        EditText laudo = campo(conteudo, "Referência do laudo", InputType.TYPE_CLASS_TEXT);

        botao(conteudo, "Registrar análise", () -> {
            String texto = valor.getText().toString().trim().replace(',', '.');
            double numero;
            try {
                numero = Double.parseDouble(texto);
            } catch (NumberFormatException e) {
                valor.setError("Informe um número");
                return;
            }
            if (!ValidadorFormulario.dataValida(data.getText().toString().trim())) {
                data.setError("Use o formato AAAA-MM-DD");
                return;
            }
            Usuario u = Repositorios.sessao().usuario();
            AnaliseEntity a = new AnaliseEntity();
            a.uuidLocal = UUID.randomUUID().toString();
            a.pontoId = d.pontos.get(ponto.getSelectedItemPosition()).getId();
            a.parametro = parametro.getSelectedItem().toString();
            a.valor = numero;
            a.dataColeta = data.getText().toString().trim();
            a.laudo = laudo.getText().toString().trim();
            a.autorId = u.getId();
            a.autorNome = u.getLogin();
            Tarefas.executar(() -> {
                Repositorios.banco().fila().inserirAnalise(a);
                SincronizacaoWorker.agendar(getApplicationContext());
                return true;
            }, new Callback<Boolean>() {
                @Override
                public void onSucesso(Boolean ok) {
                    Toast.makeText(AnalisesAguaActivity.this, R.string.registro_salvo,
                            Toast.LENGTH_SHORT).show();
                    atualizar();
                }

                @Override
                public void onErro(String mensagem) {
                    Toast.makeText(AnalisesAguaActivity.this, mensagem, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void mostrarHistorico(LinearLayout pai, Dados d, String pontoId) {
        for (AnaliseAgua a : d.analises) {
            if (!a.pontoId.equals(pontoId)) {
                continue;
            }
            LimiteConama limite = UnirAnalises.limite(d.limites, a.parametro);
            Conama.Situacao situacao = Conama.comparar(a.valor, limite);
            TextView linha = texto(pai, String.format(Locale.US,
                    "%s · %s: %.2f\n%s (%s)\n%s\nLaudo: %s · %s%s",
                    a.dataColeta, a.parametro, a.valor, situacao.rotulo, Conama.faixa(limite),
                    limite == null || limite.referencia == null ? "" : limite.referencia,
                    a.laudo == null || a.laudo.isEmpty() ? "-" : a.laudo, a.autorNome,
                    a.pendente ? " · envio pendente" : ""));
            if (situacao == Conama.Situacao.FORA) {
                linha.setTextColor(getColor(R.color.erro));
            }
        }
        if (pai.getChildCount() == 0) {
            texto(pai, "Nenhuma análise para este ponto.");
        }
    }
}
