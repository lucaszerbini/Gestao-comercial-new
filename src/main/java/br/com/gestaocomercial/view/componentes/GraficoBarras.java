package br.com.gestaocomercial.view.componentes;

import br.com.gestaocomercial.util.Formatos;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Gráfico de barras agrupadas desenhado com Java2D (sem biblioteca externa).
 * Usado no painel: receitas × despesas por dia e pedidos por status.
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class GraficoBarras extends JComponent {

    /**
     * Uma série de valores (ex.: receitas), com a sua cor.
     *
     * @param nome    nome exibido na legenda
     * @param cor     cor das barras
     * @param valores um valor por categoria
     */
    public record Serie(String nome, Color cor, List<BigDecimal> valores) {
    }

    private final String titulo;
    private final boolean monetario;
    private List<String> categorias = new ArrayList<>();
    private List<Serie> series = new ArrayList<>();

    /**
     * Cria uma nova instância.
     *
     * @param titulo    título exibido no topo
     * @param monetario {@code true} para formatar o eixo em R$
     */
    public GraficoBarras(String titulo, boolean monetario) {
        this.titulo = titulo;
        this.monetario = monetario;
        setPreferredSize(new Dimension(420, 240));
    }

    /**
     * Define os dados do gráfico e o redesenha.
     *
     * @param categorias rótulos do eixo horizontal
     * @param series     séries de valores
     */
    public void setDados(List<String> categorias, List<Serie> series) {
        this.categorias = List.copyOf(categorias);
        this.series = List.copyOf(series);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Tema.FUNDO_2);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);

        g2.setFont(Tema.fonte(Font.BOLD, 13));
        g2.setColor(Tema.TEXTO);
        g2.drawString(titulo, 16, 24);
        desenharLegenda(g2);

        int esq = 70;
        int dir = getWidth() - 16;
        int topo = 44;
        int base = getHeight() - 30;
        g2.setFont(Tema.fonte(Font.PLAIN, 10));
        FontMetrics fm = g2.getFontMetrics();

        BigDecimal maximo = series.stream().flatMap(s -> s.valores().stream())
                .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        if (categorias.isEmpty() || maximo.signum() == 0) {
            g2.setColor(Tema.TEXTO_2);
            String vazio = "Sem dados no período";
            g2.drawString(vazio, (getWidth() - fm.stringWidth(vazio)) / 2, (topo + base) / 2);
            g2.dispose();
            return;
        }
        double max = monetario ? maximo.doubleValue() : Math.max(4, Math.ceil(maximo.doubleValue() / 4.0) * 4);
        for (int i = 0; i <= 4; i++) {
            int y = base - (base - topo) * i / 4;
            g2.setColor(Tema.BORDA);
            g2.drawLine(esq, y, dir, y);
            g2.setColor(Tema.TEXTO_2);
            String rotulo = monetario ? Formatos.moeda(BigDecimal.valueOf(max * i / 4))
                    : String.valueOf(Math.round(max * i / 4));
            g2.drawString(rotulo, esq - 6 - fm.stringWidth(rotulo), y + 4);
        }

        int n = categorias.size();
        double larguraGrupo = (dir - esq) / (double) n;
        double larguraBarra = Math.max(2, Math.min(28, larguraGrupo * 0.7 / Math.max(1, series.size())));
        int passoRotulo = Math.max(1, (int) Math.ceil(n / ((dir - esq) / 40.0)));
        for (int c = 0; c < n; c++) {
            double x0 = esq + c * larguraGrupo + (larguraGrupo - larguraBarra * series.size()) / 2;
            for (int s = 0; s < series.size(); s++) {
                double v = series.get(s).valores().get(c).doubleValue();
                int h = (int) Math.round((base - topo) * v / max);
                g2.setColor(series.get(s).cor());
                g2.fillRoundRect((int) (x0 + s * larguraBarra), base - h, (int) Math.max(1, larguraBarra - 2), h, 4, 4);
            }
            if (c % passoRotulo == 0) {
                g2.setColor(Tema.TEXTO_2);
                String r = categorias.get(c);
                g2.drawString(r, (int) (esq + c * larguraGrupo + (larguraGrupo - fm.stringWidth(r)) / 2), base + 16);
            }
        }
        g2.dispose();
    }

    private void desenharLegenda(Graphics2D g2) {
        if (series.size() < 2) {
            return;
        }
        g2.setFont(Tema.fonte(Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();
        int x = getWidth() - 16;
        for (int i = series.size() - 1; i >= 0; i--) {
            Serie s = series.get(i);
            x -= fm.stringWidth(s.nome());
            g2.setColor(Tema.TEXTO_2);
            g2.drawString(s.nome(), x, 24);
            x -= 14;
            g2.setColor(s.cor());
            g2.fillRoundRect(x, 15, 10, 10, 3, 3);
            x -= 14;
        }
    }
}
