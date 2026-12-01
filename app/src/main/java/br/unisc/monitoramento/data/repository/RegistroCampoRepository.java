package br.unisc.monitoramento.data.repository;

import java.util.List;

import br.unisc.monitoramento.data.Callback;
import br.unisc.monitoramento.data.model.RegistroCampo;

/** Registros de campo, guardados primeiro no aparelho. É a fachada que a UI usa. */
public interface RegistroCampoRepository {

    /** Inclui um registro novo; falha se o uuid já existir. */
    void salvar(RegistroCampo registro, Callback<RegistroCampo> callback);

    /** Substitui um registro existente, ou o inclui se veio do servidor. */
    void atualizar(RegistroCampo registro, Callback<RegistroCampo> callback);

    void listarTodos(Callback<List<RegistroCampo>> callback);

    void listarPorStatus(RegistroCampo.Status status, Callback<List<RegistroCampo>> callback);
}
