package br.unisc.monitoramento.location;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

/** Leitura da posição atual pelo FusedLocationProviderClient (AM-05). */
public class LocationHelper {

    public static final String[] PERMISSOES_LOCALIZACAO = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    public interface Resposta {
        void onCoordenada(double latitude, double longitude);

        void onFalha(String motivo);
    }

    private final Context context;
    private final FusedLocationProviderClient fusedClient;

    public LocationHelper(Context context) {
        this.context = context.getApplicationContext();
        this.fusedClient = LocationServices.getFusedLocationProviderClient(this.context);
    }

    public boolean temPermissaoLocalizacao() {
        for (String permissao : PERMISSOES_LOCALIZACAO) {
            if (ContextCompat.checkSelfPermission(context, permissao)
                    == PackageManager.PERMISSION_GRANTED) {
                return true;
            }
        }
        return false;
    }

    @SuppressLint("MissingPermission")
    public void capturarLocalizacaoAtual(Resposta resposta) {
        if (!temPermissaoLocalizacao()) {
            resposta.onFalha("Permissão de localização negada.");
            return;
        }
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY,
                        new CancellationTokenSource().getToken())
                .addOnSuccessListener((Location local) -> {
                    if (local != null) {
                        resposta.onCoordenada(local.getLatitude(), local.getLongitude());
                    } else {
                        resposta.onFalha("GPS sem sinal. Verifique se a localização está ligada.");
                    }
                })
                .addOnFailureListener(e -> resposta.onFalha("Falha no GPS: " + e.getMessage()));
    }
}
