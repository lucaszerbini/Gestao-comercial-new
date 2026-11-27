package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.dao.UsuarioDao;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Usuario;
import br.com.gestaocomercial.util.SenhaHash;

import java.util.List;

/**
 * Autenticação e troca de senha.
 * <p>
 * É o único ponto que compara a senha digitada com o hash guardado. Mensagens de falha
 * de login são propositalmente genéricas ("usuário ou senha inválidos") para não revelar
 * se um login existe.
 * </p>
 *  
 * @author Silvia Yukie Moriyama
 */
public class AutenticacaoService extends ServicoBase {

    private final UsuarioDao usuarioDao = new UsuarioDao();

    /**
     * Cria o serviço usando a fábrica de conexões informada.
     *
     * @param conexoes fábrica de conexões
     */
    public AutenticacaoService(ConexaoFactory conexoes) {
        super(conexoes);
    }

    /**
     * Autentica um usuário pelo nome e senha.
     *
     * @param nome  nome digitado (usado como chave de acesso, normalizado por {@link Usuario#chaveAcesso(String)})
     * @param senha senha digitada
     * @return usuário autenticado
     * @throws RegraNegocioException se o nome não existir, estiver inativo ou a senha não conferir
     */
    public Usuario autenticar(String nome, String senha) {
        String chave = Usuario.chaveAcesso(nome);
        String chaveBusca = chave == null ? "" : chave;
        Usuario usuario = consultar(c -> usuarioDao.buscarPorLogin(c, chaveBusca)).orElse(null);
        if (usuario == null || !SenhaHash.verificar(senha, usuario.getSenhaHash())) {
            throw new RegraNegocioException("Nome ou senha inválidos.");
        }
        return usuario;
    }

    /**
     * Troca a senha do próprio usuário, conferindo a senha atual.
     *
     * @param usuarioId   usuário que está trocando a senha
     * @param senhaAtual  senha atual, para confirmação
     * @param novaSenha   nova senha
     * @return usuário atualizado (já sem a marca de senha provisória)
     * @throws RegraNegocioException se a senha atual não conferir
     * @throws ValidacaoException    se a nova senha não atender à política mínima
     */
    public Usuario trocarSenha(long usuarioId, String senhaAtual, String novaSenha) {
        List<String> problemas = Usuario.problemasSenha(novaSenha);
        if (!problemas.isEmpty()) {
            throw new ValidacaoException(problemas);
        }
        return emTransacao(c -> {
            Usuario usuario = usuarioDao.buscarPorId(c, usuarioId)
                    .orElseThrow(() -> new RegraNegocioException("Usuário não encontrado."));
            if (!SenhaHash.verificar(senhaAtual, usuario.getSenhaHash())) {
                throw new RegraNegocioException("A senha atual está incorreta.");
            }
            usuarioDao.atualizarSenha(c, usuarioId, SenhaHash.gerar(novaSenha), false);
            usuario.setSenhaProvisoria(false);
            return usuario;
        });
    }
}
