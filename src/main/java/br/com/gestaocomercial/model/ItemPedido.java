package br.com.gestaocomercial.model;

import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;

/**
 * Item de um pedido. Pertence ao {@link Pedido} (composição).
 * <p>
 * O preço unitário é uma cópia do preço de venda do produto no momento da venda:
 * se o preço do produto mudar depois, o pedido antigo continua com o valor cobrado.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class ItemPedido {

    private Long id;
    private Long produtoId;
    private String produtoNome;
    private UnidadeMedida unidade;
    private BigDecimal quantidade;
    private BigDecimal precoUnitario;

    /** Construtor vazio, usado pelo DAO. */
    public ItemPedido() {
    }

    /**
     * Cria uma nova instância.
     *
     * @param produto    produto vendido (fornece id, nome, unidade e preço atual)
     * @param quantidade quantidade vendida
     */
    public ItemPedido(Produto produto, BigDecimal quantidade) {
        this.produtoId = produto.getId();
        this.produtoNome = produto.getNome();
        this.unidade = produto.getUnidade();
        this.precoUnitario = produto.getPrecoVenda();
        this.quantidade = quantidade;
    }

    /**
     * Retorna quantidade × preço unitário, arredondado em centavos.
     *
     * @return quantidade × preço unitário, arredondado em centavos
     */
    public BigDecimal getSubtotal() {
        if (quantidade == null || precoUnitario == null) {
            return BigDecimal.ZERO;
        }
        return Formatos.centavos(quantidade.multiply(precoUnitario));
    }

    /**
     * Acrescenta quantidade a um item já existente (mesmo produto lançado duas vezes).
     *
     * @param adicional quantidade a somar
     */
    void somarQuantidade(BigDecimal adicional) {
        this.quantidade = this.quantidade.add(adicional);
    }

    /**
     * Retorna id do item no banco.
     *
     * @return id do item no banco
     */
    public Long getId() { return id; }
    /**
     * Define id do item.
     *
     * @param id id do item
     */
    public void setId(Long id) { this.id = id; }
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
     * Retorna nome do produto.
     *
     * @return nome do produto
     */
    public String getProdutoNome() { return produtoNome; }
    /**
     * Define nome do produto.
     *
     * @param produtoNome nome do produto
     */
    public void setProdutoNome(String produtoNome) { this.produtoNome = produtoNome; }
    /**
     * Retorna unidade de venda.
     *
     * @return unidade de venda
     */
    public UnidadeMedida getUnidade() { return unidade; }
    /**
     * Define unidade de venda.
     *
     * @param unidade unidade de venda
     */
    public void setUnidade(UnidadeMedida unidade) { this.unidade = unidade; }
    /**
     * Retorna quantidade vendida.
     *
     * @return quantidade vendida
     */
    public BigDecimal getQuantidade() { return quantidade; }
    /**
     * Define quantidade vendida.
     *
     * @param quantidade quantidade vendida
     */
    public void setQuantidade(BigDecimal quantidade) { this.quantidade = quantidade; }
    /**
     * Retorna preço unitário cobrado.
     *
     * @return preço unitário cobrado
     */
    public BigDecimal getPrecoUnitario() { return precoUnitario; }
    /**
     * Define preço unitário cobrado.
     *
     * @param precoUnitario preço unitário cobrado
     */
    public void setPrecoUnitario(BigDecimal precoUnitario) { this.precoUnitario = precoUnitario; }
}
