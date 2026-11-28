package br.com.gestaocomercial.model;

import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Produto do catálogo, com preços e controle de estoque.
 * <p>
 * O estoque atual não é alterado por edição do cadastro: só muda por
 * {@link MovimentacaoEstoque} (entrada, saída, ajuste ou venda), para que
 * toda alteração fique rastreada.
 * </p>
 */
public class Produto extends EntidadeCadastro implements Validavel {

    /**
     * Cria um produto vazio (unidade padrão: un).
     */
    public Produto() {
    }

    private String nome;
    private String descricao;
    private String codigoBarras;
    private BigDecimal precoCusto = BigDecimal.ZERO;
    private BigDecimal precoVenda;
    private BigDecimal estoqueAtual = BigDecimal.ZERO;
    private BigDecimal estoqueMinimo = BigDecimal.ZERO;
    private UnidadeMedida unidade = UnidadeMedida.UN;
    private String categoria;

    @Override
    public List<String> validar() {
        List<String> erros = new ArrayList<>();
        if (Formatos.vazio(nome) || nome.trim().length() < 2) {
            erros.add("Nome: informe ao menos 2 caracteres.");
        }
        if (Formatos.vazio(codigoBarras) || codigoBarras.trim().length() < 4) {
            erros.add("Código de barras: informe ao menos 4 caracteres.");
        }
        if (precoCusto == null || precoCusto.signum() < 0) {
            erros.add("Preço de custo: não pode ser negativo.");
        } else if (!br.com.gestaocomercial.util.Validacoes.centavosValidos(precoCusto)) {
            erros.add("Preço de custo: use no máximo 2 casas decimais.");
        }
        if (precoVenda == null || precoVenda.signum() <= 0) {
            erros.add("Preço de venda: deve ser maior que zero.");
        } else if (!br.com.gestaocomercial.util.Validacoes.centavosValidos(precoVenda)) {
            erros.add("Preço de venda: use no máximo 2 casas decimais.");
        }
        if (estoqueMinimo == null || estoqueMinimo.signum() < 0) {
            erros.add("Estoque mínimo: não pode ser negativo.");
        }
        if (estoqueAtual == null || estoqueAtual.signum() < 0) {
            erros.add("Estoque: não pode ser negativo.");
        } else if (unidade != null && !unidade.isFracionavel() && estoqueAtual.stripTrailingZeros().scale() > 0) {
            erros.add("Estoque: a unidade " + unidade.getCodigo() + " não aceita quantidade fracionada.");
        }
        if (unidade == null) {
            erros.add("Unidade: obrigatória.");
        }
        return erros;
    }

    /**
     * Retorna {@code true} se o estoque atual for menor ou igual ao mínimo (regra original).
     *
     * @return {@code true} se o estoque atual for menor ou igual ao mínimo (regra original)
     */
    public boolean isEstoqueBaixo() {
        return estoqueAtual.compareTo(estoqueMinimo) <= 0;
    }

    /**
     * Margem de lucro sobre o preço de venda.
     *
     * @return percentual, ex.: 33.33; zero se o preço de venda não estiver definido
     */
    public BigDecimal getMargemPercentual() {
        if (precoVenda == null || precoVenda.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return precoVenda.subtract(precoCusto)
                .multiply(BigDecimal.valueOf(100))
                .divide(precoVenda, 2, RoundingMode.HALF_UP);
    }

    @Override
    public String getDescricaoResumida() {
        return nome + " (" + codigoBarras + ")";
    }

    /**
     * Retorna nome do produto.
     *
     * @return nome do produto
     */
    public String getNome() { return nome; }
    /**
     * Define nome do produto.
     *
     * @param nome nome do produto
     */
    public void setNome(String nome) { this.nome = Formatos.limpar(nome); }
    /**
     * Retorna descrição detalhada (opcional).
     *
     * @return descrição detalhada (opcional)
     */
    public String getDescricao() { return descricao; }
    /**
     * Define descrição detalhada (opcional).
     *
     * @param descricao descrição detalhada (opcional)
     */
    public void setDescricao(String descricao) { this.descricao = Formatos.limpar(descricao); }
    /**
     * Retorna código de barras (único no catálogo).
     *
     * @return código de barras (único no catálogo)
     */
    public String getCodigoBarras() { return codigoBarras; }
    /**
     * Define código de barras.
     *
     * @param codigoBarras código de barras
     */
    public void setCodigoBarras(String codigoBarras) { this.codigoBarras = Formatos.limpar(codigoBarras); }
    /**
     * Retorna preço de custo.
     *
     * @return preço de custo
     */
    public BigDecimal getPrecoCusto() { return precoCusto; }
    /**
     * Define preço de custo.
     *
     * @param precoCusto preço de custo
     */
    public void setPrecoCusto(BigDecimal precoCusto) { this.precoCusto = precoCusto; }
    /**
     * Retorna preço de venda.
     *
     * @return preço de venda
     */
    public BigDecimal getPrecoVenda() { return precoVenda; }
    /**
     * Define preço de venda.
     *
     * @param precoVenda preço de venda
     */
    public void setPrecoVenda(BigDecimal precoVenda) { this.precoVenda = precoVenda; }
    /**
     * Retorna estoque atual.
     *
     * @return estoque atual
     */
    public BigDecimal getEstoqueAtual() { return estoqueAtual; }
    /**
     * Define estoque atual (definido pelo banco ou no cadastro inicial).
     *
     * @param estoqueAtual estoque atual (definido pelo banco ou no cadastro inicial)
     */
    public void setEstoqueAtual(BigDecimal estoqueAtual) { this.estoqueAtual = estoqueAtual; }
    /**
     * Retorna estoque mínimo para alerta.
     *
     * @return estoque mínimo para alerta
     */
    public BigDecimal getEstoqueMinimo() { return estoqueMinimo; }
    /**
     * Define estoque mínimo para alerta.
     *
     * @param estoqueMinimo estoque mínimo para alerta
     */
    public void setEstoqueMinimo(BigDecimal estoqueMinimo) { this.estoqueMinimo = estoqueMinimo; }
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
     * Retorna categoria (opcional).
     *
     * @return categoria (opcional)
     */
    public String getCategoria() { return categoria; }
    /**
     * Define categoria (opcional).
     *
     * @param categoria categoria (opcional)
     */
    public void setCategoria(String categoria) { this.categoria = Formatos.limpar(categoria); }
}
