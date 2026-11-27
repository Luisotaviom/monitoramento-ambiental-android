package br.unisc.monitoramento.ui.analises;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AnalisesAguaActivity extends AppCompatActivity {

    public static class LimiteConamaApi {
        public final String parametro;
        public final double minimo;
        public final double maximo;
        public final String unidade;

        public LimiteConamaApi(String parametro, double minimo, double maximo, String unidade) {
            this.parametro = parametro;
            this.minimo = minimo;
            this.maximo = maximo;
            this.unidade = unidade;
        }
    }

    // Limites recebidos da API (apenas exibidos/comparados pelo app)
    private final Map<String, LimiteConamaApi> limitesRecebidosApi = new HashMap<>();
    private final List<String> historicoLaudos = new ArrayList<>();
    private TextView textoHistorico;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        limitesRecebidosApi.put("pH", new LimiteConamaApi("pH", 6.0, 9.0, ""));
        limitesRecebidosApi.put("OD", new LimiteConamaApi("OD", 5.0, 999.0, "mg/L"));
        limitesRecebidosApi.put("Turbidez", new LimiteConamaApi("Turbidez", 0.0, 100.0, "UNT"));

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        scroll.addView(root);

        EditText campoPonto = new EditText(this);
        campoPonto.setHint("ID/Nome do ponto (ex.: Ponto 01)");
        root.addView(campoPonto);

        EditText campoParametro = new EditText(this);
        campoParametro.setHint("Parâmetro (pH, OD, Turbidez)");
        root.addView(campoParametro);

        EditText campoValor = new EditText(this);
        campoValor.setHint("Valor medido");
        campoValor.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        root.addView(campoValor);

        EditText campoLaudo = new EditText(this);
        campoLaudo.setHint("Referência do laudo");
        root.addView(campoLaudo);

        TextView resultadoComparacao = new TextView(this);
        resultadoComparacao.setPadding(0, 16, 0, 16);
        root.addView(resultadoComparacao);

        Button btnRegistrar = new Button(this);
        btnRegistrar.setText("Registrar análise e comparar CONAMA");
        btnRegistrar.setOnClickListener(v -> {
            String ponto = campoPonto.getText().toString().trim();
            String param = campoParametro.getText().toString().trim();
            String laudo = campoLaudo.getText().toString().trim();
            double valor;
            try {
                valor = Double.parseDouble(campoValor.getText().toString().trim());
            } catch (NumberFormatException e) {
                resultadoComparacao.setTextColor(Color.RED);
                resultadoComparacao.setText("Informe um valor numérico válido.");
                return;
            }

            LimiteConamaApi limite = limitesRecebidosApi.get(param);
            boolean foraDoLimite = limite != null && (valor < limite.minimo || valor > limite.maximo);

            String status = limite == null
                    ? "Sem limite CONAMA informado pela API"
                    : (foraDoLimite ? "FORA DO LIMITE CONAMA" : "DENTRO DO LIMITE CONAMA");

            String faixaTexto = limite == null
                    ? "-"
                    : String.format(Locale.US, "%.1f a %.1f %s", limite.minimo, limite.maximo, limite.unidade);

            String linha = String.format(Locale.US,
                    "Ponto: %s | %s: %.2f | CONAMA (API): %s | %s | Laudo: %s",
                    ponto.isEmpty() ? "Ponto padrão" : ponto,
                    param, valor, faixaTexto, status, laudo);

            resultadoComparacao.setTextColor(foraDoLimite ? Color.RED : Color.parseColor("#1B5E20"));
            resultadoComparacao.setText(linha);

            historicoLaudos.add(0, linha);
            atualizarHistorico();
        });
        root.addView(btnRegistrar);

        textoHistorico = new TextView(this);
        textoHistorico.setPadding(0, 24, 0, 0);
        root.addView(textoHistorico);

        setContentView(scroll);
    }

    private void atualizarHistorico() {
        StringBuilder sb = new StringBuilder("Histórico de análises:\n");
        for (String item : historicoLaudos) {
            sb.append("• ").append(item).append("\n");
        }
        textoHistorico.setText(sb.toString());
    }
}