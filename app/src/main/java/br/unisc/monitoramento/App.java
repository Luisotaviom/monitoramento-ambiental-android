package br.unisc.monitoramento;

import android.app.Application;

import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.sync.SincronizacaoWorker;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Repositorios.iniciar(this);
        if (Repositorios.sessao().usuario() != null) {
            SincronizacaoWorker.agendar(this);
        }
    }
}
