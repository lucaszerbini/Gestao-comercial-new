package br.com.gestaocomercial.view.componentes;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;

/**
 * Abre um conteúdo qualquer em uma janela modal com botão "Fechar".
 * Usado para históricos, demonstrativos de cálculo e visualização de cupom.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class Dialogos {

    private Dialogos() {
    }

    /**
     * Mostra o conteúdo em uma janela modal.
     *
     * @param pai      componente de referência
     * @param titulo   título da janela
     * @param conteudo painel a exibir
     * @param extras   botões adicionais à esquerda do "Fechar" (podem ser nenhum)
     */
    public static void mostrar(Component pai, String titulo, JComponent conteudo, JButton... extras) {
        Window dono = pai == null ? null : SwingUtilities.getWindowAncestor(pai);
        JDialog d = new JDialog(dono, titulo, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(Tema.margem(16));
        raiz.add(conteudo, BorderLayout.CENTER);
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        for (JButton b : extras) {
            botoes.add(b);
        }
        JButton fechar = Componentes.botao("Fechar");
        fechar.addActionListener(e -> d.dispose());
        botoes.add(fechar);
        raiz.add(botoes, BorderLayout.SOUTH);
        d.setContentPane(raiz);
        d.pack();
        d.setLocationRelativeTo(dono);
        d.setVisible(true);
    }
}
