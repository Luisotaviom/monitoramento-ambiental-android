package br.unisc.monitoramento.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.io.IOException;
import java.security.GeneralSecurityException;

import br.unisc.monitoramento.data.model.Perfil;
import br.unisc.monitoramento.data.model.Usuario;

/** Sessão do usuário, com os tokens cifrados por uma chave do Android Keystore (AM-12). */
public final class Sessao {

    private final SharedPreferences prefs;

    public Sessao(Context contexto) {
        try {
            prefs = EncryptedSharedPreferences.create(
                    "sessao",
                    MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
                    contexto,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("Não foi possível abrir a sessão segura", e);
        }
    }

    public void salvar(Usuario usuario, String refreshToken) {
        prefs.edit()
                .putString("id", usuario.getId())
                .putString("login", usuario.getLogin())
                .putString("perfil", usuario.getPerfil().name())
                .putString("empresa", usuario.getEmpresaId())
                .putString("token", usuario.getToken())
                .putString("refresh", refreshToken)
                .apply();
    }

    public void atualizarTokens(String token, String refreshToken) {
        prefs.edit().putString("token", token).putString("refresh", refreshToken).apply();
    }

    /** Usuário autenticado, ou {@code null}. */
    public Usuario usuario() {
        String id = prefs.getString("id", null);
        if (id == null) {
            return null;
        }
        return new Usuario(id,
                prefs.getString("login", ""),
                Perfil.valueOf(prefs.getString("perfil", Perfil.EMPRESA.name())),
                prefs.getString("token", null),
                prefs.getString("empresa", null));
    }

    public String refreshToken() {
        return prefs.getString("refresh", null);
    }

    public void sair() {
        prefs.edit().clear().apply();
    }
}
