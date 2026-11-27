package br.com.gestaocomercial.service.calculo;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Resultado detalhado do cálculo de um tributo, para exibição ao usuário.
 *
 * @param tributo      nome do tributo (INSS, IRRF)
 * @param baseCalculo  base sobre a qual a tabela foi aplicada
 * @param faixa        descrição da faixa/alíquota aplicada
 * @param valorApurado valor pela tabela, antes de reduções
 * @param reducao      redução legal aplicada (redutor do IRRF 2026); zero se não houver
 */
public record ResultadoTributo(String tributo, BigDecimal baseCalculo, String faixa,
                               BigDecimal valorApurado, BigDecimal reducao) {

    /**
     * Retorna valor efetivamente descontado (apurado − redução).
     *
     * @return valor efetivamente descontado (apurado − redução)
     */
    public BigDecimal valor() {
        return valorApurado.subtract(reducao);
    }

    /**
     * Retorna percentual efetivo sobre o rendimento, ex.: 8,52.
     *
     * @param rendimento rendimento bruto de referência
     * @return percentual efetivo sobre o rendimento, ex.: 8,52
     */
    public BigDecimal aliquotaEfetiva(BigDecimal rendimento) {
        if (rendimento == null || rendimento.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return valor().multiply(BigDecimal.valueOf(100)).divide(rendimento, 2, RoundingMode.HALF_UP);
    }
}
