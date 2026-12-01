package br.unisc.monitoramento.data.model;

/** Resultado de análise de água de um ponto de coleta (AM-07). */
public class AnaliseAgua {
    public String uuidLocal;
    public String pontoId;
    public String parametro;
    public double valor;
    /** AAAA-MM-DD. */
    public String dataColeta;
    public String laudo;
    public String autorNome;
    public boolean sigiloso;
    /** Verdadeiro enquanto a análise só existe no aparelho. */
    public transient boolean pendente;
}
