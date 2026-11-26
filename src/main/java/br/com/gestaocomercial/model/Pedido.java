package br.com.gestaocomercial.model;

import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Pedido de venda.
 * <p>
 * Encapsula os seus itens: a lista só muda por {@link #adicionarItem(Produto, BigDecimal)}
 * e {@link #removerItem(int)}, e subtotal e total são sempre calculados a partir dos itens,
 * nunca atribuídos de fora. Total = subtotal − desconto + taxa de entrega.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class Pedido extends EntidadeBase implements Validavel {

    /**
     * Cria um pedido vazio, com status aberto.
     */
    public Pedido() {
    }

    private Long clienteId;
    private String clienteNome;
    private StatusPedido status = StatusPedido.ABERTO;
    private final List<ItemPedido> itens = new ArrayList<>();
    private BigDecimal desconto = BigDecimal.ZERO;
    private BigDecimal taxaEntrega = BigDecimal.ZERO;
    private BigDecimal distanciaKm;
    private String observacoes;
    private LocalDateTime atualizadoEm;

    /**
     * Adiciona um produto ao pedido. Se o produto já estiver no pedido,
     * soma a quantidade ao item existente em vez de duplicar a linha.
     *
     * @param produto    produto vendido
     * @param quantidade quantidade vendida
     */
    public void adicionarItem(Produto produto, BigDecimal quantidade) {
        for (ItemPedido item : itens) {
            if (Objects.equals(item.getProdutoId(), produto.getId())) {
                item.somarQuantidade(quantidade);
                return;
            }
        }
        itens.add(new ItemPedido(produto, quantidade));
    }

    /**
     * Usado pelo DAO para remontar o pedido lido do banco.
     *
     * @param item item já gravado
     */
    public void carregarItem(ItemPedido item) {
        itens.add(item);
    }

    /**
     * Remove um item do pedido.
     *
     * @param indice posição do item na lista
     */
    public void removerItem(int indice) {
        itens.remove(indice);
    }

    /**
     * Retorna itens do pedido (somente leitura).
     *
     * @return itens do pedido (somente leitura)
     */
    public List<ItemPedido> getItens() {
        return Collections.unmodifiableList(itens);
    }

    /**
     * Retorna soma dos subtotais dos itens.
     *
     * @return soma dos subtotais dos itens
     */
    public BigDecimal getSubtotal() {
        return itens.stream().map(ItemPedido::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Retorna subtotal − desconto + taxa de entrega.
     *
     * @return subtotal − desconto + taxa de entrega
     */
    public BigDecimal getTotal() {
        return Formatos.centavos(getSubtotal().subtract(desconto).add(taxaEntrega));
    }

    @Override
    public List<String> validar() {
        List<String> erros = new ArrayList<>();
        if (itens.isEmpty()) {
            erros.add("Itens: o pedido precisa de pelo menos um item.");
        }
        for (ItemPedido item : itens) {
            if (item.getQuantidade() == null || item.getQuantidade().signum() <= 0) {
                erros.add("Item " + item.getProdutoNome() + ": quantidade deve ser maior que zero.");
            } else if (item.getUnidade() != null && !item.getUnidade().isFracionavel()
                    && item.getQuantidade().stripTrailingZeros().scale() > 0) {
                erros.add("Item " + item.getProdutoNome() + ": a unidade " + item.getUnidade().getCodigo()
                        + " não aceita quantidade fracionada.");
            }
        }
        if (desconto == null || desconto.signum() < 0) {
            erros.add("Desconto: não pode ser negativo.");
        } else if (!br.com.gestaocomercial.util.Validacoes.centavosValidos(desconto)) {
            erros.add("Desconto: use no máximo 2 casas decimais.");
        }
        if (taxaEntrega == null || taxaEntrega.signum() < 0) {
            erros.add("Taxa de entrega: não pode ser negativa.");
        } else if (!br.com.gestaocomercial.util.Validacoes.centavosValidos(taxaEntrega)) {
            erros.add("Taxa de entrega: use no máximo 2 casas decimais.");
        }
        if (desconto != null && taxaEntrega != null && getTotal().signum() < 0) {
            erros.add("Desconto: não pode ser maior que o valor do pedido.");
        }
        return erros;
    }

    /**
     * Retorna id do cliente, ou {@code null} para venda de balcão.
     *
     * @return id do cliente, ou {@code null} para venda de balcão
     */
    public Long getClienteId() { return clienteId; }
    /**
     * Define id do cliente, ou {@code null}.
     *
     * @param clienteId id do cliente, ou {@code null}
     */
    public void setClienteId(Long clienteId) { this.clienteId = clienteId; }
    /**
     * Retorna nome do cliente (preenchido em consultas).
     *
     * @return nome do cliente (preenchido em consultas)
     */
    public String getClienteNome() { return clienteNome; }
    /**
     * Define nome do cliente.
     *
     * @param clienteNome nome do cliente
     */
    public void setClienteNome(String clienteNome) { this.clienteNome = clienteNome; }
    /**
     * Retorna status atual.
     *
     * @return status atual
     */
    public StatusPedido getStatus() { return status; }
    /**
     * Define status atual (alterado pelo serviço, que valida a transição).
     *
     * @param status status atual (alterado pelo serviço, que valida a transição)
     */
    public void setStatus(StatusPedido status) { this.status = status; }
    /**
     * Retorna desconto em reais.
     *
     * @return desconto em reais
     */
    public BigDecimal getDesconto() { return desconto; }
    /**
     * Define desconto em reais ({@code null} vira zero).
     *
     * @param desconto desconto em reais ({@code null} vira zero)
     */
    public void setDesconto(BigDecimal desconto) { this.desconto = desconto == null ? BigDecimal.ZERO : desconto; }
    /**
     * Retorna taxa de entrega em reais.
     *
     * @return taxa de entrega em reais
     */
    public BigDecimal getTaxaEntrega() { return taxaEntrega; }
    /**
     * Define taxa de entrega ({@code null} vira zero).
     *
     * @param taxaEntrega taxa de entrega ({@code null} vira zero)
     */
    public void setTaxaEntrega(BigDecimal taxaEntrega) { this.taxaEntrega = taxaEntrega == null ? BigDecimal.ZERO : taxaEntrega; }
    /**
     * Retorna distância de entrega calculada, ou {@code null} se a taxa foi digitada.
     *
     * @return distância de entrega calculada, ou {@code null} se a taxa foi digitada
     */
    public BigDecimal getDistanciaKm() { return distanciaKm; }
    /**
     * Define distância usada no cálculo da taxa.
     *
     * @param distanciaKm distância usada no cálculo da taxa
     */
    public void setDistanciaKm(BigDecimal distanciaKm) { this.distanciaKm = distanciaKm; }
    /**
     * Retorna observações (opcional).
     *
     * @return observações (opcional)
     */
    public String getObservacoes() { return observacoes; }
    /**
     * Define observações (opcional).
     *
     * @param observacoes observações (opcional)
     */
    public void setObservacoes(String observacoes) { this.observacoes = Formatos.limpar(observacoes); }
    /**
     * Retorna data da última alteração.
     *
     * @return data da última alteração
     */
    public LocalDateTime getAtualizadoEm() { return atualizadoEm; }
    /**
     * Define data da última alteração.
     *
     * @param atualizadoEm data da última alteração
     */
    public void setAtualizadoEm(LocalDateTime atualizadoEm) { this.atualizadoEm = atualizadoEm; }
}
