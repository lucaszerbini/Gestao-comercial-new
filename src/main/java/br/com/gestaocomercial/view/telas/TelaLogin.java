package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.model.Usuario;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.service.Sessao;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;

/**
 * Tela de login: primeira janela exibida ao abrir o sistema.
 * <p>
 * Autentica pelo {@link br.com.gestaocomercial.service.AutenticacaoService}. Em caso de sucesso,
 * abre uma {@link Sessao} e a janela principal. Se a senha do usuário estiver marcada como
 * provisória (primeiro acesso ou após redefinição pelo administrador), exige a troca da senha
 * antes de prosseguir.
 * </p>
 *
 * @author Silvia Yukie Moriyama
 * @serial exclude
 */
public class TelaLogin extends JFrame {

    private final Servicos servicos;
    private final ConexaoFactory conexoes;
    private final JTextField nome = Componentes.campo(18, "seu nome");
    private final JPasswordField senha = new JPasswordField(18);

    /**
     * Monta a tela de login.
     *
     * @param servicos serviços do sistema
     * @param conexoes fábrica de conexões (exibe o servidor e é repassada à janela principal)
     */
    public TelaLogin(Servicos servicos, ConexaoFactory conexoes) {
        super("Gestão Comercial — Entrar");
        this.servicos = servicos;
        this.conexoes = conexoes;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(montar());
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
        nome.requestFocusInWindow();
    }

    private JPanel montar() {
        JPanel fundo = new JPanel(new FlowLayout(FlowLayout.CENTER));
        fundo.setBackground(Tema.FUNDO);
        fundo.setBorder(Tema.margem(40));

        JPanel cartao = new JPanel();
        cartao.setLayout(new BoxLayout(cartao, BoxLayout.Y_AXIS));
        cartao.setBackground(Tema.FUNDO_2);
        cartao.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.BORDA), Tema.margem(28)));

        JLabel marca = Componentes.rotulo("Gestão Comercial", 22, Tema.TEXTO, true);
        marca.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub = Componentes.rotulo("Entre com o seu nome e senha", 13, Tema.TEXTO_2, false);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        cartao.add(marca);
        cartao.add(sub);
        cartao.add(Box.createVerticalStrut(20));

        cartao.add(rotuloCampo("Nome"));
        cartao.add(dimensionar(nome));
        cartao.add(Box.createVerticalStrut(12));
        cartao.add(rotuloCampo("Senha"));
        cartao.add(dimensionar(senha));
        cartao.add(Box.createVerticalStrut(20));

        JButton entrar = Componentes.botaoPrimario("Entrar");
        entrar.setAlignmentX(Component.LEFT_ALIGNMENT);
        entrar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        entrar.addActionListener(e -> entrar());
        cartao.add(entrar);

        cartao.add(Box.createVerticalStrut(14));
        JLabel servidor = Componentes.rotulo("Servidor: " + conexoes.getConfiguracao().getHost(), 11, Tema.TEXTO_2, false);
        servidor.setAlignmentX(Component.LEFT_ALIGNMENT);
        cartao.add(servidor);

        senha.addActionListener(e -> entrar());
        getRootPane().setDefaultButton(entrar);

        fundo.add(cartao);
        return fundo;
    }

    private JLabel rotuloCampo(String texto) {
        JLabel l = Componentes.rotulo(texto, 12, Tema.TEXTO_2, false);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JComponent dimensionar(JComponent campo) {
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        campo.setPreferredSize(new Dimension(280, 34));
        return campo;
    }

    private void entrar() {
        try {
            Usuario usuario = servicos.autenticacao().autenticar(nome.getText(), new String(senha.getPassword()));
            Sessao sessao = new Sessao(usuario);
            if (usuario.isSenhaProvisoria()
                    && !DialogoTrocarSenha.abrir(this, servicos.autenticacao(), usuario, true)) {
                senha.setText("");
                return;
            }
            usuario.setSenhaProvisoria(false);
            abrirJanelaPrincipal(sessao);
        } catch (RuntimeException e) {
            senha.setText("");
            Mensagens.erro(this, e);
        }
    }

    private void abrirJanelaPrincipal(Sessao sessao) {
        new JanelaPrincipal(servicos, conexoes, sessao).setVisible(true);
        dispose();
    }
}
