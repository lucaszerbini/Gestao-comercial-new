package br.com.gestaocomercial.service;

import br.com.gestaocomercial.model.Perfil;
import br.com.gestaocomercial.model.Usuario;

/**
 * Guarda o usuário autenticado durante a execução do sistema.
 * <p>
 * É criada pela tela de login quando a autenticação tem sucesso e entregue à janela
 * principal, que a usa para decidir quais áreas exibir. Não é um singleton global:
 * é passada por construtor, no mesmo estilo dos demais serviços do projeto.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class Sessao {

    private Usuario usuario;

    /**
     * Abre uma sessão para o usuário autenticado.
     *
     * @param usuario usuário que fez login (não nulo)
     */
    public Sessao(Usuario usuario) {
        this.usuario = usuario;
    }

    /**
     * Retorna o usuário logado.
     *
     * @return usuário logado
     */
    public Usuario getUsuario() {
        return usuario;
    }

    /**
     * Atualiza os dados do usuário logado (ex.: após trocar a própria senha).
     *
     * @param usuario versão atualizada do usuário logado
     */
    public void atualizarUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    /**
     * Retorna o perfil do usuário logado.
     *
     * @return perfil do usuário logado
     */
    public Perfil getPerfil() {
        return usuario.getPerfil();
    }

    /**
     * Retorna {@code true} se o usuário logado é administrador.
     *
     * @return {@code true} se o usuário logado é administrador
     */
    public boolean isAdmin() {
        return usuario.isAdmin();
    }

    /**
     * Retorna {@code true} se o usuário logado pode abrir a área informada.
     *
     * @param area nome da área (mesmo texto do item do menu principal)
     * @return {@code true} se o usuário logado pode abrir a área
     */
    public boolean podeAcessar(String area) {
        return usuario.getPerfil().podeAcessar(area);
    }
}
