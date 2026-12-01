package br.unisc.monitoramento.data;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import br.unisc.monitoramento.data.remote.SupabaseClient;

/**
 * Leitura das tabelas da plataforma. Com Supabase, cada resposta é guardada no
 * aparelho e reaproveitada sem internet. Sem Supabase, vêm de {@code assets/demo}.
 */
public class FonteDados {

    private final Context contexto;
    private final SupabaseClient cliente;
    private final Sessao sessao;
    private volatile boolean usandoCache;

    public FonteDados(Context contexto, SupabaseClient cliente, Sessao sessao) {
        this.contexto = contexto;
        this.cliente = cliente;
        this.sessao = sessao;
    }

    /** Verdadeiro se a última leitura veio da cópia local por falta de rede. */
    public boolean usandoCache() {
        return usandoCache;
    }

    public String ler(String tabela) throws IOException {
        if (cliente == null) {
            try (InputStream in = contexto.getAssets().open("demo/" + tabela + ".json")) {
                return texto(in);
            }
        }
        // A cópia é separada por usuário porque as permissões mudam o conteúdo.
        File pasta = new File(contexto.getFilesDir(), "cache/" + sessao.usuario().getId());
        File arquivo = new File(pasta, tabela + ".json");
        try {
            String json = cliente.get("/rest/v1/" + tabela + "?select=*");
            if (pasta.isDirectory() || pasta.mkdirs()) {
                try (FileOutputStream out = new FileOutputStream(arquivo)) {
                    out.write(json.getBytes(StandardCharsets.UTF_8));
                }
            }
            usandoCache = false;
            return json;
        } catch (SupabaseClient.ErroHttp e) {
            throw e;
        } catch (IOException semRede) {
            if (!arquivo.exists()) {
                throw new IOException("Sem conexão e sem dados salvos no aparelho.", semRede);
            }
            usandoCache = true;
            try (InputStream in = new FileInputStream(arquivo)) {
                return texto(in);
            }
        }
    }

    public static byte[] bytes(InputStream in) throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) > 0) {
            saida.write(buffer, 0, n);
        }
        return saida.toByteArray();
    }

    private static String texto(InputStream in) throws IOException {
        return new String(bytes(in), StandardCharsets.UTF_8);
    }
}
