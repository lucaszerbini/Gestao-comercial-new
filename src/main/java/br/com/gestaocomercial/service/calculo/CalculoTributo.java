package br.com.gestaocomercial.service.calculo;

/**
 * Contrato comum dos tributos descontados em folha.
 * <p>
 * INSS e IRRF usam algoritmos diferentes (alíquota por fatia × alíquota cheia com
 * parcela a deduzir e redutor), mas a folha de pagamento trata os dois da mesma forma
 * através desta interface. Trocar a tabela de um ano por outro é só criar outra
 * instância, sem alterar quem calcula a folha.
 * </p>
 */
public interface CalculoTributo {

    /**
     * Retorna nome do tributo.
     *
     * @return nome do tributo
     */
    String getNome();

    /**
     * Retorna resultado detalhado.
     *
     * @param base rendimento e dados do contribuinte
     * @return resultado detalhado
     */
    ResultadoTributo calcular(BaseTributavel base);
}
