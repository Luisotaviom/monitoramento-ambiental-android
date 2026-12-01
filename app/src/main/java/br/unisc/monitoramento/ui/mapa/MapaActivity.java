package br.unisc.monitoramento.ui.mapa;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.LinearLayout;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.FolderOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.unisc.monitoramento.data.model.Area;
import br.unisc.monitoramento.data.model.PontoColeta;
import br.unisc.monitoramento.data.model.Propriedade;
import br.unisc.monitoramento.data.repository.CatalogoRepository.Catalogo;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.ui.analises.AnalisesAguaActivity;
import br.unisc.monitoramento.ui.comum.Tela;
import br.unisc.monitoramento.ui.formulario.FormularioActivity;

/**
 * Mapa osmdroid, sem chave de API, com camadas de propriedades, croquis das áreas e pontos
 * de coleta fornecidos pela plataforma (AM-06).
 */
public class MapaActivity extends Tela {

    private MapView mapa;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Configuration.getInstance().setUserAgentValue(getPackageName());
        super.onCreate(savedInstanceState);
        carregar(() -> Repositorios.catalogo().catalogo(), this::desenhar);
    }

    private void desenhar(Catalogo c) {
        // O mapa ocupa a tela toda, sem a rolagem das outras telas.
        LinearLayout raiz = coluna();
        LinearLayout camadas = new LinearLayout(this);
        raiz.addView(camadas);
        mapa = new MapView(this);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        raiz.addView(mapa, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(raiz);

        List<GeoPoint> todos = new ArrayList<>();
        FolderOverlay propriedades = new FolderOverlay();
        for (Propriedade p : c.propriedades) {
            poligono(propriedades, todos, p.getPoligono(), p.getNome(), p.getMunicipio(),
                    Color.rgb(230, 120, 0));
        }
        FolderOverlay areas = new FolderOverlay();
        for (Area a : c.areas) {
            poligono(areas, todos, a.getCroqui(), a.getNome(),
                    String.format(Locale.US, "%.1f ha", a.getHectares()), Color.rgb(30, 100, 200));
        }
        FolderOverlay pontos = new FolderOverlay();
        for (PontoColeta p : c.pontos) {
            Marker m = new Marker(mapa);
            GeoPoint local = new GeoPoint(p.getLatitude(), p.getLongitude());
            todos.add(local);
            m.setPosition(local);
            m.setTitle(p.getNome());
            m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            m.setOnMarkerClickListener((marcador, v) -> {
                abrirPonto(p);
                return true;
            });
            pontos.add(m);
        }
        camada(camadas, "Propriedades", propriedades);
        camada(camadas, "Áreas/croquis", areas);
        camada(camadas, "Pontos", pontos);

        if (!todos.isEmpty()) {
            BoundingBox limites = BoundingBox.fromGeoPoints(todos);
            mapa.addOnFirstLayoutListener((v, e, s, d, b) -> {
                mapa.zoomToBoundingBox(limites.increaseByScale(1.2f), false);
                mapa.invalidate();
            });
        }
    }

    private void poligono(FolderOverlay camada, List<GeoPoint> todos, List<double[]> vertices,
                          String nome, String descricao, int cor) {
        if (vertices == null || vertices.size() < 3) {
            return;
        }
        List<GeoPoint> pontos = new ArrayList<>();
        for (double[] v : vertices) {
            pontos.add(new GeoPoint(v[0], v[1]));
        }
        todos.addAll(pontos);
        Polygon forma = new Polygon(mapa);
        forma.setPoints(pontos);
        forma.setTitle(nome);
        forma.setSnippet(descricao);
        forma.getOutlinePaint().setColor(cor);
        forma.getOutlinePaint().setStrokeWidth(dp(2));
        forma.getFillPaint().setColor(Color.argb(40, Color.red(cor), Color.green(cor),
                Color.blue(cor)));
        camada.add(forma);
    }

    private void camada(LinearLayout barra, String nome, FolderOverlay camada) {
        mapa.getOverlays().add(camada);
        CheckBox opcao = new CheckBox(this);
        opcao.setText(nome);
        opcao.setChecked(true);
        opcao.setOnCheckedChangeListener((v, ligada) -> {
            camada.setEnabled(ligada);
            mapa.invalidate();
        });
        barra.addView(opcao);
    }

    private void abrirPonto(PontoColeta p) {
        if (Repositorios.sessao().usuario().getPerfil().podeColetar()) {
            dialogo(p.getNome(), new String[]{"Nova coleta", "Análises de água"},
                    () -> startActivity(FormularioActivity.novo(this, p.getId())),
                    () -> startActivity(AnalisesAguaActivity.doPonto(this, p.getId())));
        } else {
            dialogo(p.getNome(), new String[]{"Análises de água"},
                    () -> startActivity(AnalisesAguaActivity.doPonto(this, p.getId())));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapa != null) {
            mapa.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapa != null) {
            mapa.onPause();
        }
    }
}
