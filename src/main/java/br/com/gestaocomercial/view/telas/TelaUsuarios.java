package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.model.Usuario;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.service.Sessao;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Coluna.Formato;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;
import br.com.gestaocomercial.view.formularios.FormularioUsuario;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.util.List;
import java.util.Objects;

/**
 * Gerenciamento de usuários — área exclusiva do administrador.
 * <p>
 * Permite criar acessos, editar nome/perfil, inativar e redefinir a senha. A redefinição e
 * a criação deixam a senha provisória, obrigando o usuário a trocá-la no próximo acesso.
 * </p>
 *
 * @author Silvia Yukie Moriyama
 * @serial exclude
 */
public class TelaUsuarios extends TelaCrudBase<Usuario> {

    private final Sessao sessao;

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     * @param sessao   sessão do usuário logado (impede, por exemplo, inativar a si mesmo)
     */
    public TelaUsuarios(Servicos servicos, Sessao sessao) {
        super(servicos, "Usuários", "Controle de acesso ao sistema");
        this.sessao = sessao;
        tabela.setCorDaLinha(u -> u.isAtivo() ? null : Tema.TEXTO_2);
    }

    @Override
    protected List<Coluna<Usuario>> colunas() {
        return List.of(
                Coluna.de("Nº", Formato.NUMERO, Usuario::getId, 50),
                Coluna.texto("Nome", Usuario::getNome),
                Coluna.de("Perfil", Formato.TEXTO, u -> u.getPerfil().getDescricao(), 130),
                Coluna.de("Situação", Formato.TEXTO, u -> u.isAtivo() ? "Ativo" : "Inativo", 90));
    }

    @Override
    protected List<Usuario> carregar(String texto, boolean incluirInativos) {
        return servicos.usuarios().listar(texto, incluirInativos);
    }

    @Override
    protected void novo() {
        new FormularioUsuario(servicos.usuarios(), null).exibir(this, "Novo usuário").ifPresent(u -> {
            Mensagens.sucesso(this, "Usuário criado: " + u.getNome()
                    + "\nA senha informada é provisória: ele deverá trocá-la no primeiro acesso.");
            atualizar();
        });
    }

    @Override
    protected void editar(Usuario item) {
        if (!item.isAtivo()) {
            Mensagens.aviso(this, "Usuário inativo não pode ser editado.");
            return;
        }
        new FormularioUsuario(servicos.usuarios(), item).exibir(this, "Editar usuário #" + item.getId())
                .ifPresent(u -> atualizar());
    }

    @Override
    protected void excluir(Usuario item) {
        if (ehUsuarioLogado(item)) {
            Mensagens.aviso(this, "Você não pode inativar o seu próprio usuário.");
            return;
        }
        if (Mensagens.confirmar(this, "Inativar o usuário " + item.getNome()
                + "?\nEle deixará de conseguir entrar no sistema.")) {
            Tarefa.executar(this, () -> {
                servicos.usuarios().inativar(item.getId());
                return null;
            }, r -> atualizar());
        }
    }

    @Override
    protected void botoesExtras(JPanel painel) {
        JButton redefinir = Componentes.botao("Redefinir senha");
        redefinir.addActionListener(e -> comSelecionado(this::redefinirSenha));
        painel.add(redefinir);
    }

    private void redefinirSenha(Usuario item) {
        if (!item.isAtivo()) {
            Mensagens.aviso(this, "Usuário inativo não pode ter a senha redefinida.");
            return;
        }
        JPasswordField campo = new JPasswordField(16);
        JPanel painel = new JPanel(new BorderLayout(0, 8));
        painel.add(Componentes.rotulo("Nova senha provisória para " + item.getNome() + ":",
                12, Tema.TEXTO, false), BorderLayout.NORTH);
        painel.add(campo, BorderLayout.CENTER);
        int opcao = JOptionPane.showConfirmDialog(this, painel, "Redefinir senha",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opcao != JOptionPane.OK_OPTION) {
            return;
        }
        String nova = new String(campo.getPassword());
        Tarefa.executar(this, () -> {
            servicos.usuarios().redefinirSenha(item.getId(), nova);
            return null;
        }, r -> Mensagens.sucesso(this, "Senha redefinida. O usuário deverá trocá-la no próximo acesso."));
    }

    private boolean ehUsuarioLogado(Usuario item) {
        return Objects.equals(item.getId(), sessao.getUsuario().getId());
    }
}
