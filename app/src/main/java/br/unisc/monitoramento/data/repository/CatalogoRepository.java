package br.unisc.monitoramento.data.repository;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.FonteDados;
import br.unisc.monitoramento.data.Sessao;
import br.unisc.monitoramento.data.Tarefas;
import br.unisc.monitoramento.data.model.Alteracao;
import br.unisc.monitoramento.data.model.AnaliseAgua;
import br.unisc.monitoramento.data.model.Area;
import br.unisc.monitoramento.data.model.CampoFormulario;
import br.unisc.monitoramento.data.model.Documento;
import br.unisc.monitoramento.data.model.Etapa;
import br.unisc.monitoramento.data.model.LimiteConama;
import br.unisc.monitoramento.data.model.PontoColeta;
import br.unisc.monitoramento.data.model.Projeto;
import br.unisc.monitoramento.data.model.Propriedade;
import br.unisc.monitoramento.data.model.RegistroCampo;
import br.unisc.monitoramento.data.model.Relatorio;
import br.unisc.monitoramento.data.model.Usuario;
import br.unisc.monitoramento.sync.RegistroRemoto;
import br.unisc.monitoramento.util.Permissoes;

/**
 * Consulta dos dados da plataforma, já limitados ao que o usuário pode ver.
 * No Supabase quem limita é o servidor (RLS); no modo demonstração, este repositório.
 */
public class CatalogoRepository implements ProjetoRepository, PontoColetaRepository {

    public static final Gson GSON = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();

    /** Fotografia de tudo que o usuário pode ver. Use apenas fora da thread principal. */
    public static class Catalogo {
        public List<Projeto> projetos;
        public List<Propriedade> propriedades;
        public List<Area> areas;
        public List<PontoColeta> pontos;

        public String projetoDoPonto(String pontoId) {
            for (PontoColeta p : pontos) {
                if (!p.getId().equals(pontoId)) {
                    continue;
                }
                for (Area a : areas) {
                    if (!a.getId().equals(p.getAreaId())) {
                        continue;
                    }
                    for (Propriedade pr : propriedades) {
                        if (pr.getId().equals(a.getPropriedadeId())) {
                            return pr.getProjetoId();
                        }
                    }
                }
            }
            return null;
        }

        public PontoColeta ponto(String id) {
            for (PontoColeta p : pontos) {
                if (p.getId().equals(id)) {
                    return p;
                }
            }
            return null;
        }

        public List<PontoColeta> pontosDoProjeto(String projetoId) {
            List<PontoColeta> saida = new ArrayList<>();
            for (PontoColeta p : pontos) {
                if (projetoId.equals(projetoDoPonto(p.getId()))) {
                    saida.add(p);
                }
            }
            return saida;
        }
    }

    /** Formulário configurado pela plataforma. */
    private static class Formulario {
        String id;
        List<CampoFormulario> campos;
    }

    private final FonteDados fonte;
    private final Sessao sessao;
    private final boolean demo;

    public CatalogoRepository(FonteDados fonte, Sessao sessao, boolean demo) {
        this.fonte = fonte;
        this.sessao = sessao;
        this.demo = demo;
    }

    public boolean usandoCache() {
        return fonte.usandoCache();
    }

    private <T> List<T> tabela(String nome, TypeToken<List<T>> tipo) throws IOException {
        List<T> lista = GSON.fromJson(fonte.ler(nome), tipo.getType());
        return lista == null ? new ArrayList<>() : lista;
    }

    public Catalogo catalogo() throws IOException {
        Catalogo c = new Catalogo();
        c.projetos = tabela("projetos", new TypeToken<List<Projeto>>() { });
        c.propriedades = tabela("propriedades", new TypeToken<List<Propriedade>>() { });
        c.areas = tabela("areas", new TypeToken<List<Area>>() { });
        c.pontos = tabela("pontos_coleta", new TypeToken<List<PontoColeta>>() { });
        if (demo) {
            Usuario u = sessao.usuario();
            c.projetos.removeIf(p -> !Permissoes.veProjeto(u, p.getEmpresaId()));
            c.propriedades.removeIf(p -> !Permissoes.veItem(u, p.isSigiloso())
                    || c.projetos.stream().noneMatch(x -> x.getId().equals(p.getProjetoId())));
            c.areas.removeIf(a -> c.propriedades.stream()
                    .noneMatch(x -> x.getId().equals(a.getPropriedadeId())));
            c.pontos.removeIf(p -> c.areas.stream().noneMatch(x -> x.getId().equals(p.getAreaId())));
        }
        return c;
    }

    private boolean visivel(Catalogo c, String projetoId, boolean sigiloso) {
        return !demo || (Permissoes.veItem(sessao.usuario(), sigiloso)
                && c.projetos.stream().anyMatch(p -> p.getId().equals(projetoId)));
    }

    public List<Etapa> etapas(String projetoId) throws IOException {
        List<Etapa> lista = tabela("etapas", new TypeToken<List<Etapa>>() { });
        lista.removeIf(e -> !e.getProjetoId().equals(projetoId));
        return lista;
    }

    public List<Documento> documentos(String projetoId) throws IOException {
        Catalogo c = catalogo();
        List<Documento> lista = tabela("documentos", new TypeToken<List<Documento>>() { });
        lista.removeIf(d -> !d.projetoId.equals(projetoId) || !visivel(c, d.projetoId, d.sigiloso));
        return lista;
    }

    public List<Relatorio> relatorios() throws IOException {
        Catalogo c = catalogo();
        List<Relatorio> lista = tabela("relatorios", new TypeToken<List<Relatorio>>() { });
        lista.removeIf(r -> !visivel(c, r.projetoId, r.sigiloso));
        return lista;
    }

    public List<AnaliseAgua> analises() throws IOException {
        Catalogo c = catalogo();
        List<AnaliseAgua> lista = tabela("analises_agua", new TypeToken<List<AnaliseAgua>>() { });
        lista.removeIf(a -> c.ponto(a.pontoId) == null
                || (demo && !Permissoes.veItem(sessao.usuario(), a.sigiloso)));
        return lista;
    }

    public List<LimiteConama> limites() throws IOException {
        return tabela("limites_conama", new TypeToken<List<LimiteConama>>() { });
    }

    /** Histórico gravado pelo servidor; vazio no modo demonstração. */
    public List<Alteracao> historico(String uuidLocal) throws IOException {
        if (demo) {
            return new ArrayList<>();
        }
        List<Alteracao> lista = tabela("historico", new TypeToken<List<Alteracao>>() { });
        lista.removeIf(h -> !h.uuidLocal.equals(uuidLocal));
        return lista;
    }

    /** Registros já aceitos pelo servidor; vazio no modo demonstração. */
    public List<RegistroCampo> registrosDoServidor() throws IOException {
        List<RegistroCampo> saida = new ArrayList<>();
        if (!demo) {
            List<RegistroRemoto> linhas =
                    tabela("registros_campo", new TypeToken<List<RegistroRemoto>>() { });
            for (RegistroRemoto r : linhas) {
                saida.add(r.paraModelo());
            }
        }
        return saida;
    }

    /** Registros visíveis ao usuário: servidor mais fila local. */
    public List<RegistroCampo> registros() {
        List<RegistroCampo> servidor = new ArrayList<>();
        try {
            servidor = registrosDoServidor();
        } catch (IOException indisponivel) {
            // A fila local continua visível mesmo sem a cópia do servidor.
        }
        return Consolidado.unir(servidor, Repositorios.registros().locais());
    }

    /** Guarda no aparelho o que as outras telas vão precisar sem internet. */
    public void preCarregar() {
        for (String tabela : new String[]{"formularios", "etapas", "documentos", "limites_conama",
                "relatorios", "analises_agua", "registros_campo", "historico"}) {
            try {
                fonte.ler(tabela);
            } catch (IOException indisponivel) {
                // Fica a cópia anterior; a tela que precisar mostra o erro.
            }
        }
    }

    public List<CampoFormulario> formulario() throws IOException {
        List<Formulario> lista = tabela("formularios", new TypeToken<List<Formulario>>() { });
        if (lista.isEmpty()) {
            throw new IOException("Nenhum formulário configurado na plataforma.");
        }
        return lista.get(0).campos;
    }

    @Override
    public void listarProjetos(Callback<List<Projeto>> callback) {
        Tarefas.executar(() -> catalogo().projetos, callback);
    }

    @Override
    public void listarPropriedades(String projetoId, Callback<List<Propriedade>> callback) {
        Tarefas.executar(() -> {
            List<Propriedade> lista = catalogo().propriedades;
            lista.removeIf(p -> !p.getProjetoId().equals(projetoId));
            return lista;
        }, callback);
    }

    @Override
    public void listarAreas(String propriedadeId, Callback<List<Area>> callback) {
        Tarefas.executar(() -> {
            List<Area> lista = catalogo().areas;
            lista.removeIf(a -> !a.getPropriedadeId().equals(propriedadeId));
            return lista;
        }, callback);
    }

    @Override
    public void listarEtapas(String projetoId, Callback<List<Etapa>> callback) {
        Tarefas.executar(() -> etapas(projetoId), callback);
    }

    @Override
    public void listarPontos(String areaId, Callback<List<PontoColeta>> callback) {
        Tarefas.executar(() -> {
            List<PontoColeta> lista = catalogo().pontos;
            lista.removeIf(p -> !p.getAreaId().equals(areaId));
            return lista;
        }, callback);
    }
}
