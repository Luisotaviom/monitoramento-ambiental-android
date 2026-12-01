package br.unisc.monitoramento.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

import br.unisc.monitoramento.data.model.RegistroCampo;

public class ConsolidadoTest {

    private static RegistroCampo registro(RegistroCampo.Status status, long editado) {
        RegistroCampo r = new RegistroCampo("u", "p", null, 0, 0, null, 1);
        r.restaurar(status, editado, null);
        return r;
    }

    @Test
    public void pendenteLocalPrevaleceSemDuplicar() {
        RegistroCampo local = registro(RegistroCampo.Status.PENDENTE, 5);
        List<RegistroCampo> lista = Consolidado.unir(
                Collections.singletonList(registro(RegistroCampo.Status.SINCRONIZADO, 9)),
                Collections.singletonList(local));
        assertEquals(1, lista.size());
        assertSame(local, lista.get(0));
    }

    @Test
    public void servidorMaisNovoSubstituiCopiaJaEnviada() {
        RegistroCampo remoto = registro(RegistroCampo.Status.SINCRONIZADO, 9);
        assertSame(remoto, Consolidado.unir(Collections.singletonList(remoto),
                Collections.singletonList(registro(RegistroCampo.Status.SINCRONIZADO, 5))).get(0));
    }
}
