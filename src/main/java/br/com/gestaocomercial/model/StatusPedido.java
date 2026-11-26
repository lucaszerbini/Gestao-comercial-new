package br.com.gestaocomercial.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ciclo de vida de um pedido.
 * <pre>
 * aberto → confirmado → em_preparo → pronto → entregue
 *    ↘          ↘             ↘          ↘
 *                      cancelado
 * </pre>
 * O próprio enum sabe para quais status pode avançar, então a regra de transição
 * fica em um único lugar (antes ficava em um mapa dentro do serviço).
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public enum StatusPedido {
    /** Pedido registrado, aguardando confirmação. */
    ABERTO("aberto", "Aberto"),
    /** Confirmado com o cliente. */
    CONFIRMADO("confirmado", "Confirmado"),
    /** Em preparação. */
    EM_PREPARO("em_preparo", "Em preparo"),
    /** Pronto para entrega ou retirada. */
    PRONTO("pronto", "Pronto"),
    /** Entregue: gera a receita no financeiro. Estado final. */
    ENTREGUE("entregue", "Entregue"),
    /** Cancelado: devolve o estoque. Estado final. */
    CANCELADO("cancelado", "Cancelado");

    private final String codigo;
    private final String descricao;

    StatusPedido(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }

    /**
     * Status para os quais este pode mudar.
     *
     * @return conjunto de destinos permitidos (vazio para estados finais)
     */
    public Set<StatusPedido> proximosPermitidos() {
        return switch (this) {
            case ABERTO -> EnumSet.of(CONFIRMADO, CANCELADO);
            case CONFIRMADO -> EnumSet.of(EM_PREPARO, CANCELADO);
            case EM_PREPARO -> EnumSet.of(PRONTO, CANCELADO);
            case PRONTO -> EnumSet.of(ENTREGUE, CANCELADO);
            case ENTREGUE, CANCELADO -> EnumSet.noneOf(StatusPedido.class);
        };
    }

    /**
     * Retorna {@code true} se a transição for permitida.
     *
     * @param destino status desejado
     * @return {@code true} se a transição for permitida
     */
    public boolean podeMudarPara(StatusPedido destino) {
        return proximosPermitidos().contains(destino);
    }

    /**
     * Retorna {@code true} para entregue e cancelado.
     *
     * @return {@code true} para entregue e cancelado
     */
    public boolean isFinal() {
        return proximosPermitidos().isEmpty();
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
     * Retorna status correspondente.
     *
     * @param codigo código gravado no banco
     * @return status correspondente
     */
    public static StatusPedido deCodigo(String codigo) {
        for (StatusPedido s : values()) {
            if (s.codigo.equals(codigo)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Status desconhecido: " + codigo);
    }

    @Override
    public String toString() {
        return descricao;
    }
}
