package br.unisc.monitoramento.sync;

import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import br.unisc.monitoramento.data.model.RegistroCampo;
import br.unisc.monitoramento.data.remote.SupabaseClient;
import br.unisc.monitoramento.data.repository.CatalogoRepository;

/** Formato da tabela {@code registros_campo} na API. */
public class RegistroRemoto {
    public String uuidLocal;
    public String pontoId;
    public String projetoId;
    public Map<String, String> campos;
    public double latitude;
    public double longitude;
    public String fotoPath;
    public long criadoEm;
    public long atualizadoEm;
    public String autorId;
    public String autorNome;
    /** Definidos pelo servidor; nulos no envio. */
    public Integer versao;
    public String sincronizadoEm;

    public static List<RegistroRemoto> lista(String json) {
        return CatalogoRepository.GSON.fromJson(json,
                new TypeToken<List<RegistroRemoto>>() { }.getType());
    }

    public static List<RegistroRemoto> buscar(SupabaseClient cliente, String filtro)
            throws IOException {
        return lista(cliente.get("/rest/v1/registros_campo?select=*" + filtro));
    }

    public RegistroCampo paraModelo() {
        RegistroCampo r = new RegistroCampo(uuidLocal, pontoId, campos, latitude, longitude,
                fotoPath, criadoEm);
        long envio = atualizadoEm;
        if (sincronizadoEm != null) {
            envio = Datas.deIso(sincronizadoEm, atualizadoEm);
        }
        r.restaurar(RegistroCampo.Status.SINCRONIZADO, atualizadoEm, envio);
        r.setProjetoId(projetoId);
        r.setAutor(autorId, autorNome);
        r.setVersaoBase(versao == null ? 0 : versao);
        return r;
    }
}
