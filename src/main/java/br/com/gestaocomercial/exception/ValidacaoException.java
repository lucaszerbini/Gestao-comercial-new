package br.com.gestaocomercial.exception;

import java.util.List;

/**
 * Dados informados pelo usuário estão incompletos ou em formato inválido.
 * Carrega a lista completa de problemas, para que o usuário corrija tudo de uma vez.
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class ValidacaoException extends SistemaException {

    private final List<String> erros;

    /**
     * Cria a exceção.
     *
     * @param erros lista de mensagens de validação (não vazia)
     */
    public ValidacaoException(List<String> erros) {
        super(String.join("\n", erros));
        this.erros = List.copyOf(erros);
    }

    /**
     * Cria a exceção.
     *
     * @param erro mensagem única de validação
     */
    public ValidacaoException(String erro) {
        this(List.of(erro));
    }

    /**
     * Retorna mensagens de validação, imutável.
     *
     * @return mensagens de validação, imutável
     */
    public List<String> getErros() {
        return erros;
    }

    @Override
    public String getTitulo() {
        return "Dados inválidos";
    }
}
