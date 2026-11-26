package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.service.Sessao;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Conteúdo da janela principal: menu lateral (mesma navegação do frontend original)
 * e área central que troca de tela com {@link CardLayout}.
 * <p>
 * O menu é montado conforme o {@link Sessao#getPerfil() perfil} do usuário logado: as
 * áreas exclusivas do administrador nem sequer são criadas para o funcionário comum, de
 * modo que não há como abri-las. O método {@link #mostrar(String)} confere o acesso de novo.
 * </p>
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class PainelPrincipal extends JPanel {

    private final CardLayout cartas = new CardLayout();
    private final JPanel area = new JPanel(cartas);
    private final Map<String, TelaBase> telas = new LinkedHashMap<>();
    private final List<JButton> itensMenu = new ArrayList<>();
    private final Servicos servicos;
    private final ConexaoFactory conexoes;
    private final Sessao sessao;

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     * @param conexoes fábrica de conexões (exibida no rodapé e nas ferramentas)
     * @param sessao   sessão do usuário autenticado
     */
    public PainelPrincipal(Servicos servicos, ConexaoFactory conexoes, Sessao sessao) {
        super(new BorderLayout());
        this.servicos = servicos;
        this.conexoes = conexoes;
        this.sessao = sessao;
        setBackground(Tema.FUNDO);

        // Todas as áreas possíveis, na ordem do menu; cada uma só é criada se o perfil puder acessá-la.
        Map<String, Supplier<TelaBase>> candidatas = new LinkedHashMap<>();
        candidatas.put("Painel", () -> new TelaPainel(servicos));
        candidatas.put("Pedidos", () -> new TelaPedidos(servicos));
        candidatas.put("Clientes", () -> new TelaClientes(servicos));
        candidatas.put("Produtos", () -> new TelaProdutos(servicos));
        candidatas.put("Financeiro", () -> new TelaFinanceiro(servicos));
        candidatas.put("Funcionários", () -> new TelaFuncionarios(servicos));
        candidatas.put("Usuários", () -> new TelaUsuarios(servicos, sessao));
        candidatas.put("Ferramentas", () -> new TelaFerramentas(servicos, conexoes));

        candidatas.forEach((nome, fabrica) -> {
            if (sessao.podeAcessar(nome)) {
                TelaBase tela = fabrica.get();
                telas.put(nome, tela);
                area.add(tela, nome);
            }
        });
        area.setBackground(Tema.FUNDO);
        add(montarMenu(), BorderLayout.WEST);
        add(area, BorderLayout.CENTER);
    }

    private JPanel montarMenu() {
        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Tema.FUNDO_2);
        menu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Tema.BORDA), Tema.margem(16)));
        menu.setPreferredSize(new Dimension(210, 0));

        JLabel marca = Componentes.rotulo("Gestão Comercial", 17, Tema.TEXTO, true);
        marca.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel versao = Componentes.rotulo("versão Java 2.0", 11, Tema.TEXTO_2, false);
        versao.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(marca);
        menu.add(versao);
        menu.add(Box.createVerticalStrut(24));

        for (String nome : telas.keySet()) {
            JButton item = new JButton(nome);
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            item.setHorizontalAlignment(JButton.LEFT);
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            item.setFocusPainted(false);
            item.setBorderPainted(false);
            item.setContentAreaFilled(true);
            item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            item.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            item.addActionListener(e -> mostrar(nome));
            itensMenu.add(item);
            menu.add(item);
            menu.add(Box.createVerticalStrut(4));
        }
        menu.add(Box.createVerticalGlue());
        menu.add(rodapeUsuario());
        destacar(sessao.getPerfil().telaInicial());
        return menu;
    }

    private JPanel rodapeUsuario() {
        JPanel rodape = new JPanel();
        rodape.setLayout(new BoxLayout(rodape, BoxLayout.Y_AXIS));
        rodape.setOpaque(false);
        rodape.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel titulo = Componentes.rotulo("Conectado como", 11, Tema.TEXTO_2, false);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel nome = Componentes.rotulo("<html><b>" + sessao.getUsuario().getNome() + "</b><br>"
                + sessao.getPerfil().getDescricao() + "</html>", 12, Tema.TEXTO, false);
        nome.setAlignmentX(Component.LEFT_ALIGNMENT);
        rodape.add(titulo);
        rodape.add(nome);
        rodape.add(Box.createVerticalStrut(8));

        JButton trocar = Componentes.botao("Trocar senha");
        trocar.setAlignmentX(Component.LEFT_ALIGNMENT);
        trocar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        trocar.addActionListener(e -> trocarSenha());
        JButton sair = Componentes.botaoPerigo("Sair");
        sair.setAlignmentX(Component.LEFT_ALIGNMENT);
        sair.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        sair.addActionListener(e -> sair());
        rodape.add(trocar);
        rodape.add(Box.createVerticalStrut(4));
        rodape.add(sair);
        return rodape;
    }

    private void trocarSenha() {
        if (DialogoTrocarSenha.abrir(this, servicos.autenticacao(), sessao.getUsuario(), false)) {
            sessao.getUsuario().setSenhaProvisoria(false);
            Mensagens.sucesso(this, "Senha alterada com sucesso.");
        }
    }

    private void sair() {
        if (!Mensagens.confirmar(this, "Deseja sair e voltar à tela de login?")) {
            return;
        }
        Window janela = SwingUtilities.getWindowAncestor(this);
        if (janela instanceof JFrame frame) {
            frame.dispose();
        }
        new TelaLogin(servicos, conexoes).setVisible(true);
    }

    /**
     * Exibe a tela pelo nome e recarrega os seus dados do servidor.
     * Áreas não liberadas ao perfil do usuário são ignoradas.
     *
     * @param nome nome da tela no menu
     */
    public void mostrar(String nome) {
        if (!telas.containsKey(nome) || !sessao.podeAcessar(nome)) {
            return;
        }
        cartas.show(area, nome);
        destacar(nome);
        telas.get(nome).atualizar();
    }

    /**
     * Exibe a tela sem recarregar (usado para pré-visualização).
     *
     * @param nome nome da tela
     * @return a tela exibida, ou {@code null} se a área não estiver disponível
     */
    public TelaBase exibirSemCarregar(String nome) {
        if (!telas.containsKey(nome)) {
            return null;
        }
        cartas.show(area, nome);
        destacar(nome);
        return telas.get(nome);
    }

    private void destacar(String nome) {
        for (JButton item : itensMenu) {
            boolean ativo = item.getText().equals(nome);
            item.setBackground(ativo ? Tema.FUNDO_4 : Tema.FUNDO_2);
            item.setForeground(ativo ? Tema.AZUL : Tema.TEXTO_2);
            item.setFont(Tema.fonte(ativo ? Font.BOLD : Font.PLAIN, 14));
        }
    }
}
