package br.com.gestaocomercial.exception;

/**
 * O registro procurado não existe ou foi inativado
 * (possivelmente por outro computador da rede).
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class RegistroNaoEncontradoException extends SistemaException {

    /**
     * Cria a exceção.
     *
     * @param entidade nome da entidade, ex.: "Cliente"
     * @param id       identificador procurado
     */
    public RegistroNaoEncontradoException(String entidade, Object id) {
        super(entidade + " #" + id + " não encontrado(a).");
    }

    @Override
    public String getTitulo() {
        return "Registro não encontrado";
    }
}
