package br.unisc.monitoramento.ui.comum;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

import br.unisc.monitoramento.data.local.AnaliseEntity;
import br.unisc.monitoramento.data.model.AnaliseAgua;
import br.unisc.monitoramento.data.model.LimiteConama;
import br.unisc.monitoramento.data.repository.Repositorios;

/** Análises da plataforma somadas às registradas no aparelho. */
public final class UnirAnalises {

    private UnirAnalises() {
    }

    /** Use fora da thread principal. Mais recentes primeiro. */
    public static List<AnaliseAgua> todas() throws IOException {
        Map<String, AnaliseAgua> mapa = new LinkedHashMap<>();
        for (AnaliseAgua a : Repositorios.catalogo().analises()) {
            mapa.put(a.uuidLocal, a);
        }
        String autor = Repositorios.sessao().usuario().getId();
        for (AnaliseEntity e : Repositorios.banco().fila().analisesDoAutor(autor)) {
            if (e.sincronizado && mapa.containsKey(e.uuidLocal)) {
                continue;
            }
            AnaliseAgua a = new AnaliseAgua();
            a.uuidLocal = e.uuidLocal;
            a.pontoId = e.pontoId;
            a.parametro = e.parametro;
            a.valor = e.valor;
            a.dataColeta = e.dataColeta;
            a.laudo = e.laudo;
            a.autorNome = e.autorNome;
            a.pendente = !e.sincronizado;
            mapa.put(a.uuidLocal, a);
        }
        List<AnaliseAgua> lista = new ArrayList<>(mapa.values());
        lista.sort((x, y) -> y.dataColeta.compareTo(x.dataColeta));
        return lista;
    }

    public static LimiteConama limite(List<LimiteConama> limites, String parametro) {
        for (LimiteConama l : limites) {
            if (l.parametro.equals(parametro)) {
                return l;
            }
        }
        return null;
    }
}
