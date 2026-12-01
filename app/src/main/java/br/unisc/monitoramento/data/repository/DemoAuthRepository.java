package br.unisc.monitoramento.data.repository;

import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.Sessao;
import br.unisc.monitoramento.data.model.Perfil;
import br.unisc.monitoramento.data.model.Usuario;

/** Modo demonstração: aceita qualquer login e deixa escolher o perfil. */
public class DemoAuthRepository implements AuthRepository {

    private final Sessao sessao;

    public DemoAuthRepository(Sessao sessao) {
        this.sessao = sessao;
    }

    @Override
    public void entrar(String login, String senha, Perfil perfil, Callback<Usuario> callback) {
        String nome = login.trim();
        Usuario usuario = new Usuario("demo-" + perfil.name() + "-" + nome, nome, perfil,
                "demo", perfil == Perfil.EMPRESA ? "emp-001" : null);
        sessao.salvar(usuario, "demo");
        callback.onSucesso(usuario);
    }
}
