package br.unisc.monitoramento.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import br.unisc.monitoramento.data.model.LimiteConama;

public class ConamaTest {

    private static LimiteConama limite(Double min, Double max) {
        LimiteConama l = new LimiteConama();
        l.minimo = min;
        l.maximo = max;
        return l;
    }

    @Test
    public void comparaComMinimoEMaximoInclusivos() {
        assertEquals(Conama.Situacao.DENTRO, Conama.comparar(6.0, limite(6.0, 9.0)));
        assertEquals(Conama.Situacao.DENTRO, Conama.comparar(9.0, limite(6.0, 9.0)));
        assertEquals(Conama.Situacao.FORA, Conama.comparar(5.9, limite(6.0, 9.0)));
        assertEquals(Conama.Situacao.FORA, Conama.comparar(101, limite(null, 100.0)));
        assertEquals(Conama.Situacao.FORA, Conama.comparar(4.2, limite(5.0, null)));
    }

    @Test
    public void semLimiteNaoClassifica() {
        assertEquals(Conama.Situacao.SEM_LIMITE, Conama.comparar(1, null));
        assertEquals(Conama.Situacao.SEM_LIMITE, Conama.comparar(1, limite(null, null)));
    }
}
