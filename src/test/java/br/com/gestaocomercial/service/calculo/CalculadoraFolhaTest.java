package br.com.gestaocomercial.service.calculo;

import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Funcionario;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CalculadoraFolhaTest {

    private final CalculadoraFolha folha = CalculadoraFolha.vigente();
    private final LocalDate hoje = LocalDate.of(2026, 11, 11);

    private static Funcionario funcionario(String salario, int dependentes, LocalDate admissao) {
        Funcionario f = new Funcionario();
        f.setNome("Teste");
        f.setSalarioBase(new BigDecimal(salario));
        f.setDependentes(dependentes);
        f.setDataAdmissao(admissao);
        return f;
    }

    @Test
    void salarioLiquido() {
        var c = folha.calcularSalario(funcionario("6500.00", 0, hoje.minusYears(3)), YearMonth.of(2026, 11),
                null, new BigDecimal("50.00"));
        // 6.500 − 711,51 (INSS) − 569,92 (IRRF) − 50,00
        assertEquals(new BigDecimal("5168.57"), c.liquido());
    }

    @Test
    void beneficiosEntramNoBruto() {
        var c = folha.calcularSalario(funcionario("6000.00", 0, hoje.minusYears(1)), YearMonth.of(2026, 11),
                new BigDecimal("500.00"), BigDecimal.ZERO);
        assertEquals(new BigDecimal("6500.00"), c.bruto());
        assertEquals(new BigDecimal("711.51"), c.inss().valor());
    }

    @Test
    void feriasIntegrais() {
        var c = folha.calcularFerias(funcionario("3000.00", 0, LocalDate.of(2024, 3, 1)), 30, false, hoje);
        assertEquals(LocalDate.of(2025, 3, 1), c.periodoInicio());
        assertEquals(LocalDate.of(2026, 2, 28), c.periodoFim());
        assertEquals(new BigDecimal("3000.00"), c.valorFerias());
        assertEquals(new BigDecimal("1000.00"), c.tercoConstitucional());
        assertEquals(new BigDecimal("368.60"), c.inss().valor());
        assertEquals(new BigDecimal("0.00"), c.irrf().valor());
        assertEquals(new BigDecimal("3631.40"), c.totalLiquido());
    }

    @Test
    void feriasComAbonoVende10Dias() {
        var c = folha.calcularFerias(funcionario("3000.00", 0, LocalDate.of(2024, 3, 1)), 30, true, hoje);
        assertEquals(20, c.diasGozo());
        assertEquals(10, c.diasAbono());
        assertEquals(new BigDecimal("2000.00"), c.valorFerias());
        assertEquals(new BigDecimal("666.67"), c.tercoConstitucional());
        assertEquals(new BigDecimal("1333.33"), c.valorAbono());
    }

    @Test
    void feriasExigem12Meses() {
        Funcionario novato = funcionario("3000.00", 0, hoje.minusMonths(11));
        assertThrows(RegraNegocioException.class, () -> folha.calcularFerias(novato, 30, false, hoje));
    }

    @Test
    void diasDeFeriasForaDoLimite() {
        Funcionario f = funcionario("3000.00", 0, LocalDate.of(2020, 1, 1));
        assertThrows(ValidacaoException.class, () -> folha.calcularFerias(f, 3, false, hoje));
    }
}
