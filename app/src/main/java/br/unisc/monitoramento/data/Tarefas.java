package br.unisc.monitoramento.data;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Executa trabalho de disco e rede fora da tela e responde na thread principal. */
public final class Tarefas {

    private static final ExecutorService FUNDO = Executors.newFixedThreadPool(3);

    private Tarefas() {
    }

    public static <T> void executar(Callable<T> trabalho, Callback<T> callback) {
        Handler principal = new Handler(Looper.getMainLooper());
        FUNDO.execute(() -> {
            try {
                T resultado = trabalho.call();
                principal.post(() -> callback.onSucesso(resultado));
            } catch (Exception e) {
                String mensagem = e.getMessage() == null ? "Falha inesperada." : e.getMessage();
                principal.post(() -> callback.onErro(mensagem));
            }
        });
    }
}
