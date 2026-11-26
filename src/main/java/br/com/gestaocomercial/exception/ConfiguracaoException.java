package br.com.gestaocomercial.exception;

/**
 * Arquivo de configuração ausente ou incompleto (ex.: {@code db.properties}).
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class ConfiguracaoException extends SistemaException {

    /**
     * Cria a exceção.
     *
     * @param mensagem o que está faltando e como corrigir
     */
    public ConfiguracaoException(String mensagem) {
        super(mensagem);
    }

    @Override
    public String getTitulo() {
        return "Configuração";
    }
}
