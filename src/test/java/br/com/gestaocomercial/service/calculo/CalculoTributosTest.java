package br.com.gestaocomercial.service.calculo;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * INSS e IRRF 2026. Valores esperados conferidos com exemplos publicados para a
 * Portaria MPS/MF nº 13/2026 (INSS) e a Lei 15.270/2025 (redutor do IRRF).
 */
class CalculoTributosTest {

    private final CalculoTributo inss = TabelasTributarias.inss2026();
    private final CalculoTributo irrf = TabelasTributarias.irrf2026();

    private static void assertValor(String esperado, BigDecimal real) {
        assertEquals(new BigDecimal(esperado), real.setScale(2, java.math.RoundingMode.HALF_UP));
    }

    private BigDecimal inss(String salario) {
        return inss.calcular(new BaseTributavel(new BigDecimal(salario), 0, BigDecimal.ZERO)).valor();
    }

    @Test
    void inssPrimeiraFaixaSalarioMinimo() {
        assertValor("121.58", inss("1621.00"));
    }

    @Test
    void inssProgressivoPorFaixas() {
        assertValor("711.51", inss("6500.00"));
    }

    @Test
    void inssLimitadoAoTeto() {
        assertValor("988.09", inss("8475.55"));
        assertValor("988.09", inss("15000.00"));
    }

    @Test
    void irrfComRedutorParcialEntre5000e7350() {
        BigDecimal bruto = new BigDecimal("6500.00");
        ResultadoTributo r = irrf.calcular(new BaseTributavel(bruto, 0, inss("6500.00")));
        assertValor("5788.49", r.baseCalculo());
        assertValor("683.10", r.valorApurado());
        assertValor("113.18", r.reducao());
        assertValor("569.92", r.valor());
    }

    @Test
    void irrfZeradoAte5000() {
        ResultadoTributo r = irrf.calcular(new BaseTributavel(new BigDecimal("5000.00"), 0, inss("5000.00")));
        assertValor("312.89", r.valorApurado());
        assertValor("0.00", r.valor());
    }

    @Test
    void irrfUsaDescontoSimplificadoQuandoMaisVantajoso() {
        // INSS de 3.000 (248,60) é menor que o desconto simplificado (607,20): base = 2.392,80 → isento
        ResultadoTributo r = irrf.calcular(new BaseTributavel(new BigDecimal("3000.00"), 0, inss("3000.00")));
        assertValor("2392.80", r.baseCalculo());
        assertValor("0.00", r.valor());
    }

    @Test
    void irrfComDependentes() {
        // 6.500 com 2 dependentes: base = 6.500 − 711,51 − 2 × 189,59 = 5.409,31
        ResultadoTributo r = irrf.calcular(new BaseTributavel(new BigDecimal("6500.00"), 2, inss("6500.00")));
        assertValor("5409.31", r.baseCalculo());
        assertValor("578.83", r.valorApurado());
        assertValor("465.65", r.valor());
    }

    @Test
    void irrfSemRedutorAcimaDe7350() {
        ResultadoTributo r = irrf.calcular(new BaseTributavel(new BigDecimal("10000.00"), 0, inss("10000.00")));
        assertValor("0.00", r.reducao());
        assertValor("1569.55", r.valor());
    }
}
