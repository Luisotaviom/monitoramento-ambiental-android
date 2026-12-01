package br.unisc.monitoramento.ui.estrutura;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.unisc.monitoramento.R;
import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.Tarefas;
import br.unisc.monitoramento.data.model.Area;
import br.unisc.monitoramento.data.model.Documento;
import br.unisc.monitoramento.data.model.Etapa;
import br.unisc.monitoramento.data.model.PontoColeta;
import br.unisc.monitoramento.data.model.Propriedade;
import br.unisc.monitoramento.data.repository.CatalogoRepository;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.databinding.ActivityListaEstruturaBinding;
import br.unisc.monitoramento.ui.comum.ItemAdapter;
import br.unisc.monitoramento.ui.comum.ItemLista;
import br.unisc.monitoramento.ui.formulario.FormularioActivity;

/**
 * Lista de um nível da estrutura de um projeto: propriedades, áreas, pontos de coleta,
 * etapas ou documentos.
 */
public class ListaEstruturaActivity extends AppCompatActivity {

    private static final String EXTRA_NIVEL = "extra_nivel";
    private static final String EXTRA_PAI_ID = "extra_pai_id";
    private static final String EXTRA_TITULO = "extra_titulo";

    public enum Nivel {
        PROPRIEDADES,
        AREAS,
        PONTOS,
        ETAPAS,
        DOCUMENTOS
    }

    private ActivityListaEstruturaBinding binding;
    private Nivel nivel;
    private String paiId;

    public static Intent intent(Context contexto, Nivel nivel, String paiId, String titulo) {
        return new Intent(contexto, ListaEstruturaActivity.class)
                .putExtra(EXTRA_NIVEL, nivel.name())
                .putExtra(EXTRA_PAI_ID, paiId)
                .putExtra(EXTRA_TITULO, titulo);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityListaEstruturaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        nivel = Nivel.valueOf(getIntent().getStringExtra(EXTRA_NIVEL));
        paiId = getIntent().getStringExtra(EXTRA_PAI_ID);
        binding.textoTitulo.setText(getIntent().getStringExtra(EXTRA_TITULO));

        binding.lista.setLayoutManager(new LinearLayoutManager(this));
        binding.lista.setAdapter(new ItemAdapter(this::aoClicar));

        carregar();
    }

    private void carregar() {
        binding.progresso.setVisibility(View.VISIBLE);
        binding.textoErro.setVisibility(View.GONE);
        Tarefas.executar(this::itens, new Callback<List<ItemLista>>() {
            @Override
            public void onSucesso(List<ItemLista> itens) {
                binding.progresso.setVisibility(View.GONE);
                if (itens.isEmpty()) {
                    onErro(getString(R.string.lista_vazia));
                    return;
                }
                ((ItemAdapter) binding.lista.getAdapter()).definirItens(itens);
            }

            @Override
            public void onErro(String mensagem) {
                binding.progresso.setVisibility(View.GONE);
                binding.textoErro.setText(mensagem);
                binding.textoErro.setVisibility(View.VISIBLE);
            }
        });
    }

    private List<ItemLista> itens() throws Exception {
        CatalogoRepository repo = Repositorios.catalogo();
        List<ItemLista> lista = new ArrayList<>();
        switch (nivel) {
            case PROPRIEDADES:
                for (Propriedade p : repo.catalogo().propriedades) {
                    if (p.getProjetoId().equals(paiId)) {
                        lista.add(new ItemLista(p.getId(), p.getNome(), p.getMunicipio()
                                + (p.isSigiloso() ? " · sigiloso" : ""), p));
                    }
                }
                break;
            case AREAS:
                for (Area a : repo.catalogo().areas) {
                    if (a.getPropriedadeId().equals(paiId)) {
                        lista.add(new ItemLista(a.getId(), a.getNome(),
                                String.format(Locale.US, "%.1f ha", a.getHectares()), a));
                    }
                }
                break;
            case PONTOS:
                for (PontoColeta p : repo.catalogo().pontos) {
                    if (p.getAreaId().equals(paiId)) {
                        lista.add(new ItemLista(p.getId(), p.getNome(), String.format(Locale.US,
                                "%.4f, %.4f", p.getLatitude(), p.getLongitude()), p));
                    }
                }
                break;
            case ETAPAS:
                for (Etapa e : repo.etapas(paiId)) {
                    lista.add(new ItemLista(e.getId(), e.getNome(),
                            e.getInicioPrevisto() + " a " + e.getFimPrevisto() + " · "
                                    + e.getSituacao().replace('_', ' '), e));
                }
                break;
            case DOCUMENTOS:
                for (Documento d : repo.documentos(paiId)) {
                    lista.add(new ItemLista(d.id, d.titulo,
                            d.sigiloso ? "Sigiloso" : "Aberto", d));
                }
                break;
            default:
                break;
        }
        return lista;
    }

    private void aoClicar(ItemLista item) {
        switch (nivel) {
            case PROPRIEDADES:
                startActivity(intent(this, Nivel.AREAS, item.getId(), item.getTitulo()));
                break;
            case AREAS:
                startActivity(intent(this, Nivel.PONTOS, item.getId(), item.getTitulo()));
                break;
            case PONTOS:
                if (Repositorios.sessao().usuario().getPerfil().podeColetar()) {
                    startActivity(FormularioActivity.novo(this, item.getId()));
                } else {
                    Toast.makeText(this, "Seu perfil permite apenas consulta.",
                            Toast.LENGTH_SHORT).show();
                }
                break;
            case DOCUMENTOS:
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse(((Documento) item.getOrigem()).url)));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(this, "Nenhum app abre este documento.",
                            Toast.LENGTH_SHORT).show();
                }
                break;
            default:
                break;
        }
    }
}
