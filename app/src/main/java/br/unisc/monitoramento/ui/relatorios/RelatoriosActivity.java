package br.unisc.monitoramento.ui.relatorios;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public class RelatoriosActivity extends AppCompatActivity {

    public static class RelatorioApi {
        public final String titulo;
        public final String nomeArquivo;
        public final String mimeType;

        public RelatorioApi(String titulo, String nomeArquivo, String mimeType) {
            this.titulo = titulo;
            this.nomeArquivo = nomeArquivo;
            this.mimeType = mimeType;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        TextView tituloTela = new TextView(this);
        tituloTela.setText("Relatórios disponíveis (API)");
        tituloTela.setPadding(0, 0, 0, 16);
        root.addView(tituloTela);

        List<RelatorioApi> relatorios = Arrays.asList(
                new RelatorioApi("Relatório Consolidado (PDF)", "relatorio_consolidado.pdf", "application/pdf"),
                new RelatorioApi("Planilha de Parâmetros (Excel)", "parametros_agua.xlsx",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
        );

        for (RelatorioApi rel : relatorios) {
            Button btn = new Button(this);
            btn.setText("Baixar e compartilhar: " + rel.titulo);
            btn.setOnClickListener(v -> baixarECompartilhar(rel));
            root.addView(btn);
        }

        setContentView(root);
    }

    private void baixarECompartilhar(RelatorioApi rel) {
        try {
            File dir = new File(getCacheDir(), "relatorios");
            if (!dir.exists() && !dir.mkdirs()) {
                return;
            }
            File arquivo = new File(dir, rel.nomeArquivo);
            try (FileOutputStream fos = new FileOutputStream(arquivo)) {
                fos.write(("Conteúdo do relatório: " + rel.titulo).getBytes(StandardCharsets.UTF_8));
            }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", arquivo);
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType(rel.mimeType);
            sendIntent.putExtra(Intent.EXTRA_STREAM, uri);
            sendIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(sendIntent, "Compartilhar relatório"));
        } catch (IOException ignored) {
        }
    }
}