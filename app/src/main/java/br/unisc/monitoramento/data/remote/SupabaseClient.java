package br.unisc.monitoramento.data.remote;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import br.unisc.monitoramento.data.Sessao;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Acesso às APIs do Supabase (Auth, REST e Storage) por HTTPS com JWT.
 * O app nunca se conecta ao banco: as permissões são aplicadas no servidor (RLS).
 * Os métodos bloqueiam e devem rodar fora da thread principal.
 */
public class SupabaseClient {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final String baseUrl;
    private final String anonKey;
    private final Sessao sessao;
    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build();

    public SupabaseClient(String baseUrl, String anonKey, Sessao sessao) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.anonKey = anonKey;
        this.sessao = sessao;
    }

    /** Resposta HTTP diferente de 2xx. Falhas de rede continuam como {@link IOException} comum. */
    public static class ErroHttp extends IOException {
        public final int codigo;

        ErroHttp(int codigo, String corpo) {
            super("Erro HTTP " + codigo + ": " + corpo);
            this.codigo = codigo;
        }
    }

    public JsonObject entrar(String email, String senha) throws IOException {
        JsonObject corpo = new JsonObject();
        corpo.addProperty("email", email);
        corpo.addProperty("password", senha);
        return token("password", corpo);
    }

    private JsonObject token(String tipo, JsonObject corpo) throws IOException {
        Request req = new Request.Builder()
                .url(baseUrl + "/auth/v1/token?grant_type=" + tipo)
                .addHeader("apikey", anonKey)
                .post(RequestBody.create(corpo.toString(), JSON))
                .build();
        try (Response resp = http.newCall(req).execute()) {
            String texto = resp.body().string();
            if (!resp.isSuccessful()) {
                throw new ErroHttp(resp.code(), texto);
            }
            return JsonParser.parseString(texto).getAsJsonObject();
        }
    }

    private synchronized void renovarToken(String tokenVencido) throws IOException {
        // Outra thread pode já ter renovado enquanto esta esperava.
        if (sessao.usuario() == null || !tokenVencido.equals(sessao.usuario().getToken())) {
            return;
        }
        JsonObject corpo = new JsonObject();
        corpo.addProperty("refresh_token", sessao.refreshToken());
        JsonObject novo = token("refresh_token", corpo);
        sessao.atualizarTokens(novo.get("access_token").getAsString(),
                novo.get("refresh_token").getAsString());
    }

    private byte[] executar(String caminho, String metodo, RequestBody corpo, String... cabecalhos)
            throws IOException {
        for (int tentativa = 0; ; tentativa++) {
            String token = sessao.usuario() == null ? anonKey : sessao.usuario().getToken();
            Request.Builder req = new Request.Builder()
                    .url(baseUrl + caminho)
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer " + token)
                    .method(metodo, corpo);
            for (int i = 0; i < cabecalhos.length; i += 2) {
                req.addHeader(cabecalhos[i], cabecalhos[i + 1]);
            }
            try (Response resp = http.newCall(req.build()).execute()) {
                if (resp.isSuccessful()) {
                    return resp.body().bytes();
                }
                if (resp.code() != 401 || tentativa > 0) {
                    throw new ErroHttp(resp.code(), resp.body().string());
                }
            }
            renovarToken(token);
        }
    }

    public String get(String caminho) throws IOException {
        return new String(executar(caminho, "GET", null), "UTF-8");
    }

    /** Insere ignorando chaves já existentes, o que torna o reenvio seguro. */
    public void inserir(String tabela, String json) throws IOException {
        executar("/rest/v1/" + tabela, "POST", RequestBody.create(json, JSON),
                "Prefer", "resolution=ignore-duplicates,return=minimal");
    }

    /** Atualiza as linhas do filtro e devolve as que mudaram, em JSON. */
    public String atualizar(String caminho, String json) throws IOException {
        return new String(executar(caminho, "PATCH", RequestBody.create(json, JSON),
                "Prefer", "return=representation"), "UTF-8");
    }

    /** Envia um arquivo ao Storage. Se ele já existir, o envio anterior vale. */
    public void enviarArquivo(String caminho, byte[] bytes, String mime) throws IOException {
        try {
            executar("/storage/v1/object/" + caminho, "POST",
                    RequestBody.create(bytes, MediaType.get(mime)));
        } catch (ErroHttp e) {
            if (!e.getMessage().contains("Duplicate") && e.codigo != 409) {
                throw e;
            }
        }
    }

    public byte[] baixarArquivo(String caminho) throws IOException {
        return executar("/storage/v1/object/authenticated/" + caminho, "GET", null);
    }
}
