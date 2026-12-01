package br.unisc.monitoramento.sync;

/** Decide o que fazer com um registro local diante do que existe no servidor (AM-04). */
public final class RegraSincronizacao {

    public enum Acao {
        INSERIR,
        JA_ENVIADO,
        ATUALIZAR,
        CONFLITO
    }

    private RegraSincronizacao() {
    }

    /**
     * @param versaoServidor     {@code null} se o registro não existe no servidor
     * @param edicaoNoServidor   data da edição guardada no servidor
     * @param versaoBase         versão em que a cópia local se baseia
     * @param edicaoLocal        data da edição local
     */
    public static Acao decidir(Integer versaoServidor, long edicaoNoServidor,
                               int versaoBase, long edicaoLocal) {
        if (versaoServidor == null) {
            return Acao.INSERIR;
        }
        // Mesma edição: o envio chegou, mas a resposta se perdeu. Não duplica.
        if (edicaoNoServidor == edicaoLocal) {
            return Acao.JA_ENVIADO;
        }
        return versaoServidor == versaoBase ? Acao.ATUALIZAR : Acao.CONFLITO;
    }
}
