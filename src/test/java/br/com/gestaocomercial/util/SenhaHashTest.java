package br.com.gestaocomercial.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SenhaHashTest {

    @Test
    void senhaConfereComProprioHash() {
        String hash = SenhaHash.gerar("segredo123");
        assertTrue(SenhaHash.verificar("segredo123", hash));
    }

    @Test
    void senhaErradaNaoConfere() {
        String hash = SenhaHash.gerar("segredo123");
        assertFalse(SenhaHash.verificar("segredo124", hash));
        assertFalse(SenhaHash.verificar("", hash));
    }

    @Test
    void saltAleatorioGeraHashesDiferentesParaMesmaSenha() {
        String a = SenhaHash.gerar("mesmaSenha");
        String b = SenhaHash.gerar("mesmaSenha");
        assertNotEquals(a, b);
        // Ambos continuam válidos, mesmo sendo valores diferentes.
        assertTrue(SenhaHash.verificar("mesmaSenha", a));
        assertTrue(SenhaHash.verificar("mesmaSenha", b));
    }

    @Test
    void valorInvalidoNaoQuebra() {
        assertFalse(SenhaHash.verificar("qualquer", null));
        assertFalse(SenhaHash.verificar("qualquer", "sem-formato"));
        assertFalse(SenhaHash.verificar("qualquer", "1:2"));
    }

    @Test
    void formatoDoHashTemTresPartes() {
        String[] partes = SenhaHash.gerar("x").split(":");
        assertTrue(partes.length == 3);
    }
}
