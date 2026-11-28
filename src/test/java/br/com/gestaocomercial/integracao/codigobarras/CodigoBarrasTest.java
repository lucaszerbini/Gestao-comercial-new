package br.com.gestaocomercial.integracao.codigobarras;

import br.com.gestaocomercial.exception.ValidacaoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Os EAN-13 gerados por esta classe foram decodificados com sucesso por um leitor
 * de código de barras de software (OpenCV) durante o desenvolvimento.
 */
class CodigoBarrasTest {

    @Test
    void digitoVerificadorEan13() {
        assertEquals(5, CodigoEan13.calcularDigito("789123456789"));
        assertTrue(CodigoEan13.valido("4006381333931"));
        assertFalse(CodigoEan13.valido("4006381333932"));
    }

    @Test
    void completaDigitoQuandoRecebe12() {
        assertEquals("7891234567895", new CodigoEan13("789123456789").getConteudo());
    }

    @Test
    void rejeitaVerificadorErrado() {
        assertThrows(ValidacaoException.class, () -> new CodigoEan13("7891234567890"));
    }

    @Test
    void codigoInternoUsaPrefixo2() {
        assertEquals("2000000000015", CodigoEan13.paraUsoInterno(1));
        assertTrue(CodigoEan13.valido(CodigoEan13.paraUsoInterno(987654)));
    }

    @Test
    void ean13Tem95Modulos() {
        boolean[] m = new CodigoEan13("7891234567895").codificar();
        assertEquals(95, m.length);
        assertTrue(m[0] && !m[1] && m[2]);
        assertTrue(m[92] && !m[93] && m[94]);
    }

    @Test
    void code128ConjuntoBComVerificacao() {
        CodigoCode128 c = new CodigoCode128("PJJ123C");
        int[] s = c.simbolos();
        assertEquals(104, s[0]);
        assertEquals(55, s[s.length - 2]);
        assertEquals(106, s[s.length - 1]);
        assertEquals((s.length - 1) * 11 + 13, c.codificar().length);
    }

    @Test
    void code128UsaConjuntoCParaDigitosPares() {
        int[] s = new CodigoCode128("123456").simbolos();
        assertEquals(105, s[0]);
        assertEquals(12, s[1]);
        assertEquals(34, s[2]);
        assertEquals(56, s[3]);
    }

    @Test
    void code128RejeitaAcentos() {
        assertThrows(ValidacaoException.class, () -> new CodigoCode128("Pão"));
    }
}
