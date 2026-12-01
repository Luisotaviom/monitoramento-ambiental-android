package br.unisc.monitoramento.util;

import java.util.Locale;

import br.unisc.monitoramento.data.model.LimiteConama;

/** Comparação de um valor medido com o limite recebido da plataforma (AM-07). */
public final class Conama {

    public enum Situacao {
        DENTRO("Dentro do limite"),
        FORA("FORA do limite"),
        SEM_LIMITE("Sem limite informado");

        public final String rotulo;

        Situacao(String rotulo) {
            this.rotulo = rotulo;
        }
    }

    private Conama() {
    }

    public static Situacao comparar(double valor, LimiteConama limite) {
        if (limite == null || (limite.minimo == null && limite.maximo == null)) {
            return Situacao.SEM_LIMITE;
        }
        boolean fora = (limite.minimo != null && valor < limite.minimo)
                || (limite.maximo != null && valor > limite.maximo);
        return fora ? Situacao.FORA : Situacao.DENTRO;
    }

    public static String faixa(LimiteConama l) {
        if (l == null || (l.minimo == null && l.maximo == null)) {
            return "-";
        }
        String u = l.unidade == null || l.unidade.isEmpty() ? "" : " " + l.unidade;
        if (l.minimo == null) {
            return String.format(Locale.US, "máx. %.1f%s", l.maximo, u);
        }
        if (l.maximo == null) {
            return String.format(Locale.US, "mín. %.1f%s", l.minimo, u);
        }
        return String.format(Locale.US, "%.1f a %.1f%s", l.minimo, l.maximo, u);
    }
}
