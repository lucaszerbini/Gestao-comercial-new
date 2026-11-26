package br.com.gestaocomercial.service;

import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.StatusPedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Acesso simultâneo, como dois computadores da rede fazendo a mesma operação ao mesmo tempo.
 * Cada thread usa a sua própria conexão, como cada PC usaria.
 */
class ConcorrenciaIT {

    private static final int RODADAS = 20;

    private Servicos s;

    @BeforeEach
    void preparar() {
        s = Servicos.criar(BancoDeTeste.conexoes());
        BancoDeTeste.limpar();
    }

    /** Resultado de cada thread: true = conseguiu; false = recusada por regra de negócio. */
    private List<Boolean> simultaneamente(Callable<?> a, Callable<?> b) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch largada = new CountDownLatch(1);
            List<Future<Boolean>> futuros = new ArrayList<>();
            for (Callable<?> tarefa : List.of(a, b)) {
                futuros.add(pool.submit(() -> {
                    largada.await();
                    try {
                        tarefa.call();
                        return true;
                    } catch (RegraNegocioException recusada) {
                        return false;
                    }
                }));
            }
            largada.countDown();
            List<Boolean> resultados = new ArrayList<>();
            for (Future<Boolean> f : futuros) {
                resultados.add(f.get(30, TimeUnit.SECONDS));
            }
            return resultados;
        } finally {
            pool.shutdownNow();
        }
    }

    private Pedido pedidoDe(Produto p) {
        Pedido pedido = new Pedido();
        pedido.adicionarItem(p, BigDecimal.ONE);
        return pedido;
    }

    @Test
    void duasVendasDaUltimaUnidadeSoUmaConsegue() throws Exception {
        for (int i = 0; i < RODADAS; i++) {
            Produto ultimo = s.produtos().salvar(Exemplos.produto("Último " + i, "78910000" + (10000 + i), "10.00", "1"));
            List<Boolean> r = simultaneamente(
                    () -> s.pedidos().criar(pedidoDe(ultimo)),
                    () -> s.pedidos().criar(pedidoDe(ultimo)));
            long sucessos = r.stream().filter(b -> b).count();
            assertEquals(1, sucessos, "rodada " + i + ": exatamente uma venda deve passar " + r);
            assertEquals(0, BigDecimal.ZERO.compareTo(s.produtos().buscar(ultimo.getId()).getEstoqueAtual()),
                    "rodada " + i + ": estoque não pode ficar negativo");
            assertEquals(1, BancoDeTeste.numero("SELECT COUNT(*) FROM itens_pedido WHERE produto_id=" + ultimo.getId()));
            assertEquals(1, BancoDeTeste.numero("SELECT COUNT(*) FROM movimentacoes_estoque "
                    + "WHERE tipo='saida' AND produto_id=" + ultimo.getId()));
        }
    }

    @Test
    void vendasComItensEmOrdemInversaNaoTravam() throws Exception {
        Produto a = s.produtos().salvar(Exemplos.produto("Produto A", "7891000000001", "10.00", "1000"));
        Produto b = s.produtos().salvar(Exemplos.produto("Produto B", "7891000000002", "10.00", "1000"));
        for (int i = 0; i < RODADAS; i++) {
            Pedido ab = new Pedido();
            ab.adicionarItem(a, BigDecimal.ONE);
            ab.adicionarItem(b, BigDecimal.ONE);
            Pedido ba = new Pedido();
            ba.adicionarItem(b, BigDecimal.ONE);
            ba.adicionarItem(a, BigDecimal.ONE);
            List<Boolean> r = simultaneamente(() -> s.pedidos().criar(ab), () -> s.pedidos().criar(ba));
            assertEquals(List.of(true, true), r, "rodada " + i + ": as duas vendas têm estoque e devem passar");
        }
        assertEquals(0, new BigDecimal(1000 - 2 * RODADAS).compareTo(s.produtos().buscar(a.getId()).getEstoqueAtual()));
    }

    @Test
    void duasEntregasDoMesmoPedidoGeramUmaReceita() throws Exception {
        Produto p = s.produtos().salvar(Exemplos.produto("Produto", "7891000000001", "10.00", "100"));
        for (int i = 0; i < RODADAS; i++) {
            Pedido pedido = s.pedidos().criar(pedidoDe(p));
            long id = pedido.getId();
            s.pedidos().mudarStatus(id, StatusPedido.CONFIRMADO);
            s.pedidos().mudarStatus(id, StatusPedido.EM_PREPARO);
            s.pedidos().mudarStatus(id, StatusPedido.PRONTO);
            List<Boolean> r = simultaneamente(
                    () -> s.pedidos().mudarStatus(id, StatusPedido.ENTREGUE),
                    () -> s.pedidos().mudarStatus(id, StatusPedido.ENTREGUE));
            assertEquals(1, r.stream().filter(b -> b).count(), "rodada " + i + " " + r);
            assertEquals(1, BancoDeTeste.numero("SELECT COUNT(*) FROM lancamentos_financeiros WHERE pedido_id=" + id));
        }
    }

    @Test
    void doisCancelamentosDoMesmoPedidoEstornamUmaVez() throws Exception {
        Produto p = s.produtos().salvar(Exemplos.produto("Produto", "7891000000001", "10.00", "5"));
        for (int i = 0; i < RODADAS; i++) {
            long id = s.pedidos().criar(pedidoDe(p)).getId();
            List<Boolean> r = simultaneamente(
                    () -> s.pedidos().mudarStatus(id, StatusPedido.CANCELADO),
                    () -> s.pedidos().mudarStatus(id, StatusPedido.CANCELADO));
            assertEquals(1, r.stream().filter(b -> b).count(), "rodada " + i + " " + r);
            BigDecimal estoque = s.produtos().buscar(p.getId()).getEstoqueAtual();
            if (estoque.compareTo(new BigDecimal("5")) != 0) {
                fail("rodada " + i + ": estoque deveria voltar a 5, ficou " + estoque);
            }
        }
        assertTrue(BancoDeTeste.numero("SELECT COUNT(*) FROM movimentacoes_estoque WHERE tipo='entrada'") == RODADAS + 1);
    }
}
