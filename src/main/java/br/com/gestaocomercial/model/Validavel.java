package br.com.gestaocomercial.model;

import br.com.gestaocomercial.exception.ValidacaoException;

import java.util.List;

/**
 * Objeto capaz de conferir a própria consistência.
 * <p>
 * Cada entidade conhece as suas regras de preenchimento (campos obrigatórios,
 * faixas de valores). A camada de serviço chama {@link #validarOuLancar()} antes
 * de gravar, então nenhum dado inválido chega ao banco, venha de qual tela vier.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public interface Validavel {

    /**
     * Confere os dados do objeto.
     *
     * @return lista de problemas encontrados; vazia se estiver tudo certo
     */
    List<String> validar();

    /**
     * Executa {@link #validar()} e lança exceção se houver qualquer problema.
     *
     * @throws ValidacaoException com todas as mensagens encontradas
     */
    default void validarOuLancar() {
        List<String> erros = validar();
        if (!erros.isEmpty()) {
            throw new ValidacaoException(erros);
        }
    }
}
