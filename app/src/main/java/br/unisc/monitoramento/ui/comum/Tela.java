package br.unisc.monitoramento.ui.comum;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;

import br.unisc.monitoramento.R;
import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.Tarefas;

/** Base das telas montadas em código: uma coluna rolável com carregamento e erro. */
public abstract class Tela extends AppCompatActivity {

    protected LinearLayout conteudo;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        conteudo = coluna();
        int margem = dp(16);
        conteudo.setPadding(margem, margem, margem, margem);
        ScrollView rolagem = new ScrollView(this);
        rolagem.addView(conteudo);
        setContentView(rolagem);
    }

    protected int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    protected LinearLayout coluna() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    protected <V extends View> V por(LinearLayout pai, V filho) {
        pai.addView(filho, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return filho;
    }

    protected TextView titulo(LinearLayout pai, String texto) {
        TextView t = texto(pai, texto);
        t.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge);
        return t;
    }

    protected TextView texto(LinearLayout pai, String texto) {
        TextView t = new TextView(this);
        t.setText(texto);
        t.setPadding(0, dp(4), 0, dp(4));
        return por(pai, t);
    }

    protected TextView erro(LinearLayout pai, String mensagem) {
        TextView t = texto(pai, mensagem);
        t.setTextColor(getColor(R.color.erro));
        return t;
    }

    protected MaterialButton botao(LinearLayout pai, String rotulo, Runnable acao) {
        MaterialButton b = new MaterialButton(this);
        b.setText(rotulo);
        b.setOnClickListener(v -> acao.run());
        return por(pai, b);
    }

    protected EditText campo(LinearLayout pai, String dica, int tipo) {
        EditText e = new EditText(this);
        e.setHint(dica);
        e.setInputType(tipo);
        return por(pai, e);
    }

    protected Spinner lista(LinearLayout pai, List<String> opcoes) {
        Spinner s = new Spinner(this);
        s.setMinimumHeight(dp(48));
        s.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, opcoes));
        return por(pai, s);
    }

    protected void barra(LinearLayout pai, String rotulo, int percentual) {
        texto(pai, rotulo);
        LinearProgressIndicator b = new LinearProgressIndicator(this);
        b.setMax(100);
        b.setProgress(percentual);
        por(pai, b);
    }

    protected void dialogo(String titulo, String[] opcoes, Runnable... acoes) {
        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setItems(opcoes, (d, i) -> acoes[i].run())
                .setNegativeButton("Fechar", null)
                .show();
    }

    public interface Trabalho<T> {
        T fazer() throws Exception;
    }

    public interface Pronto<T> {
        void usar(T resultado);
    }

    /** Permite que a tela acrescente ações quando o carregamento falha. */
    protected void aoFalhar() {
    }

    /** Mostra o carregamento, busca em segundo plano e desenha o resultado ou o erro. */
    protected <T> void carregar(Trabalho<T> trabalho, Pronto<T> pronto) {
        conteudo.removeAllViews();
        texto(conteudo, "Carregando…");
        Tarefas.executar(trabalho::fazer, new Callback<T>() {
            @Override
            public void onSucesso(T resultado) {
                if (!isDestroyed()) {
                    conteudo.removeAllViews();
                    pronto.usar(resultado);
                }
            }

            @Override
            public void onErro(String mensagem) {
                if (!isDestroyed()) {
                    conteudo.removeAllViews();
                    erro(conteudo, mensagem);
                    botao(conteudo, "Tentar novamente", () -> carregar(trabalho, pronto));
                    aoFalhar();
                }
            }
        });
    }
}
