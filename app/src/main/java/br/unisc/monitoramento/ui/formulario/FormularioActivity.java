package br.unisc.monitoramento.ui.formulario;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import br.unisc.monitoramento.R;
import br.unisc.monitoramento.camera.CameraHelper;
import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.Tarefas;
import br.unisc.monitoramento.data.model.CampoFormulario;
import br.unisc.monitoramento.data.model.PontoColeta;
import br.unisc.monitoramento.data.model.RegistroCampo;
import br.unisc.monitoramento.data.model.Usuario;
import br.unisc.monitoramento.data.repository.CatalogoRepository.Catalogo;
import br.unisc.monitoramento.data.repository.Repositorios;
import br.unisc.monitoramento.databinding.ActivityFormularioBinding;
import br.unisc.monitoramento.location.LocationHelper;
import br.unisc.monitoramento.util.ValidadorFormulario;

/**
 * Formulário de campo montado a partir da definição da plataforma (AM-03), com GPS e foto
 * (AM-05). Também edita um registro existente.
 */
public class FormularioActivity extends AppCompatActivity {

    private static final String EXTRA_PONTO_ID = "extra_ponto_id";
    private static final String EXTRA_UUID = "extra_uuid";
    /** Campo extra que registra de onde vieram as coordenadas. */
    private static final String ORIGEM = "_origem_coordenada";

    private ActivityFormularioBinding binding;
    private final List<CampoView> campos = new ArrayList<>();
    private String pontoId;
    private Dados dados;
    private Bundle estado;

    private double latitude;
    private double longitude;
    private String origemCoordenada;
    private String fotoPath;
    private String fotoEmCaptura;

    private TextView textoCoordenadas;
    private ImageView previa;
    private LocationHelper gps;

    private static class Dados {
        Catalogo catalogo;
        List<CampoFormulario> definicoes;
        RegistroCampo existente;
    }

    /** Uma linha do formulário: campo de entrada e área de erro. */
    private static class CampoView {
        final CampoFormulario definicao;
        final EditText edit;
        final Spinner spinner;
        final TextView erro;

        CampoView(CampoFormulario definicao, EditText edit, Spinner spinner, TextView erro) {
            this.definicao = definicao;
            this.edit = edit;
            this.spinner = spinner;
            this.erro = erro;
        }

        String valor() {
            if (spinner != null) {
                return spinner.getSelectedItemPosition() <= 0
                        ? "" : spinner.getSelectedItem().toString();
            }
            return edit.getText().toString().trim();
        }

        void definir(String valor) {
            if (valor == null) {
                return;
            }
            if (spinner != null) {
                spinner.setSelection(definicao.getOpcoes().indexOf(valor) + 1);
            } else {
                edit.setText(valor);
            }
        }

        void mostrarErro(String mensagem) {
            erro.setText(mensagem);
            erro.setVisibility(mensagem == null ? View.GONE : View.VISIBLE);
        }
    }

    private final ActivityResultLauncher<String[]> pedirGps = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), r -> lerGps());

    private final ActivityResultLauncher<String> pedirCamera = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), concedida -> {
                if (concedida) {
                    abrirCamera();
                } else {
                    mostrarErroGeral("Sem permissão de câmera. Libere nas configurações do app.");
                }
            });

    private final ActivityResultLauncher<android.net.Uri> tirarFoto = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), sucesso -> {
                if (sucesso && fotoEmCaptura != null) {
                    fotoPath = fotoEmCaptura;
                    mostrarFoto();
                }
                fotoEmCaptura = null;
            });

    public static Intent novo(Context contexto, String pontoId) {
        return new Intent(contexto, FormularioActivity.class).putExtra(EXTRA_PONTO_ID, pontoId);
    }

    public static Intent editar(Context contexto, RegistroCampo r) {
        return novo(contexto, r.getPontoId()).putExtra(EXTRA_UUID, r.getUuidLocal());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFormularioBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (!Repositorios.sessao().usuario().getPerfil().podeColetar()) {
            finish();
            return;
        }
        estado = savedInstanceState;
        pontoId = getIntent().getStringExtra(EXTRA_PONTO_ID);
        String uuid = getIntent().getStringExtra(EXTRA_UUID);
        gps = new LocationHelper(this);
        binding.botaoSalvar.setEnabled(false);
        binding.botaoSalvar.setOnClickListener(v -> salvar());

        Tarefas.executar(() -> {
            Dados d = new Dados();
            d.catalogo = Repositorios.catalogo().catalogo();
            d.definicoes = Repositorios.catalogo().formulario();
            if (uuid != null) {
                for (RegistroCampo r : Repositorios.catalogo().registros()) {
                    if (r.getUuidLocal().equals(uuid)) {
                        d.existente = r;
                    }
                }
                if (d.existente == null) {
                    throw new IOException("Registro não encontrado.");
                }
            }
            return d;
        }, new Callback<Dados>() {
            @Override
            public void onSucesso(Dados d) {
                montar(d);
            }

            @Override
            public void onErro(String mensagem) {
                mostrarErroGeral(mensagem);
            }
        });
    }

    private void montar(Dados d) {
        dados = d;
        PontoColeta ponto = d.catalogo.ponto(pontoId);
        titulo(ponto == null ? pontoId : "Coleta · " + ponto.getNome());
        for (CampoFormulario def : d.definicoes) {
            campos.add(criarCampo(def));
        }
        textoCoordenadas = new TextView(this);
        binding.containerCampos.addView(textoCoordenadas);
        botao("Capturar GPS atual", this::capturarGps);
        botao("Tirar foto georreferenciada", this::tirarFotoComPermissao);
        previa = new ImageView(this);
        previa.setAdjustViewBounds(true);
        binding.containerCampos.addView(previa);

        if (estado != null) {
            latitude = estado.getDouble("lat");
            longitude = estado.getDouble("lon");
            origemCoordenada = estado.getString("origem");
            fotoPath = estado.getString("foto");
            for (CampoView c : campos) {
                c.definir(estado.getString("campo_" + c.definicao.getId()));
            }
        } else if (d.existente != null) {
            latitude = d.existente.getLatitude();
            longitude = d.existente.getLongitude();
            origemCoordenada = d.existente.getCampos().get(ORIGEM);
            fotoPath = d.existente.getFotoPath();
            for (CampoView c : campos) {
                c.definir(d.existente.getCampos().get(c.definicao.getId()));
            }
        } else {
            for (CampoView c : campos) {
                if (c.definicao.getTipo() == CampoFormulario.Tipo.DATA) {
                    c.definir(new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
                }
            }
            capturarGps();
        }
        atualizarCoordenadas();
        mostrarFoto();
        binding.botaoSalvar.setEnabled(true);
    }

    private void titulo(String texto) {
        TextView t = new TextView(this);
        t.setText(texto);
        t.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge);
        binding.containerCampos.addView(t);
    }

    private void botao(String rotulo, Runnable acao) {
        Button b = new com.google.android.material.button.MaterialButton(this);
        b.setText(rotulo);
        b.setOnClickListener(v -> acao.run());
        binding.containerCampos.addView(b);
    }

    private CampoView criarCampo(CampoFormulario def) {
        LinearLayout container = binding.containerCampos;
        TextView rotulo = new TextView(this);
        rotulo.setText(def.isObrigatorio() ? def.getRotulo() + " *" : def.getRotulo());
        rotulo.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelLarge);
        container.addView(rotulo);

        EditText edit = null;
        Spinner spinner = null;
        if (def.getTipo() == CampoFormulario.Tipo.SELECAO) {
            spinner = new Spinner(this);
            List<String> opcoes = new ArrayList<>();
            opcoes.add("Selecione");
            opcoes.addAll(def.getOpcoes());
            spinner.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, opcoes));
            container.addView(spinner);
        } else {
            edit = new EditText(this);
            edit.setInputType(def.getTipo() == CampoFormulario.Tipo.NUMERO
                    ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                    | InputType.TYPE_NUMBER_FLAG_SIGNED
                    : InputType.TYPE_CLASS_TEXT);
            if (def.getTipo() == CampoFormulario.Tipo.DATA) {
                edit.setHint("AAAA-MM-DD");
            }
            container.addView(edit);
        }

        TextView erro = new TextView(this);
        erro.setTextColor(getColor(R.color.erro));
        erro.setVisibility(View.GONE);
        container.addView(erro);
        return new CampoView(def, edit, spinner, erro);
    }

    private void capturarGps() {
        if (!gps.temPermissaoLocalizacao()) {
            pedirGps.launch(LocationHelper.PERMISSOES_LOCALIZACAO);
        } else {
            lerGps();
        }
    }

    private void lerGps() {
        if (textoCoordenadas != null) {
            textoCoordenadas.setText("Buscando sinal de GPS…");
        }
        gps.capturarLocalizacaoAtual(new LocationHelper.Resposta() {
            @Override
            public void onCoordenada(double lat, double lon) {
                latitude = lat;
                longitude = lon;
                origemCoordenada = "gps";
                atualizarCoordenadas();
            }

            @Override
            public void onFalha(String motivo) {
                atualizarCoordenadas();
                mostrarErroGeral(motivo);
            }
        });
    }

    private void atualizarCoordenadas() {
        if (textoCoordenadas == null) {
            return;
        }
        textoCoordenadas.setText(origemCoordenada == null ? "Coordenadas ainda não capturadas"
                : String.format(Locale.US, "Coordenadas (%s): %.6f, %.6f",
                origemCoordenada, latitude, longitude));
    }

    private void tirarFotoComPermissao() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            abrirCamera();
        } else {
            pedirCamera.launch(Manifest.permission.CAMERA);
        }
    }

    private void abrirCamera() {
        try {
            File arquivo = CameraHelper.novoArquivo(this);
            fotoEmCaptura = arquivo.getAbsolutePath();
            tirarFoto.launch(CameraHelper.uri(this, arquivo));
        } catch (IOException | ActivityNotFoundException e) {
            mostrarErroGeral("Não foi possível abrir a câmera.");
        }
    }

    private void mostrarFoto() {
        if (previa != null && fotoPath != null) {
            previa.setImageBitmap(CameraHelper.miniatura(fotoPath, 1080));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle saida) {
        super.onSaveInstanceState(saida);
        saida.putDouble("lat", latitude);
        saida.putDouble("lon", longitude);
        saida.putString("origem", origemCoordenada);
        saida.putString("foto", fotoPath);
        saida.putString("foto_captura", fotoEmCaptura);
        for (CampoView c : campos) {
            saida.putString("campo_" + c.definicao.getId(), c.valor());
        }
        if (campos.isEmpty() && estado != null) {
            saida.putAll(estado);
        }
    }

    @Override
    protected void onRestoreInstanceState(Bundle salvo) {
        super.onRestoreInstanceState(salvo);
        fotoEmCaptura = salvo.getString("foto_captura");
    }

    private void salvar() {
        Map<String, String> valores = new HashMap<>();
        for (CampoView c : campos) {
            valores.put(c.definicao.getId(), c.valor());
        }
        Map<String, String> erros = ValidadorFormulario.validar(dados.definicoes, valores);
        for (CampoView c : campos) {
            c.mostrarErro(erros.get(c.definicao.getId()));
        }
        if (!erros.isEmpty()) {
            return;
        }
        PontoColeta ponto = dados.catalogo.ponto(pontoId);
        if (origemCoordenada == null && ponto != null) {
            new AlertDialog.Builder(this)
                    .setTitle("Sem GPS")
                    .setMessage("Salvar com as coordenadas cadastradas do ponto?")
                    .setPositiveButton("Usar do ponto", (d, i) -> {
                        latitude = ponto.getLatitude();
                        longitude = ponto.getLongitude();
                        origemCoordenada = "ponto";
                        atualizarCoordenadas();
                        gravar(valores);
                    })
                    .setNegativeButton("Voltar", null)
                    .show();
            return;
        }
        gravar(valores);
    }

    private void gravar(Map<String, String> valores) {
        binding.botaoSalvar.setEnabled(false);
        if (origemCoordenada != null) {
            valores.put(ORIGEM, origemCoordenada);
        }
        // Foto nova ainda é um arquivo local; um caminho do servidor já foi georreferenciado.
        if (fotoPath != null && new File(fotoPath).isAbsolute() && origemCoordenada != null) {
            try {
                CameraHelper.anexarMetadados(fotoPath, latitude, longitude);
            } catch (IOException e) {
                Toast.makeText(this, "A foto foi salva sem coordenadas no arquivo.",
                        Toast.LENGTH_LONG).show();
            }
        }

        Usuario u = Repositorios.sessao().usuario();
        RegistroCampo antigo = dados.existente;
        long agora = System.currentTimeMillis();
        RegistroCampo registro = new RegistroCampo(
                antigo == null ? UUID.randomUUID().toString() : antigo.getUuidLocal(),
                pontoId, valores, latitude, longitude, fotoPath,
                antigo == null ? agora : antigo.getCriadoEm());
        registro.setProjetoId(dados.catalogo.projetoDoPonto(pontoId));
        registro.setAutor(u.getId(), u.getLogin());
        if (antigo != null) {
            registro.setVersaoBase(antigo.getVersaoBase());
            registro.restaurar(RegistroCampo.Status.PENDENTE, agora, antigo.getSincronizadoEm());
        }

        Callback<RegistroCampo> fim = new Callback<RegistroCampo>() {
            @Override
            public void onSucesso(RegistroCampo salvo) {
                Toast.makeText(FormularioActivity.this, R.string.registro_salvo,
                        Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onErro(String mensagem) {
                binding.botaoSalvar.setEnabled(true);
                mostrarErroGeral(mensagem);
            }
        };
        if (antigo == null) {
            Repositorios.registros().salvar(registro, fim);
        } else {
            Repositorios.registros().atualizar(registro, fim);
        }
    }

    private void mostrarErroGeral(String mensagem) {
        binding.textoErro.setText(mensagem);
        binding.textoErro.setVisibility(View.VISIBLE);
        Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show();
    }
}
