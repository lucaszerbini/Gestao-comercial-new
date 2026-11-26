package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.service.Sessao;

import javax.swing.JFrame;
import java.awt.Dimension;

/**
 * Janela principal do sistema, aberta após o login.
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class JanelaPrincipal extends JFrame {

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     * @param conexoes fábrica de conexões
     * @param sessao   sessão do usuário autenticado (define quais áreas aparecem)
     */
    public JanelaPrincipal(Servicos servicos, ConexaoFactory conexoes, Sessao sessao) {
        super("Gestão Comercial — " + conexoes.getConfiguracao().getHost()
                + "  |  " + sessao.getUsuario().getNome() + " (" + sessao.getPerfil().getDescricao() + ")");
        PainelPrincipal painel = new PainelPrincipal(servicos, conexoes, sessao);
        setContentPane(painel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1200, 700));
        setSize(1280, 800);
        setLocationRelativeTo(null);
        painel.mostrar(sessao.getPerfil().telaInicial());
    }
}
