package br.com.gestaocomercial.model;

/**
 * Natureza de um lançamento financeiro.
 */
public enum TipoLancamento {
    /** Dinheiro que entra. */
    RECEITA("receita", "Receita"),
    /** Dinheiro que sai. */
    DESPESA("despesa", "Despesa");

    private final String codigo;
    private final String descricao;

    TipoLancamento(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }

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
    public static TipoLancamento deCodigo(String codigo) {
        return "receita".equals(codigo) ? RECEITA : DESPESA;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
