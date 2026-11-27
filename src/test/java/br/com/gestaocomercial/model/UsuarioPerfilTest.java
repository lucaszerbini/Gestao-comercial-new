package br.com.gestaocomercial.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioPerfilTest {

    @Test
    void adminAcessaTudo() {
        assertTrue(Perfil.ADMIN.podeAcessar("Painel"));
        assertTrue(Perfil.ADMIN.podeAcessar("Financeiro"));
        assertTrue(Perfil.ADMIN.podeAcessar("Funcionários"));
        assertTrue(Perfil.ADMIN.podeAcessar("Usuários"));
        assertTrue(Perfil.ADMIN.podeAcessar("Ferramentas"));
        assertTrue(Perfil.ADMIN.podeAcessar("Clientes"));
    }

    @Test
    void usuarioComumSoAcessaOperacao() {
        assertTrue(Perfil.USUARIO.podeAcessar("Clientes"));
        assertTrue(Perfil.USUARIO.podeAcessar("Pedidos"));
        assertTrue(Perfil.USUARIO.podeAcessar("Produtos"));
        assertFalse(Perfil.USUARIO.podeAcessar("Painel"));
        assertFalse(Perfil.USUARIO.podeAcessar("Financeiro"));
        assertFalse(Perfil.USUARIO.podeAcessar("Funcionários"));
        assertFalse(Perfil.USUARIO.podeAcessar("Usuários"));
        assertFalse(Perfil.USUARIO.podeAcessar("Ferramentas"));
    }

    @Test
    void telaInicialPorPerfil() {
        assertEquals("Painel", Perfil.ADMIN.telaInicial());
        assertEquals("Pedidos", Perfil.USUARIO.telaInicial());
    }

    @Test
    void codigoDoBanco() {
        assertEquals(Perfil.ADMIN, Perfil.deCodigo("ADMIN"));
        assertEquals(Perfil.USUARIO, Perfil.deCodigo("USUARIO"));
    }

    @Test
    void validacaoDoUsuario() {
        Usuario u = new Usuario();
        u.setNome("Maria Souza");
        u.setPerfil(Perfil.USUARIO);
        assertTrue(u.validar().isEmpty());

        Usuario invalido = new Usuario();
        invalido.setNome("A");
        assertFalse(invalido.validar().isEmpty());
    }

    @Test
    void loginDerivadoDoNomeEmMinusculas() {
        Usuario u = new Usuario();
        u.setNome("  JoAO   Silva  ");
        assertEquals("joao silva", u.getLogin());
        assertEquals("joao silva", Usuario.chaveAcesso("JOAO Silva"));
    }

    @Test
    void senhaCurtaEhRejeitada() {
        assertFalse(Usuario.problemasSenha("123").isEmpty());
        assertTrue(Usuario.problemasSenha("123456").isEmpty());
    }
}
