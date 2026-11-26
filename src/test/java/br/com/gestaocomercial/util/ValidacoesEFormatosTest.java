package br.com.gestaocomercial.util;

import br.com.gestaocomercial.exception.ValidacaoException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidacoesEFormatosTest {

    @Test
    void cpf() {
        assertTrue(Validacoes.cpfValido("529.982.247-25"));
        assertFalse(Validacoes.cpfValido("529.982.247-24"));
        assertFalse(Validacoes.cpfValido("111.111.111-11"));
    }

    @Test
    void cnpj() {
        assertTrue(Validacoes.cnpjValido("11.222.333/0001-81"));
        assertFalse(Validacoes.cnpjValido("11.222.333/0001-80"));
    }

    @Test
    void formatacaoDeDocumento() {
        assertEquals("529.982.247-25", Validacoes.formatarDocumento("52998224725"));
        assertEquals("11.222.333/0001-81", Validacoes.formatarDocumento("11222333000181"));
    }

    @Test
    void decimalNoPadraoBrasileiro() {
        assertEquals(new BigDecimal("1234.56"), Formatos.decimal("1.234,56", "x"));
        assertEquals(new BigDecimal("1234.56"), Formatos.decimal("1234.56", "x"));
        assertEquals(new BigDecimal("10.00"), Formatos.decimal("R$ 10,00", "x"));
        assertThrows(ValidacaoException.class, () -> Formatos.decimal("abc", "x"));
    }

    @Test
    void dataEstrita() {
        assertEquals(LocalDate.of(2026, 2, 28), Formatos.data("28/02/2026", "x"));
        assertThrows(ValidacaoException.class, () -> Formatos.data("31/02/2026", "x"));
    }
}
