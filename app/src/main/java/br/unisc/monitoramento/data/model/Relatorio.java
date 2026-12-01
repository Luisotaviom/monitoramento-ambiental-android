package br.unisc.monitoramento.data.model;

/** Relatório PDF ou Excel disponibilizado pelo serviço (AM-09). */
public class Relatorio {
    public String id;
    public String projetoId;
    public String titulo;
    /** Nome do arquivo no armazenamento. */
    public String arquivo;
    public String mime;
    public boolean sigiloso;
}
