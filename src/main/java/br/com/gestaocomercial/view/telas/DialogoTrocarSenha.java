package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Usuario;
import br.com.gestaocomercial.service.AutenticacaoService;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.PainelFormulario;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Janela modal para trocar a senha do usuário logado.
 * <p>
 * Usada tanto na troca voluntária (a partir do menu) quanto na troca obrigatória do primeiro
 * acesso. No modo obrigatório o cancelamento é sinalizado como "não trocada", e quem chamou
 * (a tela de login) não deixa o usuário prosseguir.
 * </p>
 *
 * @author Silvia Yukie Moriyama
 * @serial exclude
 */
public final class DialogoTrocarSenha {

    private final AutenticacaoService servico;
    private final Usuario usuario;
    private final JPasswordField atual = new JPasswordField(16);
    private final JPasswordField nova = new JPasswordField(16);
    private final JPasswordField confirmar = new JPasswordField(16);
    private boolean trocada;
    private JDialog dialogo;

    private DialogoTrocarSenha(AutenticacaoService servico, Usuario usuario) {
        this.servico = servico;
        this.usuario = usuario;
    }

    /**
     * Abre a janela e espera o usuário trocar a senha ou cancelar.
     *
     * @param pai         componente de referência
     * @param servico     serviço de autenticação
     * @param usuario     usuário logado
     * @param obrigatorio {@code true} para o primeiro acesso (senha provisória)
     * @return {@code true} se a senha foi trocada com sucesso
     */
    public static boolean abrir(Component pai, AutenticacaoService servico, Usuario usuario, boolean obrigatorio) {
        return new DialogoTrocarSenha(servico, usuario).exibir(pai, obrigatorio);
    }

    private boolean exibir(Component pai, boolean obrigatorio) {
        Window dono = pai == null ? null : SwingUtilities.getWindowAncestor(pai);
        dialogo = new JDialog(dono, "Trocar senha", Dialog.ModalityType.APPLICATION_MODAL);

        PainelFormulario form = new PainelFormulario();
        form.adicionar("Senha atual *", atual);
        form.adicionar("Nova senha *", nova);
        form.adicionar("Confirmar senha *", confirmar);

        JPanel raiz = new JPanel(new BorderLayout(0, 14));
        raiz.setBorder(Tema.margem(20));
        if (obrigatorio) {
            raiz.add(Componentes.rotulo("<html>Este é o seu primeiro acesso (ou a senha foi redefinida)."
                    + "<br>Defina uma nova senha para continuar.</html>", 12, Tema.TEXTO, false), BorderLayout.NORTH);
        }
        raiz.add(form, BorderLayout.CENTER);

        JButton salvar = Componentes.botaoPrimario("Salvar");
        JButton cancelar = Componentes.botao("Cancelar");
        salvar.addActionListener(e -> salvar());
        cancelar.addActionListener(e -> dialogo.dispose());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(cancelar);
        botoes.add(salvar);
        raiz.add(botoes, BorderLayout.SOUTH);

        dialogo.setContentPane(raiz);
        dialogo.getRootPane().setDefaultButton(salvar);
        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogo.pack();
        dialogo.setMinimumSize(dialogo.getSize());
        dialogo.setLocationRelativeTo(dono);
        dialogo.setVisible(true);
        return trocada;
    }

    private void salvar() {
        String novaSenha = new String(nova.getPassword());
        String confirmacao = new String(confirmar.getPassword());
        List<String> erros = new ArrayList<>(Usuario.problemasSenha(novaSenha));
        if (!novaSenha.equals(confirmacao)) {
            erros.add("Confirmar senha: as senhas não conferem.");
        }
        if (!erros.isEmpty()) {
            Mensagens.erro(dialogo, new ValidacaoException(erros));
            return;
        }
        try {
            servico.trocarSenha(usuario.getId(), new String(atual.getPassword()), novaSenha);
            usuario.setSenhaProvisoria(false);
            trocada = true;
            dialogo.dispose();
        } catch (RuntimeException e) {
            Mensagens.erro(dialogo, e);
        }
    }
}
