package br.com.gestaocomercial.model;

/**
 * Unidades de venda aceitas para produtos (as mesmas do sistema original).
 * Indica também se a unidade admite quantidades fracionadas.
 */
public enum UnidadeMedida {
    /** Unidade. */
    UN("un", "Unidade", false),
    /** Quilograma. */
    KG("kg", "Quilograma", true),
    /** Grama. */
    G("g", "Grama", false),
    /** Litro. */
    L("l", "Litro", true),
    /** Mililitro. */
    ML("ml", "Mililitro", false),
    /** Caixa. */
    CX("cx", "Caixa", false),
    /** Peça. */
    PC("pc", "Peça", false);

    private final String codigo;
    private final String descricao;
    private final boolean fracionavel;

    UnidadeMedida(String codigo, String descricao, boolean fracionavel) {
        this.codigo = codigo;
        this.descricao = descricao;
        this.fracionavel = fracionavel;
    }

    /**
     * Retorna código gravado no banco, ex.: {@code kg}.
     *
     * @return código gravado no banco, ex.: {@code kg}
     */
    public String getCodigo() { return codigo; }

    /**
     * Retorna nome por extenso.
     *
     * @return nome por extenso
     */
    public String getDescricao() { return descricao; }

    /**
     * Retorna {@code true} se aceita quantidades como 1,5.
     *
     * @return {@code true} se aceita quantidades como 1,5
     */
    public boolean isFracionavel() { return fracionavel; }

    /**
     * Retorna unidade correspondente.
     *
     * @param codigo código gravado no banco
     * @return unidade correspondente
     * @throws IllegalArgumentException se o código for desconhecido
     */
    public static UnidadeMedida deCodigo(String codigo) {
        for (UnidadeMedida u : values()) {
            if (u.codigo.equalsIgnoreCase(codigo)) {
                return u;
            }
        }
        throw new IllegalArgumentException("Unidade desconhecida: " + codigo);
    }

    @Override
    public String toString() {
        return codigo + " — " + descricao;
    }
}
