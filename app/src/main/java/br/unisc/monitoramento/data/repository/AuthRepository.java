package br.unisc.monitoramento.data.repository;

import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.model.Perfil;
import br.unisc.monitoramento.data.model.Usuario;

/** Autenticação (AM-01). */
public interface AuthRepository {

    /**
     * Entra e guarda a sessão.
     *
     * @param perfil usado só no modo demonstração; no servidor o perfil vem do cadastro.
     */
    void entrar(String login, String senha, Perfil perfil, Callback<Usuario> callback);
}
