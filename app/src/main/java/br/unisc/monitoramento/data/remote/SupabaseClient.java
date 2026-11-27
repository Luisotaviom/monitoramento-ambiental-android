package br.unisc.monitoramento.data.remote;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/** Cliente HTTP leve para endpoints REST e Storage do Supabase. */
public class SupabaseClient {

    public static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final String baseUrl; // Ex.: https://SEU-PROJETO.supabase.co
    private final String anonKey;
    private String accessToken;
    private final OkHttpClient httpClient;

    public SupabaseClient(String baseUrl, String anonKey) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.anonKey = anonKey;
        this.accessToken = anonKey;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build();
    }

    public void definirAccessToken(String token) {
        this.accessToken = (token == null || token.isEmpty()) ? anonKey : token;
    }

    public Request.Builder novoRequest(String caminhoRelativo) {
        String url = caminhoRelativo.startsWith("http")
                ? caminhoRelativo
                : baseUrl + (caminhoRelativo.startsWith("/") ? caminhoRelativo : "/" + caminhoRelativo);
        return new Request.Builder()
                .url(url)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer " + accessToken);
    }

    public String getJson(String caminhoRelativo) throws IOException {
        Request req = novoRequest(caminhoRelativo).get().build();
        try (Response resp = httpClient.newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) {
                throw new IOException("Erro HTTP " + resp.code() + " ao consultar Supabase");
            }
            return resp.body().string();
        }
    }

    public String upsertJson(String caminhoRelativo, String jsonBody, String colunaConflito) throws IOException {
        RequestBody body = RequestBody.create(jsonBody, JSON);
        Request req = novoRequest(caminhoRelativo)
                // Prefer: resolution=merge-duplicates evita duplicar registros com o mesmo uuid_local
                .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();
        try (Response resp = httpClient.newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) {
                throw new IOException("Erro HTTP " + resp.code() + " ao enviar para Supabase");
            }
            return resp.body().string();
        }
    }

    public byte[] baixarBytes(String caminhoRelativo) throws IOException {
        Request req = novoRequest(caminhoRelativo).get().build();
        try (Response resp = httpClient.newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) {
                throw new IOException("Erro HTTP " + resp.code() + " ao baixar arquivo do Supabase");
            }
            return resp.body().bytes();
        }
    }
}