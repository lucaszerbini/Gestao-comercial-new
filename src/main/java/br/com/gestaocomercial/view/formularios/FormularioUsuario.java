package br.com.gestaocomercial.view.formularios;

import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Perfil;
import br.com.gestaocomercial.model.Usuario;
import br.com.gestaocomercial.service.UsuarioService;
import br.com.gestaocomercial.view.componentes.Componentes;

import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.util.ArrayList;
import java.util.List;

/**
 * Cadastro e edição de usuário.
 * <p>
 * Na criação, pede uma senha inicial (que nasce provisória). Na edição, altera nome e
 * perfil; a senha não é tocada aqui — é redefinida pelo botão próprio da tela de usuários.
 * O nome é a chave de acesso (o usuário entra no sistema digitando o próprio nome).
 * </p>
 *
 * @author Silvia Yukie Moriyama
 * @serial exclude
 */
public class FormularioUsuario extends FormularioBase<Usuario> {

    private final UsuarioService servico;
    private final Usuario usuario;
    private final boolean novo;

    private final JTextField nome = Componentes.campo(24, null);
    private final JComboBox<Perfil> perfil = new JComboBox<>(Perfil.values());
    private final JPasswordField senha = new JPasswordField(16);
    private final JPasswordField confirmar = new JPasswordField(16);
    private String senhaInicial;

    /**
     * Monta o formulário.
     *
     * @param servico   serviço de usuários
     * @param existente usuário a editar, ou {@code null} para novo
     */
    public FormularioUsuario(UsuarioService servico, Usuario existente) {
        this.servico = servico;
        this.novo = existente == null;
        this.usuario = existente != null ? existente : new Usuario();

        form.adicionarSecao("Dados de acesso");
        form.adicionar("Nome *", nome);
        form.adicionar("Perfil *", perfil);
        if (novo) {
            form.adicionarSecao("Senha inicial (provisória)");
            form.adicionar("Senha *", senha);
            form.adicionar("Confirmar senha *", confirmar);
        }
        preencher();
    }

    private void preencher() {
        nome.setText(usuario.getNome());
        perfil.setSelectedItem(usuario.getPerfil());
    }

    @Override
    protected Usuario coletar() {
        usuario.setNome(nome.getText());
        usuario.setPerfil((Perfil) perfil.getSelectedItem());
        if (novo) {
            String s = new String(senha.getPassword());
            List<String> erros = new ArrayList<>(Usuario.problemasSenha(s));
            if (!s.equals(new String(confirmar.getPassword()))) {
                erros.add("Confirmar senha: as senhas não conferem.");
            }
            if (!erros.isEmpty()) {
                throw new ValidacaoException(erros);
            }
            senhaInicial = s;
        }
        return usuario;
    }

    @Override
    protected Usuario gravar(Usuario objeto) {
        return novo ? servico.criarAcesso(objeto, senhaInicial) : servico.atualizarDados(objeto);
    }
}
