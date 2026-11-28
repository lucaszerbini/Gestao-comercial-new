package br.com.gestaocomercial.model;

import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Registro de uma alteração no estoque de um produto (rastreabilidade).
 * Quando a movimentação foi causada por um pedido, guarda o número dele.
 */
public class MovimentacaoEstoque extends EntidadeBase implements Validavel {

    private Long produtoId;
    private String produtoNome;
    private TipoMovimentacao tipo;
    private BigDecimal quantidade;
    private String motivo;
    private Long pedidoId;

    /** Construtor vazio, usado pelo DAO. */
    public MovimentacaoEstoque() {
    }

    /**
     * Cria uma nova instância.
     *
     * @param produtoId  produto movimentado
     * @param tipo       tipo da movimentação
     * @param quantidade quantidade (no ajuste, é o novo estoque)
     * @param motivo     justificativa
     * @param pedidoId   pedido que originou a movimentação, ou {@code null}
     */
    public MovimentacaoEstoque(Long produtoId, TipoMovimentacao tipo, BigDecimal quantidade, String motivo, Long pedidoId) {
        this.produtoId = produtoId;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.motivo = Formatos.limpar(motivo);
        this.pedidoId = pedidoId;
    }

    @Override
    public List<String> validar() {
        List<String> erros = new ArrayList<>();
        if (produtoId == null) {
            erros.add("Produto: obrigatório.");
        }
        if (tipo == null) {
            erros.add("Tipo: obrigatório.");
        }
        if (quantidade == null || quantidade.signum() < 0
                || (tipo != TipoMovimentacao.AJUSTE && quantidade.signum() == 0)) {
            erros.add("Quantidade: deve ser maior que zero (no ajuste, zero ou mais).");
        }
        if (Formatos.vazio(motivo) || motivo.length() < 3) {
            erros.add("Motivo: informe ao menos 3 caracteres.");
        }
        return erros;
    }

    /**
     * Retorna id do produto.
     *
     * @return id do produto
     */
    public Long getProdutoId() { return produtoId; }
    /**
     * Define id do produto.
     *
     * @param produtoId id do produto
     */
    public void setProdutoId(Long produtoId) { this.produtoId = produtoId; }
    /**
     * Retorna nome do produto (preenchido em consultas).
     *
     * @return nome do produto (preenchido em consultas)
     */
    public String getProdutoNome() { return produtoNome; }
    /**
     * Define nome do produto.
     *
     * @param produtoNome nome do produto
     */
    public void setProdutoNome(String produtoNome) { this.produtoNome = produtoNome; }
    /**
     * Retorna tipo da movimentação.
     *
     * @return tipo da movimentação
     */
    public TipoMovimentacao getTipo() { return tipo; }
    /**
     * Define tipo da movimentação.
     *
     * @param tipo tipo da movimentação
     */
    public void setTipo(TipoMovimentacao tipo) { this.tipo = tipo; }
    /**
     * Retorna quantidade movimentada.
     *
     * @return quantidade movimentada
     */
    public BigDecimal getQuantidade() { return quantidade; }
    /**
     * Define quantidade movimentada.
     *
     * @param quantidade quantidade movimentada
     */
    public void setQuantidade(BigDecimal quantidade) { this.quantidade = quantidade; }
    /**
     * Retorna justificativa.
     *
     * @return justificativa
     */
    public String getMotivo() { return motivo; }
    /**
     * Define justificativa.
     *
     * @param motivo justificativa
     */
    public void setMotivo(String motivo) { this.motivo = Formatos.limpar(motivo); }
    /**
     * Retorna pedido de origem, ou {@code null}.
     *
     * @return pedido de origem, ou {@code null}
     */
    public Long getPedidoId() { return pedidoId; }
    /**
     * Define pedido de origem.
     *
     * @param pedidoId pedido de origem
     */
    public void setPedidoId(Long pedidoId) { this.pedidoId = pedidoId; }
}
