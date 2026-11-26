package br.com.gestaocomercial.exception;

/**
 * Uma operação válida em formato violou uma regra do negócio,
 * por exemplo: estoque insuficiente ou mudança de status não permitida.
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class RegraNegocioException extends SistemaException {

    /**
     * Cria a exceção.
     *
     * @param mensagem explicação da regra violada
     */
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }

    @Override
    public String getTitulo() {
        return "Operação não permitida";
    }
}
