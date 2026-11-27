package br.com.gestaocomercial.service.calculo;

import java.math.BigDecimal;
import java.util.List;

/**
 * Tabelas oficiais vigentes. Para atualizar em um novo ano, crie novos métodos com os
 * valores da nova portaria/lei e troque-os em {@link #inssVigente()} e {@link #irrfVigente()}.
 */
public final class TabelasTributarias {

    private TabelasTributarias() {
    }

    /**
     * INSS 2026 (Portaria Interministerial MPS/MF nº 13, de 9 de janeiro de 2026).
     * Teto de contribuição: R$ 8.475,55.
     *
     * @return cálculo do INSS com a tabela de 2026
     */
    public static CalculoInss inss2026() {
        return new CalculoInss(List.of(
                FaixaTributaria.de("1621.00", "0.075", "0"),
                FaixaTributaria.de("2902.84", "0.09", "0"),
                FaixaTributaria.de("4354.27", "0.12", "0"),
                FaixaTributaria.de("8475.55", "0.14", "0")), "2026");
    }

    /**
     * IRRF 2026: tabela progressiva mensal da Lei 15.191/2025 (vigente desde maio de 2025),
     * com o redutor mensal da Lei 15.270/2025 (a partir de janeiro de 2026).
     * Dedução por dependente R$ 189,59; desconto simplificado R$ 607,20.
     *
     * @return cálculo do IRRF com a tabela de 2026
     */
    public static CalculoIrrf irrf2026() {
        return new CalculoIrrf(List.of(
                FaixaTributaria.de("2428.80", "0", "0"),
                FaixaTributaria.de("2826.65", "0.075", "182.16"),
                FaixaTributaria.de("3751.05", "0.15", "394.16"),
                FaixaTributaria.de("4664.68", "0.225", "675.49"),
                FaixaTributaria.de(null, "0.275", "908.73")),
                new BigDecimal("189.59"),
                new BigDecimal("607.20"),
                new CalculoIrrf.Redutor(new BigDecimal("5000.00"), new BigDecimal("312.89"),
                        new BigDecimal("7350.00"), new BigDecimal("978.62"), new BigDecimal("0.133145")),
                "2026");
    }

    /**
     * Retorna tabela de INSS usada pelo sistema.
     *
     * @return tabela de INSS usada pelo sistema
     */
    public static CalculoTributo inssVigente() {
        return inss2026();
    }

    /**
     * Retorna tabela de IRRF usada pelo sistema.
     *
     * @return tabela de IRRF usada pelo sistema
     */
    public static CalculoTributo irrfVigente() {
        return irrf2026();
    }
}
