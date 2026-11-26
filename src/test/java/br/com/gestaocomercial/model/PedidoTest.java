package br.com.gestaocomercial.model;

import br.com.gestaocomercial.exception.ValidacaoException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PedidoTest {

    private static Produto produto(long id, String preco, UnidadeMedida unidade) {
        Produto p = new Produto();
        p.setId(id);
        p.setNome("Produto " + id);
        p.setPrecoVenda(new BigDecimal(preco));
        p.setUnidade(unidade);
        return p;
    }

    @Test
    void totalComDescontoETaxa() {
        Pedido p = new Pedido();
        p.adicionarItem(produto(1, "18.90", UnidadeMedida.UN), new BigDecimal("2"));
        p.adicionarItem(produto(3, "45.00", UnidadeMedida.UN), BigDecimal.ONE);
        p.setDesconto(new BigDecimal("5.00"));
        p.setTaxaEntrega(new BigDecimal("8.00"));
        assertEquals(new BigDecimal("82.80"), p.getSubtotal());
        assertEquals(new BigDecimal("85.80"), p.getTotal());
    }

    @Test
    void mesmoProdutoSomaNaMesmaLinha() {
        Pedido p = new Pedido();
        Produto arroz = produto(1, "10.00", UnidadeMedida.UN);
        p.adicionarItem(arroz, new BigDecimal("2"));
        p.adicionarItem(arroz, new BigDecimal("3"));
        assertEquals(1, p.getItens().size());
        assertEquals(new BigDecimal("5"), p.getItens().get(0).getQuantidade());
    }

    @Test
    void itensNaoPodemSerAlteradosDeFora() {
        Pedido p = new Pedido();
        assertThrows(UnsupportedOperationException.class, () -> p.getItens().add(new ItemPedido()));
    }

    @Test
    void descontoMaiorQueOPedidoEInvalido() {
        Pedido p = new Pedido();
        p.adicionarItem(produto(1, "10.00", UnidadeMedida.UN), BigDecimal.ONE);
        p.setDesconto(new BigDecimal("11.00"));
        assertThrows(ValidacaoException.class, p::validarOuLancar);
    }

    @Test
    void unidadeNaoFracionavelRejeitaDecimal() {
        Pedido p = new Pedido();
        p.adicionarItem(produto(1, "10.00", UnidadeMedida.UN), new BigDecimal("1.5"));
        assertFalse(p.validar().isEmpty());
        Pedido kg = new Pedido();
        kg.adicionarItem(produto(2, "39.90", UnidadeMedida.KG), new BigDecimal("1.5"));
        assertTrue(kg.validar().isEmpty());
    }

    @Test
    void pedidoVazioEInvalido() {
        assertThrows(ValidacaoException.class, new Pedido()::validarOuLancar);
    }
}
