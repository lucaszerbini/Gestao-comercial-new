package br.com.gestaocomercial.model;

import java.util.Set;

/**
 * Perfil de acesso de um usuário do sistema.
 * <p>
 * O próprio perfil conhece quais áreas (itens do menu principal) ele pode abrir,
 * então a regra de autorização fica em um único lugar, fora da interface gráfica.
 * O {@link #ADMIN} tem acesso total; o {@link #USUARIO} (funcionário comum) só
 * enxerga as áreas de operação do dia a dia.
 * </p>
 *  
 * @author Silvia Yukie Moriyama
 */
public enum Perfil {
    /** Dono ou pessoa autorizada por ele: acesso total ao sistema. */
    ADMIN("ADMIN", "Administrador"),
    /** Funcionário comum: acesso apenas a Clientes, Pedidos e Produtos. */
    USUARIO("USUARIO", "Usuário");

    /** Áreas liberadas ao funcionário comum (nomes iguais aos itens do menu principal). */
    private static final Set<String> AREAS_USUARIO = Set.of("Pedidos", "Clientes", "Produtos");

    private final String codigo;
    private final String descricao;

    Perfil(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }

    /**
     * Retorna {@code true} se este perfil pode abrir a área informada.
     *
     * @param area nome da área (mesmo texto do item do menu principal)
     * @return {@code true} se este perfil pode abrir a área informada
     */
    public boolean podeAcessar(String area) {
        return this == ADMIN || AREAS_USUARIO.contains(area);
    }

    /**
     * Retorna a área exibida logo após o login para este perfil.
     *
     * @return {@code "Painel"} para o administrador; {@code "Pedidos"} para o usuário comum
     */
    public String telaInicial() {
        return this == ADMIN ? "Painel" : "Pedidos";
    }

    /**
     * Retorna código gravado no banco.
     *
     * @return código gravado no banco
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Retorna nome para exibição.
     *
     * @return nome para exibição
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Retorna o perfil correspondente ao código gravado no banco.
     *
     * @param codigo código gravado no banco ({@code ADMIN} ou {@code USUARIO})
     * @return perfil correspondente
     * @throws IllegalArgumentException se o código não existir
     */
    public static Perfil deCodigo(String codigo) {
        for (Perfil p : values()) {
            if (p.codigo.equals(codigo)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Perfil desconhecido: " + codigo);
    }

    @Override
    public String toString() {
        return descricao;
    }
}
