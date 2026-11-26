package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.dao.ClienteDao;
import br.com.gestaocomercial.dao.LancamentoDao;
import br.com.gestaocomercial.dao.MovimentacaoDao;
import br.com.gestaocomercial.dao.PedidoDao;
import br.com.gestaocomercial.dao.ProdutoDao;
import br.com.gestaocomercial.exception.RegistroNaoEncontradoException;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.ItemPedido;
import br.com.gestaocomercial.model.LancamentoFinanceiro;
import br.com.gestaocomercial.model.MovimentacaoEstoque;
import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.Relatorios.ResumoVendas;
import br.com.gestaocomercial.model.StatusPedido;
import br.com.gestaocomercial.model.TipoLancamento;
import br.com.gestaocomercial.model.TipoMovimentacao;
import br.com.gestaocomercial.util.Formatos;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Regras de negócio de pedidos, portadas do sistema original:
 * <ul>
 *   <li>criar pedido baixa o estoque de todos os itens, ou de nenhum (transação);</li>
 *   <li>o preço de cada item é o preço de venda atual do produto, lido do banco;</li>
 *   <li>mudanças de status seguem {@link StatusPedido#podeMudarPara};</li>
 *   <li>entregar gera a receita no financeiro; cancelar devolve o estoque.</li>
 * </ul>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class PedidoService extends ServicoBase {

    private final PedidoDao pedidoDao = new PedidoDao();
    private final ProdutoDao produtoDao = new ProdutoDao();
    private final ClienteDao clienteDao = new ClienteDao();
    private final MovimentacaoDao movimentacaoDao = new MovimentacaoDao();
    private final LancamentoDao lancamentoDao = new LancamentoDao();

    /**
     * Cria o serviço usando a fábrica de conexões informada.
     *
     * @param conexoes fábrica de conexões
     */
    public PedidoService(ConexaoFactory conexoes) {
        super(conexoes);
    }

    /**
     * Retorna pedidos encontrados.
     *
     * @param filtro filtros da listagem
     * @return pedidos encontrados
     */
    public List<Pedido> listar(PedidoDao.Filtro filtro) {
        return consultar(c -> pedidoDao.listar(c, filtro));
    }

    /**
     * Retorna pedido com itens.
     *
     * @param id pedido
     * @return pedido com itens
     */
    public Pedido buscar(long id) {
        return consultar(c -> pedidoDao.buscarPorId(c, id))
                .orElseThrow(() -> new RegistroNaoEncontradoException("Pedido", id));
    }

    /**
     * Cria o pedido em uma única transação: confere cliente e produtos, atualiza os preços,
     * baixa o estoque, grava pedido e itens, registra as movimentações e soma o contador do cliente.
     * Qualquer falha desfaz tudo.
     *
     * @param pedido pedido montado na tela (cliente, itens, desconto, taxa)
     * @return pedido gravado
     */
    public Pedido criar(Pedido pedido) {
        pedido.validarOuLancar();
        return emTransacao(c -> {
            if (pedido.getClienteId() != null) {
                Cliente cliente = clienteDao.buscarPorId(c, pedido.getClienteId()).filter(Cliente::isAtivo)
                        .orElseThrow(() -> new RegraNegocioException("O cliente selecionado não está mais ativo."));
                pedido.setClienteNome(cliente.getNome());
            }
            for (ItemPedido item : emOrdemDeProduto(pedido)) {
                Produto produto = produtoDao.buscarPorId(c, item.getProdutoId()).filter(Produto::isAtivo)
                        .orElseThrow(() -> new RegraNegocioException(
                                "O produto \"" + item.getProdutoNome() + "\" não está mais ativo."));
                item.setPrecoUnitario(produto.getPrecoVenda());
                if (!produtoDao.baixarEstoque(c, produto.getId(), item.getQuantidade())) {
                    throw new RegraNegocioException("Estoque insuficiente para \"" + produto.getNome()
                            + "\". Disponível: " + Formatos.quantidade(produto.getEstoqueAtual())
                            + ", pedido: " + Formatos.quantidade(item.getQuantidade()));
                }
            }
            pedido.validarOuLancar();
            pedido.setStatus(StatusPedido.ABERTO);
            pedidoDao.inserir(c, pedido);
            for (ItemPedido item : pedido.getItens()) {
                movimentacaoDao.inserir(c, new MovimentacaoEstoque(item.getProdutoId(), TipoMovimentacao.SAIDA,
                        item.getQuantidade(), "Venda Pedido #" + pedido.getId(), pedido.getId()));
            }
            if (pedido.getClienteId() != null) {
                clienteDao.ajustarTotalPedidos(c, pedido.getClienteId(), +1);
            }
            return pedidoDao.buscarPorId(c, pedido.getId()).orElseThrow();
        });
    }

    /**
     * Muda o status do pedido. A linha do pedido fica travada durante a transação,
     * então dois computadores não processam a mesma mudança em paralelo.
     *
     * @param id         pedido
     * @param novoStatus status desejado
     * @return pedido atualizado
     * @throws RegraNegocioException se a transição não for permitida
     */
    public Pedido mudarStatus(long id, StatusPedido novoStatus) {
        return emTransacao(c -> {
            Pedido pedido = pedidoDao.buscarParaAtualizar(c, id)
                    .orElseThrow(() -> new RegistroNaoEncontradoException("Pedido", id));
            if (!pedido.getStatus().podeMudarPara(novoStatus)) {
                throw new RegraNegocioException("Não é possível mudar o pedido #" + id + " de \""
                        + pedido.getStatus() + "\" para \"" + novoStatus + "\".");
            }
            pedido.setStatus(novoStatus);
            pedidoDao.atualizar(c, pedido);
            if (novoStatus == StatusPedido.ENTREGUE) {
                registrarReceita(c, pedido);
            } else if (novoStatus == StatusPedido.CANCELADO) {
                devolverEstoque(c, pedido);
            }
            return pedidoDao.buscarPorId(c, id).orElseThrow();
        });
    }

    private void registrarReceita(Connection c, Pedido pedido) throws SQLException {
        LancamentoFinanceiro receita = new LancamentoFinanceiro();
        receita.setTipo(TipoLancamento.RECEITA);
        receita.setCategoria("Vendas");
        receita.setDescricao("Pedido #" + pedido.getId());
        receita.setValor(pedido.getTotal());
        receita.setData(LocalDate.now());
        receita.setPedidoId(pedido.getId());
        if (receita.getValor().signum() > 0) {
            lancamentoDao.inserir(c, receita);
        }
    }

    /*
     * Itens em ordem crescente de produto. Toda transação que mexe no estoque trava as linhas de
     * produtos nessa mesma ordem; sem isso, dois computadores vendendo os mesmos produtos em ordem
     * diferente (A,B e B,A) se bloqueiam mutuamente e o MySQL aborta um deles (deadlock).
     * A ordem dos itens no pedido e no cupom não muda.
     */
    private static List<ItemPedido> emOrdemDeProduto(Pedido pedido) {
        return pedido.getItens().stream().sorted(Comparator.comparing(ItemPedido::getProdutoId)).toList();
    }

    private void devolverEstoque(Connection c, Pedido pedido) throws SQLException {
        for (ItemPedido item : emOrdemDeProduto(pedido)) {
            produtoDao.somarEstoque(c, item.getProdutoId(), item.getQuantidade());
            movimentacaoDao.inserir(c, new MovimentacaoEstoque(item.getProdutoId(), TipoMovimentacao.ENTRADA,
                    item.getQuantidade(), "Cancelamento Pedido #" + pedido.getId(), pedido.getId()));
        }
        if (pedido.getClienteId() != null) {
            clienteDao.ajustarTotalPedidos(c, pedido.getClienteId(), -1);
        }
    }

    /**
     * Retorna resumo de vendas do período.
     *
     * @param inicio data inicial
     * @param fim    data final
     * @return resumo de vendas do período
     */
    public ResumoVendas resumoVendas(LocalDate inicio, LocalDate fim) {
        FinanceiroService.validarPeriodo(inicio, fim);
        return consultar(c -> pedidoDao.resumoVendas(c, inicio, fim));
    }
}
