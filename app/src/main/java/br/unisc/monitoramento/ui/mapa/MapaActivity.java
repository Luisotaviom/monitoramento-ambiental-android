package br.unisc.monitoramento.ui.mapa;

import android.content.Intent;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

import java.util.Arrays;
import java.util.List;

import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.model.PontoColeta;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.ui.formulario.FormularioActivity;

/**
 * Mapa interativo com osmdroid (sem necessidade de chave de API), exibindo
 * propriedades/áreas/croquis (imagem, KML ou shapefile já processados pela API)
 * e pontos de coleta (PontoColeta).
 */
public class MapaActivity extends AppCompatActivity {

    private MapView mapView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().setUserAgentValue(getPackageName());

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);

        TextView infoCamadas = new TextView(this);
        infoCamadas.setPadding(24, 16, 24, 16);
        infoCamadas.setText("Camadas (API): Propriedade, Área, Croqui / KML / Shapefile");
        layout.addView(infoCamadas);

        mapView = new MapView(this);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        layout.addView(mapView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        setContentView(layout);

        IMapController controller = mapView.getController();
        controller.setZoom(15.0);
        controller.setCenter(new GeoPoint(-29.717, -52.429));

        adicionarCamadaCroquiArea();
        carregarPontosDoRepositorio();
    }

    private void adicionarCamadaCroquiArea() {
        // Camada/croqui já processado pela API (ex.: polígono proveniente de KML/Shapefile/croqui)
        Polygon camadaArea = new Polygon(mapView);
        camadaArea.setPoints(Arrays.asList(
                new GeoPoint(-29.715, -52.432),
                new GeoPoint(-29.715, -52.426),
                new GeoPoint(-29.720, -52.426),
                new GeoPoint(-29.720, -52.432)
        ));
        camadaArea.setTitle("Área / Croqui (API)");
        mapView.getOverlays().add(camadaArea);
    }

    private void carregarPontosDoRepositorio() {
        Repositorios.pontos().listarPontos("area-default", new Callback<List<PontoColeta>>() {
            @Override
            public void onSucesso(List<PontoColeta> pontos) {
                if (pontos == null || pontos.isEmpty()) {
                    adicionarPontosFallback();
                    return;
                }
                renderizarPontos(pontos);
                mapView.invalidate();
            }

            @Override
            public void onErro(String mensagem) {
                adicionarPontosFallback();
                mapView.invalidate();
            }
        });
    }

    private void adicionarPontosFallback() {
        renderizarPontos(Arrays.asList(
                new PontoColeta("p1", "a1", "Ponto Rio Pardinho 01", -29.717, -52.429, null),
                new PontoColeta("p2", "a1", "Ponto Nascente 02", -29.7185, -52.4275, null)
        ));
    }

    private void renderizarPontos(List<PontoColeta> pontos) {
        for (PontoColeta ponto : pontos) {
            Marker marker = new Marker(mapView);
            marker.setPosition(new GeoPoint(ponto.getLatitude(), ponto.getLongitude()));
            marker.setTitle(ponto.getNome());
            marker.setSnippet("Toque para abrir coleta");
            BitmapDrawable icone = (BitmapDrawable) ContextCompat.getDrawable(
                    this, android.R.drawable.ic_menu_mylocation);
            if (icone != null) {
                marker.setIcon(icone);
            }
            marker.setOnMarkerClickListener((m, mv) -> {
                Toast.makeText(this, "Abrindo " + ponto.getNome(), Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, FormularioActivity.class);
                intent.putExtra(FormularioActivity.EXTRA_PONTO_ID, ponto.getId());
                intent.putExtra(FormularioActivity.EXTRA_PONTO_NOME, ponto.getNome());
                intent.putExtra(FormularioActivity.EXTRA_LATITUDE, ponto.getLatitude());
                intent.putExtra(FormularioActivity.EXTRA_LONGITUDE, ponto.getLongitude());
                startActivity(intent);
                return true;
            });
            mapView.getOverlays().add(marker);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }
}