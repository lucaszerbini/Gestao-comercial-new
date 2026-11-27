package br.com.gestaocomercial.service.calculo;

import java.math.BigDecimal;

/**
 * Uma faixa de tabela progressiva.
 *
 * @param limite          limite superior da faixa; {@code null} = sem limite (última faixa do IRRF)
 * @param aliquota        alíquota em fração, ex.: 0.075 para 7,5%
 * @param parcelaDeduzir  parcela a deduzir (usada no IRRF; zero no INSS)
 */
public record FaixaTributaria(BigDecimal limite, BigDecimal aliquota, BigDecimal parcelaDeduzir) {

    /**
     * Retorna faixa criada a partir de textos decimais.
     *
     * @param limite         limite superior, ou {@code null}
     * @param aliquota       alíquota em fração
     * @param parcelaDeduzir parcela a deduzir
     * @return faixa criada a partir de textos decimais
     */
    public static FaixaTributaria de(String limite, String aliquota, String parcelaDeduzir) {
        return new FaixaTributaria(limite == null ? null : new BigDecimal(limite),
                new BigDecimal(aliquota), new BigDecimal(parcelaDeduzir));
    }

    /**
     * Retorna {@code true} se o valor estiver dentro do limite desta faixa.
     *
     * @param valor valor a testar
     * @return {@code true} se o valor estiver dentro do limite desta faixa
     */
    public boolean contem(BigDecimal valor) {
        return limite == null || valor.compareTo(limite) <= 0;
    }

    /**
     * Retorna alíquota formatada, ex.: {@code 7,5%}.
     *
     * @return alíquota formatada, ex.: {@code 7,5%}
     */
    public String aliquotaTexto() {
        return aliquota.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString().replace('.', ',') + "%";
    }
}
