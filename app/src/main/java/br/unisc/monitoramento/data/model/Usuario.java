package br.unisc.monitoramento.data.model;

/** Usuário autenticado. O token JWT será preenchido quando a API estiver disponível. */
public class Usuario {

    private final String login;
    private final Perfil perfil;
    private final String token;
    private String id;
    private String empresaId;

    public Usuario(String login, Perfil perfil, String token) {
        this.login = login;
        this.perfil = perfil;
        this.token = token;
    }

    public Usuario(String id, String login, Perfil perfil, String token, String empresaId) {
        this(login, perfil, token);
        this.id = id;
        this.empresaId = empresaId;
    }

    public String getId() {
        return id;
    }

    public String getEmpresaId() {
        return empresaId;
    }

    public String getLogin() {
        return login;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public String getToken() {
        return token;
    }
}
