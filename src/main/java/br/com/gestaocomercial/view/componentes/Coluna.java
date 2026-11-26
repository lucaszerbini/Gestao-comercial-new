package br.com.gestaocomercial.view.componentes;

import java.util.function.Function;

/**
 * Definição de uma coluna de tabela: título, como obter o valor de cada objeto e como exibi-lo.
 *
 * @param titulo  cabeçalho
 * @param formato formatação da célula
 * @param valor   função que extrai o valor da linha
 * @param largura largura preferida em pixels (0 = automática)
 * @param <T>     tipo de objeto da linha
 * @author Lucas Nelson Nascimento Zerbini
 */
public record Coluna<T>(String titulo, Formato formato, Function<T, Object> valor, int largura) {

    /** Formatação aplicada pelo renderizador da tabela. */
    public enum Formato {
        /** Texto alinhado à esquerda. */
        TEXTO,
        /** {@code BigDecimal} como R$, à direita. */
        MOEDA,
        /** Quantidade sem zeros extras, à direita. */
        QUANTIDADE,
        /** Inteiro ou id, à direita. */
        NUMERO,
        /** {@code LocalDate} dd/MM/aaaa. */
        DATA,
        /** {@code LocalDateTime} dd/MM/aaaa HH:mm. */
        DATA_HORA
    }

    /**
     * Retorna coluna de texto.
     *
     * @param titulo cabeçalho
     * @param valor  extrator
     * @param <T>    tipo da linha
     * @return coluna de texto
     */
    public static <T> Coluna<T> texto(String titulo, Function<T, Object> valor) {
        return new Coluna<>(titulo, Formato.TEXTO, valor, 0);
    }

    /**
     * Retorna coluna configurada.
     *
     * @param titulo  cabeçalho
     * @param formato formatação
     * @param valor   extrator
     * @param largura largura preferida
     * @param <T>     tipo da linha
     * @return coluna configurada
     */
    public static <T> Coluna<T> de(String titulo, Formato formato, Function<T, Object> valor, int largura) {
        return new Coluna<>(titulo, formato, valor, largura);
    }
}
