package br.com.gestaocomercial.exception;

/**
 * Falha de comunicação com o banco de dados (servidor fora do ar, rede, SQL).
 * Envolve a {@link java.sql.SQLException} original, disponível em {@link #getCause()}.
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class PersistenciaException extends SistemaException {

    /**
     * Cria a exceção.
     *
     * @param mensagem descrição amigável
     * @param causa    exceção JDBC original
     */
    public PersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    @Override
    public String getTitulo() {
        return "Erro no banco de dados";
    }
}
