package br.unisc.monitoramento.data.repository;

import android.content.Context;

import br.unisc.monitoramento.BuildConfig;
import br.unisc.monitoramento.data.FonteDados;
import br.unisc.monitoramento.data.Sessao;
import br.unisc.monitoramento.data.local.BancoLocal;
import br.unisc.monitoramento.data.remote.SupabaseClient;
import br.unisc.monitoramento.sync.SincronizacaoWorker;

/**
 * Instâncias compartilhadas. Com SUPABASE_URL e SUPABASE_ANON_KEY em
 * {@code local.properties} o app usa o servidor; sem eles, o modo demonstração.
 */
public final class Repositorios {

    private static Sessao sessao;
    private static SupabaseClient cliente;
    private static BancoLocal banco;
    private static CatalogoRepository catalogo;
    private static RoomRegistroRepository registros;
    private static AuthRepository auth;

    private Repositorios() {
    }

    public static synchronized void iniciar(Context contexto) {
        if (sessao != null) {
            return;
        }
        Context app = contexto.getApplicationContext();
        sessao = new Sessao(app);
        if (!modoDemo()) {
            cliente = new SupabaseClient(BuildConfig.SUPABASE_URL,
                    BuildConfig.SUPABASE_ANON_KEY, sessao);
        }
        banco = BancoLocal.criar(app);
        catalogo = new CatalogoRepository(new FonteDados(app, cliente, sessao), sessao, modoDemo());
        registros = new RoomRegistroRepository(banco.fila(), sessao,
                () -> SincronizacaoWorker.agendar(app));
        auth = modoDemo() ? new DemoAuthRepository(sessao)
                : new SupabaseAuthRepository(cliente, sessao);
    }

    public static boolean modoDemo() {
        return BuildConfig.SUPABASE_URL.isEmpty() || BuildConfig.SUPABASE_ANON_KEY.isEmpty();
    }

    public static Sessao sessao() {
        return sessao;
    }

    /** {@code null} no modo demonstração. */
    public static SupabaseClient cliente() {
        return cliente;
    }

    public static BancoLocal banco() {
        return banco;
    }

    public static CatalogoRepository catalogo() {
        return catalogo;
    }

    public static RoomRegistroRepository registros() {
        return registros;
    }

    public static AuthRepository auth() {
        return auth;
    }
}
