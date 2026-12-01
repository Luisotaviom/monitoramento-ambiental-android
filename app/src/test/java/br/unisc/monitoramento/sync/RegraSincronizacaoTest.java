package br.unisc.monitoramento.sync;

import static br.unisc.monitoramento.sync.RegraSincronizacao.Acao.ATUALIZAR;
import static br.unisc.monitoramento.sync.RegraSincronizacao.Acao.CONFLITO;
import static br.unisc.monitoramento.sync.RegraSincronizacao.Acao.INSERIR;
import static br.unisc.monitoramento.sync.RegraSincronizacao.Acao.JA_ENVIADO;
import static br.unisc.monitoramento.sync.RegraSincronizacao.decidir;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RegraSincronizacaoTest {

    @Test
    public void registroNovoEInserido() {
        assertEquals(INSERIR, decidir(null, 0, 0, 100));
    }

    @Test
    public void reenvioDaMesmaEdicaoNaoDuplica() {
        assertEquals(JA_ENVIADO, decidir(1, 100, 0, 100));
    }

    @Test
    public void edicaoSobreAVersaoAtualAtualiza() {
        assertEquals(ATUALIZAR, decidir(2, 100, 2, 200));
    }

    @Test
    public void servidorMaisNovoGeraConflito() {
        assertEquals(CONFLITO, decidir(3, 150, 2, 200));
    }

    @Test
    public void dataIsoEmUtc() {
        assertEquals(1000L, Datas.deIso("1970-01-01T00:00:01.5+00:00", 0));
        assertEquals(7L, Datas.deIso(null, 7));
    }
}
