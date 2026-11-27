package br.com.gestaocomercial.service.calculo;

import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Funcionario;
import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.time.YearMonth;

/**
 * Cálculos de folha: salário líquido e férias. Não acessa banco; recebe os tributos
 * pela interface {@link CalculoTributo}, o que permite testar com qualquer tabela.
 */
public class CalculadoraFolha {

    private static final BigDecimal TRINTA = BigDecimal.valueOf(30);
    private static final BigDecimal TRES = BigDecimal.valueOf(3);

    /**
     * Demonstrativo de salário.
     *
     * @param funcionario      nome do funcionário
     * @param mesReferencia    mês de referência
     * @param salarioBase      salário base
     * @param outrosBeneficios benefícios tributáveis somados ao salário
     * @param inss             cálculo do INSS
     * @param irrf             cálculo do IRRF
     * @param outrosDescontos  descontos adicionais
     */
    public record CalculoSalario(String funcionario, YearMonth mesReferencia, BigDecimal salarioBase,
                                 BigDecimal outrosBeneficios, ResultadoTributo inss, ResultadoTributo irrf,
                                 BigDecimal outrosDescontos) {
        /**
         * Retorna salário base + benefícios.
         *
         * @return salário base + benefícios
         */
        public BigDecimal bruto() {
            return salarioBase.add(outrosBeneficios);
        }

        /**
         * Retorna bruto − INSS − IRRF − outros descontos.
         *
         * @return bruto − INSS − IRRF − outros descontos
         */
        public BigDecimal liquido() {
            return Formatos.centavos(bruto().subtract(inss.valor()).subtract(irrf.valor()).subtract(outrosDescontos));
        }
    }

    /**
     * Demonstrativo de férias.
     *
     * @param funcionario       nome do funcionário
     * @param periodoInicio     início do período aquisitivo
     * @param periodoFim        fim do período aquisitivo
     * @param diasGozo          dias de descanso
     * @param diasAbono         dias vendidos (abono pecuniário)
     * @param valorFerias       remuneração dos dias de gozo
     * @param tercoConstitucional 1/3 sobre as férias gozadas
     * @param valorAbono        abono pecuniário com o seu 1/3 (isento de INSS e IRRF)
     * @param inss              INSS sobre férias + 1/3
     * @param irrf              IRRF sobre férias + 1/3
     */
    public record CalculoFerias(String funcionario, LocalDate periodoInicio, LocalDate periodoFim,
                                int diasGozo, int diasAbono, BigDecimal valorFerias, BigDecimal tercoConstitucional,
                                BigDecimal valorAbono, ResultadoTributo inss, ResultadoTributo irrf) {
        /**
         * Retorna férias + 1/3 + abono.
         *
         * @return férias + 1/3 + abono
         */
        public BigDecimal totalBruto() {
            return valorFerias.add(tercoConstitucional).add(valorAbono);
        }

        /**
         * Retorna total bruto − INSS − IRRF.
         *
         * @return total bruto − INSS − IRRF
         */
        public BigDecimal totalLiquido() {
            return Formatos.centavos(totalBruto().subtract(inss.valor()).subtract(irrf.valor()));
        }
    }

    private final CalculoTributo inss;
    private final CalculoTributo irrf;

    /**
     * Cria uma nova instância.
     *
     * @param inss cálculo do INSS
     * @param irrf cálculo do IRRF
     */
    public CalculadoraFolha(CalculoTributo inss, CalculoTributo irrf) {
        this.inss = inss;
        this.irrf = irrf;
    }

    /**
     * Retorna calculadora com as tabelas vigentes.
     *
     * @return calculadora com as tabelas vigentes
     */
    public static CalculadoraFolha vigente() {
        return new CalculadoraFolha(TabelasTributarias.inssVigente(), TabelasTributarias.irrfVigente());
    }

    /**
     * Calcula o salário líquido do mês.
     *
     * @param f                funcionário (salário base e dependentes)
     * @param mes              mês de referência
     * @param outrosBeneficios benefícios tributáveis ({@code null} = zero)
     * @param outrosDescontos  outros descontos ({@code null} = zero)
     * @return demonstrativo
     */
    public CalculoSalario calcularSalario(Funcionario f, YearMonth mes, BigDecimal outrosBeneficios,
                                          BigDecimal outrosDescontos) {
        BigDecimal beneficios = naoNegativo(outrosBeneficios, "Outros benefícios");
        BigDecimal descontos = naoNegativo(outrosDescontos, "Outros descontos");
        BigDecimal bruto = f.getSalarioBase().add(beneficios);

        ResultadoTributo rInss = inss.calcular(new BaseTributavel(bruto, f.getDependentes(), BigDecimal.ZERO));
        ResultadoTributo rIrrf = irrf.calcular(new BaseTributavel(bruto, f.getDependentes(), rInss.valor()));
        return new CalculoSalario(f.getNome(), mes, f.getSalarioBase(), beneficios, rInss, rIrrf, descontos);
    }

    /**
     * Calcula as férias do período aquisitivo mais recente já completado.
     * <p>
     * Com abono pecuniário, o funcionário goza 20 dias e vende 10 (regra do sistema original).
     * O abono e o seu 1/3 não entram na base de INSS e IRRF.
     * </p>
     *
     * @param f     funcionário
     * @param dias  dias de férias (5 a 30); ignorado se houver abono
     * @param abono {@code true} para vender 10 dias
     * @param hoje  data de referência
     * @return demonstrativo
     * @throws RegraNegocioException se o funcionário ainda não completou 12 meses
     */
    public CalculoFerias calcularFerias(Funcionario f, int dias, boolean abono, LocalDate hoje) {
        if (!abono && (dias < 5 || dias > 30)) {
            throw new ValidacaoException("Dias de férias: informe de 5 a 30.");
        }
        int anosCompletos = Period.between(f.getDataAdmissao(), hoje).getYears();
        if (anosCompletos < 1) {
            throw new RegraNegocioException(f.getNome() + " ainda não completou 12 meses de trabalho "
                    + "(período aquisitivo de férias).");
        }
        LocalDate inicio = f.getDataAdmissao().plusYears(anosCompletos - 1L);
        LocalDate fim = inicio.plusYears(1).minusDays(1);

        int diasGozo = abono ? 20 : dias;
        int diasAbono = abono ? 10 : 0;
        BigDecimal valorDia = f.getSalarioBase().divide(TRINTA, 10, RoundingMode.HALF_UP);
        BigDecimal valorFerias = Formatos.centavos(valorDia.multiply(BigDecimal.valueOf(diasGozo)));
        BigDecimal terco = Formatos.centavos(valorFerias.divide(TRES, 10, RoundingMode.HALF_UP));
        BigDecimal abonoBase = valorDia.multiply(BigDecimal.valueOf(diasAbono));
        BigDecimal valorAbono = Formatos.centavos(abonoBase.add(abonoBase.divide(TRES, 10, RoundingMode.HALF_UP)));

        BigDecimal tributavel = valorFerias.add(terco);
        ResultadoTributo rInss = inss.calcular(new BaseTributavel(tributavel, f.getDependentes(), BigDecimal.ZERO));
        ResultadoTributo rIrrf = irrf.calcular(new BaseTributavel(tributavel, f.getDependentes(), rInss.valor()));
        return new CalculoFerias(f.getNome(), inicio, fim, diasGozo, diasAbono, valorFerias, terco, valorAbono, rInss, rIrrf);
    }

    private static BigDecimal naoNegativo(BigDecimal valor, String campo) {
        if (valor == null) {
            return BigDecimal.ZERO;
        }
        if (valor.signum() < 0) {
            throw new ValidacaoException(campo + ": não pode ser negativo.");
        }
        return valor;
    }
}
