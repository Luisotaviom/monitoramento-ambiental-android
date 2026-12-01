package br.unisc.monitoramento.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import br.unisc.monitoramento.data.model.Perfil;
import br.unisc.monitoramento.data.model.Usuario;

public class PermissoesTest {

    private final Usuario empresa = new Usuario("1", "e", Perfil.EMPRESA, "t", "emp-001");
    private final Usuario tecnico = new Usuario("2", "t", Perfil.EQUIPE_TECNICA, "t", null);

    @Test
    public void empresaVeApenasOsPropriosProjetosAbertos() {
        assertTrue(Permissoes.veProjeto(empresa, "emp-001"));
        assertFalse(Permissoes.veProjeto(empresa, "emp-002"));
        assertFalse(Permissoes.veItem(empresa, true));
        assertTrue(Permissoes.veItem(empresa, false));
        assertFalse(Perfil.EMPRESA.podeColetar());
    }

    @Test
    public void equipeVeTudoEColeta() {
        assertTrue(Permissoes.veProjeto(tecnico, "emp-002"));
        assertTrue(Permissoes.veItem(tecnico, true));
        assertTrue(Perfil.EQUIPE_TECNICA.podeColetar());
    }
}
