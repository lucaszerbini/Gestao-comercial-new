package br.com.gestaocomercial.model;

import java.math.BigDecimal;

/**
 * Tipos de movimentação de estoque.
 * <p>
 * Cada constante implementa a sua própria regra em {@link #aplicar(BigDecimal, BigDecimal)}
 * (polimorfismo dentro do enum): quem movimenta o estoque não precisa de
 * {@code if/switch} sobre o tipo.
 * </p>
 */
public enum TipoMovimentacao {

    /** Entrada de mercadoria: soma ao estoque. */
    ENTRADA("entrada", "Entrada") {
        @Override
        public BigDecimal aplicar(BigDecimal estoqueAtual, BigDecimal quantidade) {
            return estoqueAtual.add(quantidade);
        }
    },
    /** Saída (venda, perda, uso): subtrai do estoque. */
    SAIDA("saida", "Saída") {
        @Override
        public BigDecimal aplicar(BigDecimal estoqueAtual, BigDecimal quantidade) {
            return estoqueAtual.subtract(quantidade);
        }
    },
    /** Ajuste de inventário: a quantidade informada passa a ser o estoque. */
    AJUSTE("ajuste", "Ajuste") {
        @Override
        public BigDecimal aplicar(BigDecimal estoqueAtual, BigDecimal quantidade) {
            return quantidade;
        }
    };

    private final String codigo;
    private final String descricao;

    TipoMovimentacao(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }

    /**
     * Calcula o estoque resultante da movimentação.
     *
     * @param estoqueAtual estoque antes da movimentação
     * @param quantidade   quantidade informada
     * @return estoque depois da movimentação (pode ser negativo; quem chama valida)
     */
    public abstract BigDecimal aplicar(BigDecimal estoqueAtual, BigDecimal quantidade);

    /**
     * Retorna código gravado no banco.
     *
     * @return código gravado no banco
     */
    public String getCodigo() { return codigo; }

    /**
     * Retorna nome para exibição.
     *
     * @return nome para exibição
     */
    public String getDescricao() { return descricao; }

    /**
     * Retorna tipo correspondente.
     *
     * @param codigo código gravado no banco
     * @return tipo correspondente
     */
    public static TipoMovimentacao deCodigo(String codigo) {
        for (TipoMovimentacao t : values()) {
            if (t.codigo.equals(codigo)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Tipo de movimentação desconhecido: " + codigo);
    }

    @Override
    public String toString() {
        return descricao;
    }
}
