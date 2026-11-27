package br.com.gestaocomercial.service;

import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Perfil;
import br.com.gestaocomercial.model.Usuario;
import br.com.gestaocomercial.util.SenhaHash;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Fluxo de autenticação e gerenciamento de usuários contra o MySQL real (banco de teste). */
class AutenticacaoServiceIT {

    private Servicos s;

    @BeforeEach
    void preparar() throws SQLException {
        s = Servicos.criar(BancoDeTeste.conexoes());
        BancoDeTeste.limpar();
        // limpar() não mexe em usuarios (não tem vínculo com pedidos); zeramos aqui para isolar os testes.
        BancoDeTeste.executar("DELETE FROM usuarios");
    }

    private Usuario novoUsuario(String nome, Perfil perfil) {
        Usuario u = new Usuario();
        u.setNome(nome);
        u.setPerfil(perfil);
        return u;
    }

    @Test
    void autenticaComSenhaCorretaERejeitaErrada() {
        Usuario criado = s.usuarios().criarAcesso(novoUsuario("João Silva", Perfil.USUARIO), "senha123");
        assertNotNull(criado.getId());

        Usuario logado = s.autenticacao().autenticar("João Silva", "senha123");
        assertEquals(criado.getId(), logado.getId());
        assertEquals(Perfil.USUARIO, logado.getPerfil());
        assertTrue(logado.isSenhaProvisoria(), "usuário novo nasce com senha provisória");

        // O nome é normalizado: maiúsculas e espaços extras não impedem o acesso.
        assertEquals(criado.getId(), s.autenticacao().autenticar("  JOÃO   SILVA  ", "senha123").getId());

        assertThrows(RegraNegocioException.class, () -> s.autenticacao().autenticar("João Silva", "errada"));
        assertThrows(RegraNegocioException.class, () -> s.autenticacao().autenticar("Não Existe", "senha123"));
    }

    @Test
    void senhaNaoEhGuardadaEmTextoPuro() {
        s.usuarios().criarAcesso(novoUsuario("Maria", Perfil.USUARIO), "segredo123");
        Usuario doBanco = s.usuarios().listar("maria", false).get(0);
        assertNotEquals("segredo123", doBanco.getSenhaHash());
        assertTrue(doBanco.getSenhaHash().contains(":"), "hash no formato iteracoes:salt:hash");
        assertTrue(SenhaHash.verificar("segredo123", doBanco.getSenhaHash()));
    }

    @Test
    void perfilEhPersistidoERecuperado() {
        s.usuarios().criarAcesso(novoUsuario("Dona Chefe", Perfil.ADMIN), "senha123");
        assertTrue(s.autenticacao().autenticar("Dona Chefe", "senha123").isAdmin());
    }

    @Test
    void trocaDeSenhaLimpaAMarcaProvisoria() {
        Usuario criado = s.usuarios().criarAcesso(novoUsuario("Caixa Um", Perfil.USUARIO), "senha123");

        Usuario trocado = s.autenticacao().trocarSenha(criado.getId(), "senha123", "novaSenha1");
        assertFalse(trocado.isSenhaProvisoria());

        assertThrows(RegraNegocioException.class, () -> s.autenticacao().autenticar("Caixa Um", "senha123"));
        Usuario logado = s.autenticacao().autenticar("Caixa Um", "novaSenha1");
        assertFalse(logado.isSenhaProvisoria(), "após a troca, deixa de ser provisória");
    }

    @Test
    void trocaDeSenhaConfereSenhaAtualEPolitica() {
        Usuario criado = s.usuarios().criarAcesso(novoUsuario("Operador Dois", Perfil.USUARIO), "senha123");
        assertThrows(RegraNegocioException.class,
                () -> s.autenticacao().trocarSenha(criado.getId(), "errada", "novaSenha1"));
        assertThrows(ValidacaoException.class,
                () -> s.autenticacao().trocarSenha(criado.getId(), "senha123", "123"));
    }

    @Test
    void redefinicaoPeloAdminVoltaASerProvisoria() {
        Usuario criado = s.usuarios().criarAcesso(novoUsuario("Func Teste", Perfil.USUARIO), "senha123");
        s.autenticacao().trocarSenha(criado.getId(), "senha123", "definitiva1");
        assertFalse(s.autenticacao().autenticar("Func Teste", "definitiva1").isSenhaProvisoria());

        s.usuarios().redefinirSenha(criado.getId(), "resetada1");
        Usuario logado = s.autenticacao().autenticar("Func Teste", "resetada1");
        assertTrue(logado.isSenhaProvisoria(), "senha redefinida pelo admin volta a ser provisória");
    }

    @Test
    void nomeDuplicadoEhBarrado() {
        s.usuarios().criarAcesso(novoUsuario("Nome Repetido", Perfil.USUARIO), "senha123");
        RegraNegocioException e = assertThrows(RegraNegocioException.class,
                () -> s.usuarios().criarAcesso(novoUsuario("nome repetido", Perfil.ADMIN), "senha123"));
        assertEquals("Já existe um usuário com esse nome.", e.getMessage());
    }

    @Test
    void usuarioInativoNaoConsegueEntrar() {
        Usuario criado = s.usuarios().criarAcesso(novoUsuario("Demitido Silva", Perfil.USUARIO), "senha123");
        s.usuarios().inativar(criado.getId());
        assertThrows(RegraNegocioException.class, () -> s.autenticacao().autenticar("Demitido Silva", "senha123"));
        assertEquals(0, s.usuarios().listar("", false).size());
        assertEquals(1, s.usuarios().listar("", true).size());
    }

    @Test
    void edicaoAlteraNomeEPerfilSemTocarNaSenha() {
        Usuario criado = s.usuarios().criarAcesso(novoUsuario("Nome Antigo", Perfil.USUARIO), "senha123");
        criado.setNome("Nome Novo");
        criado.setPerfil(Perfil.ADMIN);
        s.usuarios().atualizarDados(criado);

        Usuario logado = s.autenticacao().autenticar("Nome Novo", "senha123");
        assertEquals("Nome Novo", logado.getNome());
        assertTrue(logado.isAdmin());
        assertThrows(RegraNegocioException.class, () -> s.autenticacao().autenticar("Nome Antigo", "senha123"));
    }
}
