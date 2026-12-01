package br.unisc.monitoramento.util;

import br.unisc.monitoramento.data.model.Perfil;
import br.unisc.monitoramento.data.model.Usuario;

/** Regras de acesso (AM-01), espelhadas nas políticas RLS de {@code supabase/schema.sql}. */
public final class Permissoes {

    private Permissoes() {
    }

    /** Empresa vê apenas os próprios projetos. */
    public static boolean veProjeto(Usuario u, String empresaId) {
        return u.getPerfil() != Perfil.EMPRESA
                || (u.getEmpresaId() != null && u.getEmpresaId().equals(empresaId));
    }

    /** Empresa não vê itens sigilosos. */
    public static boolean veItem(Usuario u, boolean sigiloso) {
        return !sigiloso || u.getPerfil() != Perfil.EMPRESA;
    }
}
