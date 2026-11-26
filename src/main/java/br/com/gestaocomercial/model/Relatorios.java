package br.com.gestaocomercial.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Estruturas de dados somente leitura usadas em relatórios e no painel.
 * São {@code record}s: imutáveis, sem regra de negócio, apenas transportam resultados de consultas.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class Relatorios {

    private Relatorios() {
    }

    /**
     * Totais do fluxo de caixa em um período.
     *
     * @param inicio        início do período
     * @param fim           fim do período
     * @param totalReceitas soma das receitas
     * @param totalDespesas soma das despesas
     */
    public record ResumoFinanceiro(LocalDate inicio, LocalDate fim, BigDecimal totalReceitas, BigDecimal totalDespesas) {
        /**
         * Retorna receitas − despesas.
         *
         * @return receitas − despesas
         */
        public BigDecimal saldo() {
            return totalReceitas.subtract(totalDespesas);
        }
    }

    /**
     * Receitas e despesas de um dia.
     *
     * @param data     dia
     * @param receitas total de receitas no dia
     * @param despesas total de despesas no dia
     */
    public record TotalDiario(LocalDate data, BigDecimal receitas, BigDecimal despesas) {
    }

    /**
     * Total por categoria em um período.
     *
     * @param tipo       receita ou despesa
     * @param categoria  categoria
     * @param total      soma dos valores
     * @param quantidade número de lançamentos
     */
    public record TotalCategoria(TipoLancamento tipo, String categoria, BigDecimal total, int quantidade) {
    }

    /**
     * Resumo de vendas em um período.
     *
     * @param totalPedidos pedidos criados no período
     * @param entregues    pedidos entregues
     * @param cancelados   pedidos cancelados
     * @param receita      soma dos pedidos entregues
     */
    public record ResumoVendas(int totalPedidos, int entregues, int cancelados, BigDecimal receita) {
    }

    /**
     * Quantidade de pedidos em um status.
     *
     * @param status     status
     * @param quantidade número de pedidos
     */
    public record PedidosPorStatus(StatusPedido status, int quantidade) {
    }

    /**
     * Histórico de compras de um cliente.
     *
     * @param cliente    cliente
     * @param pedidos    pedidos do cliente (sem itens), do mais recente ao mais antigo
     * @param totalGasto soma dos pedidos entregues
     */
    public record HistoricoCliente(Cliente cliente, List<Pedido> pedidos, BigDecimal totalGasto) {
    }

    /**
     * Dados do painel inicial.
     *
     * @param mes                resumo financeiro do mês atual
     * @param produtosEstoqueBaixo quantidade de produtos no limite de estoque
     * @param fluxoDiario        receitas e despesas por dia do mês
     * @param porStatus          pedidos por status (todos os pedidos)
     * @param ultimosPedidos     pedidos mais recentes
     */
    public record Painel(ResumoFinanceiro mes, int produtosEstoqueBaixo, List<TotalDiario> fluxoDiario,
                         List<PedidosPorStatus> porStatus, List<Pedido> ultimosPedidos) {
    }
}
