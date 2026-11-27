package br.com.gestaocomercial.service.calculo;

import java.math.BigDecimal;

/**
 * Dados de entrada comuns aos cálculos de tributos sobre rendimentos do trabalho.
 *
 * @param rendimentoBruto rendimento tributável do mês, antes de qualquer desconto
 * @param dependentes     dependentes declarados para IRRF
 * @param inssRetido      INSS já calculado (dedutível no IRRF); zero ao calcular o próprio INSS
 */
public record BaseTributavel(BigDecimal rendimentoBruto, int dependentes, BigDecimal inssRetido) {
}
