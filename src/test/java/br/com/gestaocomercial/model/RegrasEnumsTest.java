package br.com.gestaocomercial.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegrasEnumsTest {

    @Test
    void fluxoNormalDoPedido() {
        assertTrue(StatusPedido.ABERTO.podeMudarPara(StatusPedido.CONFIRMADO));
        assertTrue(StatusPedido.CONFIRMADO.podeMudarPara(StatusPedido.EM_PREPARO));
        assertTrue(StatusPedido.EM_PREPARO.podeMudarPara(StatusPedido.PRONTO));
        assertTrue(StatusPedido.PRONTO.podeMudarPara(StatusPedido.ENTREGUE));
    }

    @Test
    void naoPulaEtapasNemVolta() {
        assertFalse(StatusPedido.ABERTO.podeMudarPara(StatusPedido.ENTREGUE));
        assertFalse(StatusPedido.PRONTO.podeMudarPara(StatusPedido.ABERTO));
    }

    @Test
    void cancelamentoAteProntoEFinais() {
        for (StatusPedido s : new StatusPedido[]{StatusPedido.ABERTO, StatusPedido.CONFIRMADO,
                StatusPedido.EM_PREPARO, StatusPedido.PRONTO}) {
            assertTrue(s.podeMudarPara(StatusPedido.CANCELADO));
        }
        assertTrue(StatusPedido.ENTREGUE.isFinal());
        assertTrue(StatusPedido.CANCELADO.isFinal());
        assertFalse(StatusPedido.ENTREGUE.podeMudarPara(StatusPedido.CANCELADO));
    }

    @Test
    void codigosDoBanco() {
        assertEquals(StatusPedido.EM_PREPARO, StatusPedido.deCodigo("em_preparo"));
        assertEquals(UnidadeMedida.KG, UnidadeMedida.deCodigo("kg"));
    }

    @Test
    void movimentacaoPolimorfica() {
        BigDecimal dez = BigDecimal.TEN;
        BigDecimal tres = new BigDecimal("3");
        assertEquals(new BigDecimal("13"), TipoMovimentacao.ENTRADA.aplicar(dez, tres));
        assertEquals(new BigDecimal("7"), TipoMovimentacao.SAIDA.aplicar(dez, tres));
        assertEquals(tres, TipoMovimentacao.AJUSTE.aplicar(dez, tres));
    }

    @Test
    void estoqueBaixoQuandoIgualOuMenorQueMinimo() {
        Produto p = new Produto();
        p.setEstoqueMinimo(new BigDecimal("10"));
        p.setEstoqueAtual(new BigDecimal("10"));
        assertTrue(p.isEstoqueBaixo());
        p.setEstoqueAtual(new BigDecimal("11"));
        assertFalse(p.isEstoqueBaixo());
    }
}
