package br.unisc.monitoramento.ui.relatorios;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import br.unisc.monitoramento.camera.CameraHelper;
import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.FonteDados;
import br.unisc.monitoramento.data.Tarefas;
import br.unisc.monitoramento.data.model.Relatorio;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.ui.comum.Tela;

/** Consulta e compartilhamento dos relatórios PDF e Excel da plataforma (AM-09). */
public class RelatoriosActivity extends Tela {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        carregar(() -> Repositorios.catalogo().relatorios(), relatorios -> {
            titulo(conteudo, "Relatórios");
            if (relatorios.isEmpty()) {
                texto(conteudo, "Nenhum relatório disponível para o seu perfil.");
            }
            for (Relatorio r : relatorios) {
                botao(conteudo, r.titulo, () -> dialogo(r.titulo,
                        new String[]{"Abrir", "Compartilhar"},
                        () -> obter(r, false),
                        () -> obter(r, true)));
            }
        });
    }

    private void obter(Relatorio r, boolean compartilhar) {
        Toast.makeText(this, "Baixando…", Toast.LENGTH_SHORT).show();
        Tarefas.executar(() -> baixar(r), new Callback<File>() {
            @Override
            public void onSucesso(File arquivo) {
                entregar(r, arquivo, compartilhar);
            }

            @Override
            public void onErro(String mensagem) {
                Toast.makeText(RelatoriosActivity.this, mensagem, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Baixa o arquivo; sem conexão, usa a cópia já baixada. */
    private File baixar(Relatorio r) throws IOException {
        File pasta = new File(getCacheDir(), "relatorios");
        if (!pasta.isDirectory() && !pasta.mkdirs()) {
            throw new IOException("Falha ao criar a pasta de relatórios.");
        }
        File arquivo = new File(pasta, new File(r.arquivo).getName());
        byte[] bytes;
        try {
            if (Repositorios.modoDemo()) {
                try (InputStream in = getAssets().open("relatorios/" + r.arquivo)) {
                    bytes = FonteDados.bytes(in);
                }
            } else {
                bytes = Repositorios.cliente().baixarArquivo("relatorios/" + r.arquivo);
            }
        } catch (IOException e) {
            if (arquivo.exists()) {
                return arquivo;
            }
            throw new IOException("Não foi possível baixar o relatório: " + e.getMessage(), e);
        }
        try (FileOutputStream out = new FileOutputStream(arquivo)) {
            out.write(bytes);
        }
        return arquivo;
    }

    private void entregar(Relatorio r, File arquivo, boolean compartilhar) {
        Uri uri = CameraHelper.uri(this, arquivo);
        Intent intent;
        if (compartilhar) {
            intent = new Intent(Intent.ACTION_SEND).setType(r.mime)
                    .putExtra(Intent.EXTRA_STREAM, uri);
            intent.setClipData(ClipData.newRawUri(r.titulo, uri));
        } else {
            intent = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, r.mime);
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(compartilhar
                    ? Intent.createChooser(intent, "Compartilhar relatório") : intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Nenhum app abre este formato. Use Compartilhar.",
                    Toast.LENGTH_LONG).show();
        }
    }
}
