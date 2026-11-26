package br.com.gestaocomercial.service;

import br.com.gestaocomercial.dao.LancamentoDao;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.LancamentoFinanceiro;
import br.com.gestaocomercial.model.MovimentacaoEstoque;
import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.StatusPedido;
import br.com.gestaocomercial.model.TipoLancamento;
import br.com.gestaocomercial.model.TipoMovimentacao;
import br.com.gestaocomercial.dao.PedidoDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pedidos contra o MySQL real: estoque, movimentações, financeiro e contador do cliente. */
class PedidoServiceIT {

    private Servicos s;
    private Cliente cliente;
    private Produto arroz;
    private Produto feijao;

    @BeforeEach
    void preparar() {
        s = Servicos.criar(BancoDeTeste.conexoes());
        BancoDeTeste.limpar();
        cliente = s.clientes().salvar(Exemplos.cliente("Maria Oliveira", "52998224725"));
        arroz = s.produtos().salvar(Exemplos.produto("Arroz 5 kg", "7891000000001", "27.90", "10"));
        feijao = s.produtos().salvar(Exemplos.produto("Feijão 1 kg", "7891000000002", "8.99", "3"));
    }

    private Pedido novoPedido(Long clienteId, Object... produtoEQuantidade) {
        Pedido p = new Pedido();
        p.setClienteId(clienteId);
        for (int i = 0; i < produtoEQuantidade.length; i += 2) {
            p.adicionarItem((Produto) produtoEQuantidade[i], new BigDecimal(produtoEQuantidade[i + 1].toString()));
        }
        return p;
    }

    private BigDecimal estoque(Produto p) {
        return s.produtos().buscar(p.getId()).getEstoqueAtual();
    }

    private Pedido avancarAte(long id, StatusPedido alvo) {
        Pedido p = s.pedidos().buscar(id);
        StatusPedido[] caminho = {StatusPedido.CONFIRMADO, StatusPedido.EM_PREPARO, StatusPedido.PRONTO, StatusPedido.ENTREGUE};
        for (StatusPedido st : caminho) {
            if (p.getStatus() == alvo) {
                break;
            }
            p = s.pedidos().mudarStatus(id, st);
        }
        return p;
    }

    @Test
    void criarPedidoBaixaEstoqueGravaMovimentacoesEContaCliente() {
        Pedido p = novoPedido(cliente.getId(), arroz, 2, feijao, 3);
        p.setDesconto(new BigDecimal("5.00"));
        p.setTaxaEntrega(new BigDecimal("8.00"));
        p.setObservacoes("Entregar à tarde");
        Pedido gravado = s.pedidos().criar(p);

        assertNotNull(gravado.getId());
        assertEquals(StatusPedido.ABERTO, gravado.getStatus());
        assertEquals("Maria Oliveira", gravado.getClienteNome());
        assertEquals(2, gravado.getItens().size());
        // 2 × 27,90 + 3 × 8,99 = 82,77; − 5 + 8 = 85,77
        assertEquals(new BigDecimal("85.77"), gravado.getTotal());
        assertEquals(0, new BigDecimal("85.77").compareTo(
                BigDecimal.valueOf(BancoDeTeste.numero("SELECT total*100 FROM pedidos WHERE id=" + gravado.getId()), 2)));
        assertEquals("Entregar à tarde", gravado.getObservacoes());

        assertEquals(0, new BigDecimal("8").compareTo(estoque(arroz)));
        assertEquals(0, BigDecimal.ZERO.compareTo(estoque(feijao)));

        List<MovimentacaoEstoque> movs = s.produtos().historico(arroz.getId());
        assertEquals(TipoMovimentacao.SAIDA, movs.get(0).getTipo());
        assertEquals(gravado.getId(), movs.get(0).getPedidoId());
        assertEquals("Venda Pedido #" + gravado.getId(), movs.get(0).getMotivo());
        assertEquals(2, BancoDeTeste.numero("SELECT COUNT(*) FROM movimentacoes_estoque WHERE pedido_id=" + gravado.getId()));

        assertEquals(1, s.clientes().buscar(cliente.getId()).getTotalPedidos());
        assertEquals(1, s.pedidos().listar(new PedidoDao.Filtro(StatusPedido.ABERTO, cliente.getId(),
                LocalDate.now(), LocalDate.now(), 10)).size());
        assertEquals(0, s.pedidos().listar(new PedidoDao.Filtro(StatusPedido.ENTREGUE, null, null, null, 10)).size());
    }

    @Test
    void precoGravadoEhODoBancoNaoODaTela() {
        Produto desatualizado = s.produtos().buscar(arroz.getId());
        desatualizado.setPrecoVenda(new BigDecimal("1.00")); // preço velho na memória da tela
        Pedido gravado = s.pedidos().criar(novoPedido(null, desatualizado, 1));
        assertEquals(new BigDecimal("27.90"), gravado.getTotal());
        assertEquals(null, gravado.getClienteId(), "venda de balcão");
    }

    @Test
    void estoqueInsuficienteDesfazATransacaoInteira() {
        // arroz (1º item) teria estoque; feijão (2º item) não tem 4 unidades
        Pedido p = novoPedido(cliente.getId(), arroz, 2, feijao, 4);
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> s.pedidos().criar(p));
        assertTrue(e.getMessage().contains("Estoque insuficiente"), e.getMessage());
        assertTrue(e.getMessage().contains("Feijão"), e.getMessage());

        assertEquals(0, BigDecimal.TEN.compareTo(estoque(arroz)), "baixa do 1º item foi desfeita");
        assertEquals(0, new BigDecimal("3").compareTo(estoque(feijao)));
        assertEquals(0, BancoDeTeste.numero("SELECT COUNT(*) FROM pedidos"));
        assertEquals(0, BancoDeTeste.numero("SELECT COUNT(*) FROM itens_pedido"));
        assertEquals(0, BancoDeTeste.numero("SELECT COUNT(*) FROM movimentacoes_estoque WHERE tipo='saida'"));
        assertEquals(0, s.clientes().buscar(cliente.getId()).getTotalPedidos());
    }

    @Test
    void produtoOuClienteInativoNaoVende() {
        s.produtos().inativar(feijao.getId());
        assertThrows(RegraNegocioException.class, () -> s.pedidos().criar(novoPedido(null, arroz, 1, feijao, 1)));
        assertEquals(0, BigDecimal.TEN.compareTo(estoque(arroz)));

        s.clientes().inativar(cliente.getId());
        assertThrows(RegraNegocioException.class, () -> s.pedidos().criar(novoPedido(cliente.getId(), arroz, 1)));
        assertEquals(0, BancoDeTeste.numero("SELECT COUNT(*) FROM pedidos"));
    }

    @Test
    void entregarGeraReceitaUmaUnicaVez() {
        Pedido p = s.pedidos().criar(novoPedido(cliente.getId(), arroz, 2));
        Pedido entregue = avancarAte(p.getId(), StatusPedido.ENTREGUE);
        assertEquals(StatusPedido.ENTREGUE, entregue.getStatus());

        assertEquals(1, BancoDeTeste.numero("SELECT COUNT(*) FROM lancamentos_financeiros WHERE pedido_id=" + p.getId()));
        LancamentoFinanceiro receita = s.financeiro().listar(LocalDate.now(), LocalDate.now(), TipoLancamento.RECEITA, null).get(0);
        assertEquals(0, new BigDecimal("55.80").compareTo(receita.getValor()));
        assertEquals("Vendas", receita.getCategoria());
        assertEquals(LocalDate.now(), receita.getData());
        assertTrue(receita.isGeradoPorVenda());

        // Entregar de novo e cancelar um pedido entregue são recusados
        assertThrows(RegraNegocioException.class, () -> s.pedidos().mudarStatus(p.getId(), StatusPedido.ENTREGUE));
        assertThrows(RegraNegocioException.class, () -> s.pedidos().mudarStatus(p.getId(), StatusPedido.CANCELADO));
        assertEquals(1, BancoDeTeste.numero("SELECT COUNT(*) FROM lancamentos_financeiros"));

        // Mesmo que alguém tente gravar uma segunda receita direto, a UNIQUE do banco impede
        LancamentoFinanceiro dup = new LancamentoFinanceiro();
        dup.setTipo(TipoLancamento.RECEITA);
        dup.setCategoria("Vendas");
        dup.setDescricao("Duplicada");
        dup.setValor(BigDecimal.TEN);
        dup.setData(LocalDate.now());
        dup.setPedidoId(p.getId());
        RegraNegocioException e = assertThrows(RegraNegocioException.class,
                () -> s.financeiro().emTransacao(c -> new LancamentoDao().inserir(c, dup)));
        assertEquals("A receita deste pedido já foi registrada.", e.getMessage());

        var vendas = s.pedidos().resumoVendas(LocalDate.now(), LocalDate.now());
        assertEquals(1, vendas.totalPedidos());
        assertEquals(1, vendas.entregues());
        assertEquals(0, new BigDecimal("55.80").compareTo(vendas.receita()));

        var hist = s.clientes().historico(cliente.getId());
        assertEquals(1, hist.pedidos().size());
        assertEquals(0, new BigDecimal("55.80").compareTo(hist.totalGasto()));
    }

    @Test
    void transicaoInvalidaERecusada() {
        Pedido p = s.pedidos().criar(novoPedido(null, arroz, 1));
        assertThrows(RegraNegocioException.class, () -> s.pedidos().mudarStatus(p.getId(), StatusPedido.ENTREGUE));
        assertEquals(StatusPedido.ABERTO, s.pedidos().buscar(p.getId()).getStatus());
        assertEquals(0, BancoDeTeste.numero("SELECT COUNT(*) FROM lancamentos_financeiros"));
    }

    @Test
    void cancelarEstornaEstoqueEContador() {
        Pedido p = s.pedidos().criar(novoPedido(cliente.getId(), arroz, 4, feijao, 1));
        avancarAte(p.getId(), StatusPedido.PRONTO);
        Pedido cancelado = s.pedidos().mudarStatus(p.getId(), StatusPedido.CANCELADO);

        assertEquals(StatusPedido.CANCELADO, cancelado.getStatus());
        assertEquals(0, BigDecimal.TEN.compareTo(estoque(arroz)));
        assertEquals(0, new BigDecimal("3").compareTo(estoque(feijao)));
        assertEquals(2, BancoDeTeste.numero("SELECT COUNT(*) FROM movimentacoes_estoque "
                + "WHERE tipo='entrada' AND pedido_id=" + p.getId()));
        MovimentacaoEstoque estorno = s.produtos().historico(arroz.getId()).get(0);
        assertEquals(TipoMovimentacao.ENTRADA, estorno.getTipo());
        assertEquals("Cancelamento Pedido #" + p.getId(), estorno.getMotivo());
        assertEquals(0, s.clientes().buscar(cliente.getId()).getTotalPedidos());
        assertEquals(0, BancoDeTeste.numero("SELECT COUNT(*) FROM lancamentos_financeiros"));

        // Cancelar de novo não devolve o estoque duas vezes
        assertThrows(RegraNegocioException.class, () -> s.pedidos().mudarStatus(p.getId(), StatusPedido.CANCELADO));
        assertEquals(0, BigDecimal.TEN.compareTo(estoque(arroz)));

        assertEquals(1, s.pedidos().resumoVendas(LocalDate.now(), LocalDate.now()).cancelados());
    }

    @Test
    void lancamentoDeVendaEhProtegido() {
        Pedido p = s.pedidos().criar(novoPedido(null, arroz, 1));
        avancarAte(p.getId(), StatusPedido.ENTREGUE);
        LancamentoFinanceiro receita = s.financeiro().listar(LocalDate.now(), LocalDate.now(), null, null).get(0);

        RegraNegocioException excluir = assertThrows(RegraNegocioException.class,
                () -> s.financeiro().excluir(receita.getId()));
        assertTrue(excluir.getMessage().contains("não pode ser removido"));

        receita.setValor(new BigDecimal("1.00"));
        assertThrows(RegraNegocioException.class, () -> s.financeiro().salvar(receita));

        // Os DAOs também protegem (WHERE pedido_id IS NULL), caso algum código futuro pule o serviço
        Boolean excluiu = s.financeiro().emTransacao(c -> new LancamentoDao().excluir(c, receita.getId()));
        Boolean alterou = s.financeiro().emTransacao(c -> new LancamentoDao().atualizar(c, receita));
        assertFalse(excluiu);
        assertFalse(alterou);

        LancamentoFinanceiro intacta = s.financeiro().listar(LocalDate.now(), LocalDate.now(), null, null).get(0);
        assertEquals(0, new BigDecimal("27.90").compareTo(intacta.getValor()));
    }

    @Test
    void painelCarregaComDadosReais() {
        Pedido p = s.pedidos().criar(novoPedido(cliente.getId(), feijao, 3));
        avancarAte(p.getId(), StatusPedido.ENTREGUE);
        s.pedidos().criar(novoPedido(null, arroz, 1));

        var painel = s.painel().carregar();
        assertEquals(0, new BigDecimal("26.97").compareTo(painel.mes().totalReceitas()));
        assertEquals(1, painel.produtosEstoqueBaixo(), "feijão zerado");
        assertEquals(1, painel.fluxoDiario().size());
        assertEquals(2, painel.ultimosPedidos().size());
        assertEquals(StatusPedido.values().length, painel.porStatus().size());
    }
}
