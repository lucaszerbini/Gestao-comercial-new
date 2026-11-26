package br.com.gestaocomercial.view.componentes;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Cartão do painel com um indicador (ex.: receitas do mês) e uma faixa colorida
 * à esquerda que identifica o tipo de informação.
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class CartaoIndicador extends JPanel {

    private final JLabel valor;
    private final JLabel detalhe;
    private final Color destaque;

    /**
     * Cria uma nova instância.
     *
     * @param titulo   nome do indicador
     * @param destaque cor da faixa e do valor
     */
    public CartaoIndicador(String titulo, Color destaque) {
        this.destaque = destaque;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Tema.FUNDO_2);
        setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 16));
        add(Componentes.rotulo(titulo, 12, Tema.TEXTO_2, false));
        valor = Componentes.rotulo("—", 22, destaque, true);
        detalhe = Componentes.rotulo(" ", 11, Tema.TEXTO_2, false);
        add(valor);
        add(detalhe);
    }

    /**
     * Atualiza o valor exibido no cartão.
     *
     * @param texto   valor principal
     * @param legenda texto auxiliar abaixo do valor
     */
    public void atualizar(String texto, String legenda) {
        valor.setText(texto);
        detalhe.setText(legenda == null || legenda.isEmpty() ? " " : legenda);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
        g2.setColor(destaque);
        g2.fillRoundRect(0, 10, 4, getHeight() - 20, 4, 4);
        g2.dispose();
    }
}
