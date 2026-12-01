package br.unisc.monitoramento.data.model;

/** Linha do histórico de um registro, gravada pelo servidor (AM-11). */
public class Alteracao {
    public String uuidLocal;
    public String autorNome;
    public String acao;
    public int versao;
    /** Data e hora no formato ISO 8601. */
    public String em;
}
