package br.com.gestaocomercial.exception;

/**
 * Raiz da hierarquia de exceções do sistema.
 * <p>
 * Todas as falhas previstas (validação, regra de negócio, registro inexistente,
 * banco de dados, configuração) estendem esta classe. Assim a interface gráfica
 * trata qualquer erro conhecido em um único ponto e mostra a mensagem ao usuário,
 * sem conhecer os detalhes de cada camada.
 * </p>
 * É não verificada ({@link RuntimeException}) para não obrigar cada método
 * intermediário a declarar {@code throws}.
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public abstract class SistemaException extends RuntimeException {

    /**
     * Cria a exceção com a mensagem para o usuário.
     *
     * @param mensagem texto exibido ao usuário
     */
    protected SistemaException(String mensagem) {
        super(mensagem);
    }

    /**
     * Cria a exceção preservando a causa original.
     *
     * @param mensagem texto exibido ao usuário
     * @param causa    exceção original (preservada para diagnóstico)
     */
    protected SistemaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    /**
     * Título curto usado nas janelas de mensagem.
     *
     * @return título do tipo de erro
     */
    public abstract String getTitulo();
}
