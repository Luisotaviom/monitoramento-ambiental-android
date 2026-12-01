package br.unisc.monitoramento.data.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.unisc.monitoramento.data.model.RegistroCampo;

/** Junta os registros do servidor com a fila local, sem repetir uuid. */
public final class Consolidado {

    private Consolidado() {
    }

    /** A cópia local vale enquanto não foi enviada ou se for tão recente quanto a do servidor. */
    public static List<RegistroCampo> unir(List<RegistroCampo> servidor, List<RegistroCampo> locais) {
        Map<String, RegistroCampo> mapa = new LinkedHashMap<>();
        for (RegistroCampo r : servidor) {
            mapa.put(r.getUuidLocal(), r);
        }
        for (RegistroCampo local : locais) {
            RegistroCampo remoto = mapa.get(local.getUuidLocal());
            if (remoto == null
                    || local.getStatus() != RegistroCampo.Status.SINCRONIZADO
                    || local.getAtualizadoEm() >= remoto.getAtualizadoEm()) {
                mapa.put(local.getUuidLocal(), local);
            }
        }
        List<RegistroCampo> lista = new ArrayList<>(mapa.values());
        lista.sort((a, b) -> Long.compare(b.getCriadoEm(), a.getCriadoEm()));
        return lista;
    }
}
