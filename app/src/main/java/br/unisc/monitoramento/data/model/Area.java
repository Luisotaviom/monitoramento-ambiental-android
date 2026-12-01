package br.unisc.monitoramento.data.model;

import java.util.List;

/** Área de uma propriedade (AM-02). */
public class Area {

    private final String id;
    private final String propriedadeId;
    private final String nome;
    private final double hectares;
    /** Croqui: vértices [latitude, longitude]. */
    private List<double[]> croqui;

    public Area(String id, String propriedadeId, String nome, double hectares) {
        this.id = id;
        this.propriedadeId = propriedadeId;
        this.nome = nome;
        this.hectares = hectares;
    }

    public String getId() {
        return id;
    }

    public String getPropriedadeId() {
        return propriedadeId;
    }

    public String getNome() {
        return nome;
    }

    public List<double[]> getCroqui() {
        return croqui;
    }

    public double getHectares() {
        return hectares;
    }
}
