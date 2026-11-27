package br.unisc.monitoramento.data.repository;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.model.RegistroCampo;
import br.unisc.monitoramento.data.remote.SupabaseClient;

/**
 * Implementação de sincronização de RegistroCampo com Supabase (PostgREST),
 * usando uuid_local para evitar duplicação após reconexão.
 */
public class SupabaseCampoRegistro implements RegistroCampoRepository {

    private final SupabaseClient client;
    private final Gson gson = new Gson();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final List<RegistroCampo> filaLocal = new ArrayList<>();

    public SupabaseRegistroCampoRepository(SupabaseClient client) {
        this.client = client;
    }

    @Override
    public void salvar(RegistroCampo registro, Callback<RegistroCampo> callback) {
        filaLocal.add(registro);
        executor.execute(() -> {
            try {
                JsonObject payload = new JsonObject();
                payload.addProperty("uuid_local", registro.getUuidLocal());
                payload.addProperty("ponto_id", registro.getPontoId());
                payload.add("campos", gson.toJsonTree(registro.getCampos()));
                payload.addProperty("latitude", registro.getLatitude());
                payload.addProperty("longitude", registro.getLongitude());
                payload.addProperty("foto_path", registro.getFotoPath());
                payload.addProperty("criado_em", registro.getCriadoEm());

                // Upsert em /rest/v1/registros_campo?on_conflict=uuid_local
                client.upsertJson(
                        "/rest/v1/registros_campo?on_conflict=uuid_local",
                        gson.toJson(payload),
                        "uuid_local"
                );
                registro.mudarStatus(RegistroCampo.Status.SINCRONIZADO, System.currentTimeMillis());
                if (callback != null) {
                    callback.onSucesso(registro);
                }
            } catch (IOException e) {
                // Mantém PENDENTE na fila local para tentar novamente quando a rede voltar
                registro.mudarStatus(RegistroCampo.Status.PENDENTE, System.currentTimeMillis());
                if (callback != null) {
                    callback.onErro("Sem conexão no momento; registro mantido pendente: " + e.getMessage());
                }
            }
        });
    }
}