package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.dao.UsuarioDao;
import br.com.gestaocomercial.exception.RegistroNaoEncontradoException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Usuario;
import br.com.gestaocomercial.util.SenhaHash;

import java.util.List;

/**
 * Gerenciamento de usuários (área exclusiva do administrador): criar acessos, editar
 * dados, inativar e redefinir senha.
 * <p>
 * A autorização — garantir que só o administrador chame estes métodos — é feita na
 * interface, que só exibe a tela de usuários ao perfil {@code ADMIN}. Este serviço
 * cuida das regras de negócio e da persistência.
 * </p>
 *  
 * @author Silvia Yukie Moriyama
 */
public class UsuarioService extends ServicoBase {

    private final UsuarioDao usuarioDao = new UsuarioDao();

    /**
     * Cria o serviço usando a fábrica de conexões informada.
     *
     * @param conexoes fábrica de conexões
     */
    public UsuarioService(ConexaoFactory conexoes) {
        super(conexoes);
    }

    /**
     * Retorna usuários encontrados.
     *
     * @param busca           nome ou login
     * @param incluirInativos incluir inativados
     * @return usuários encontrados
     */
    public List<Usuario> listar(String busca, boolean incluirInativos) {
        return consultar(c -> usuarioDao.listar(c, busca, incluirInativos));
    }

    /**
     * Cria um novo acesso. O usuário nasce com senha provisória, obrigando a troca no primeiro login.
     *
     * @param usuario      dados do usuário (nome, login, perfil)
     * @param senhaInicial senha inicial em texto puro
     * @return usuário criado
     * @throws ValidacaoException se os dados ou a senha forem inválidos
     */
    public Usuario criarAcesso(Usuario usuario, String senhaInicial) {
        usuario.validarOuLancar();
        List<String> problemas = Usuario.problemasSenha(senhaInicial);
        if (!problemas.isEmpty()) {
            throw new ValidacaoException(problemas);
        }
        usuario.setSenhaHash(SenhaHash.gerar(senhaInicial));
        usuario.setSenhaProvisoria(true);
        return emTransacao(c -> usuarioDao.inserir(c, usuario));
    }

    /**
     * Atualiza os dados de um usuário (nome, login, perfil). Não altera a senha.
     *
     * @param usuario usuário existente com os dados alterados
     * @return usuário atualizado
     * @throws RegistroNaoEncontradoException se o usuário não existir ou estiver inativo
     */
    public Usuario atualizarDados(Usuario usuario) {
        usuario.validarOuLancar();
        return emTransacao(c -> {
            if (!usuarioDao.atualizar(c, usuario)) {
                throw new RegistroNaoEncontradoException("Usuário", usuario.getId());
            }
            return usuario;
        });
    }

    /**
     * Redefine a senha de um usuário (ação do administrador). A nova senha fica provisória,
     * obrigando o usuário a trocá-la no próximo acesso.
     *
     * @param id        usuário
     * @param novaSenha nova senha em texto puro
     * @throws ValidacaoException             se a senha não atender à política mínima
     * @throws RegistroNaoEncontradoException se o usuário não existir ou estiver inativo
     */
    public void redefinirSenha(long id, String novaSenha) {
        List<String> problemas = Usuario.problemasSenha(novaSenha);
        if (!problemas.isEmpty()) {
            throw new ValidacaoException(problemas);
        }
        emTransacao(c -> {
            if (!usuarioDao.atualizarSenha(c, id, SenhaHash.gerar(novaSenha), true)) {
                throw new RegistroNaoEncontradoException("Usuário", id);
            }
            return null;
        });
    }

    /**
     * Inativa um usuário (soft-delete): ele deixa de conseguir entrar, mas o registro é preservado.
     *
     * @param id usuário
     * @throws RegistroNaoEncontradoException se o usuário não existir ou já estiver inativo
     */
    public void inativar(long id) {
        emTransacao(c -> {
            if (!usuarioDao.inativar(c, id)) {
                throw new RegistroNaoEncontradoException("Usuário", id);
            }
            return null;
        });
    }
}
