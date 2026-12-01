package br.unisc.monitoramento.data.repository;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;

import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.Sessao;
import br.unisc.monitoramento.data.Tarefas;
import br.unisc.monitoramento.data.model.Perfil;
import br.unisc.monitoramento.data.model.Usuario;
import br.unisc.monitoramento.data.remote.SupabaseClient;

/** Login com e-mail e senha no Supabase Auth; o JWT identifica o usuário nas APIs. */
public class SupabaseAuthRepository implements AuthRepository {

    private final SupabaseClient cliente;
    private final Sessao sessao;

    public SupabaseAuthRepository(SupabaseClient cliente, Sessao sessao) {
        this.cliente = cliente;
        this.sessao = sessao;
    }

    @Override
    public void entrar(String login, String senha, Perfil ignorado, Callback<Usuario> callback) {
        Tarefas.executar(() -> autenticar(login.trim(), senha), callback);
    }

    private Usuario autenticar(String email, String senha) throws IOException {
        JsonObject resposta;
        try {
            resposta = cliente.entrar(email, senha);
        } catch (SupabaseClient.ErroHttp e) {
            throw new IOException(e.codigo == 400 ? "E-mail ou senha inválidos." : e.getMessage());
        } catch (IOException semRede) {
            throw new IOException("Sem conexão. O primeiro acesso precisa de internet.");
        }
        String token = resposta.get("access_token").getAsString();
        String refresh = resposta.get("refresh_token").getAsString();
        String id = resposta.getAsJsonObject("user").get("id").getAsString();

        // Grava uma sessão provisória para consultar o próprio perfil com o JWT.
        sessao.salvar(new Usuario(id, email, Perfil.EMPRESA, token, null), refresh);
        try {
            JsonArray linhas = JsonParser.parseString(
                    cliente.get("/rest/v1/perfis?select=*&user_id=eq." + id)).getAsJsonArray();
            if (linhas.size() == 0) {
                throw new IOException("Usuário sem perfil cadastrado na plataforma.");
            }
            JsonObject linha = linhas.get(0).getAsJsonObject();
            Usuario usuario = new Usuario(id,
                    linha.get("nome").getAsString(),
                    Perfil.valueOf(linha.get("perfil").getAsString()),
                    token,
                    linha.get("empresa_id").isJsonNull() ? null : linha.get("empresa_id").getAsString());
            sessao.salvar(usuario, refresh);
            return usuario;
        } catch (IOException | RuntimeException e) {
            sessao.sair();
            throw e;
        }
    }
}
