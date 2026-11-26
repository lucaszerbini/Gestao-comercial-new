package br.com.gestaocomercial.integracao.impressao;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.util.List;

/**
 * Imprime linhas de texto em fonte monoespaçada pela API padrão de impressão do Java,
 * usando qualquer impressora instalada no sistema operacional (inclusive impressoras PDF).
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class ImpressaoTexto implements Printable {

    private final List<String> linhas;
    private final Font fonte = new Font(Font.MONOSPACED, Font.PLAIN, 9);

    /**
     * Cria uma nova instância.
     *
     * @param linhas texto a imprimir
     */
    public ImpressaoTexto(List<String> linhas) {
        this.linhas = List.copyOf(linhas);
    }

    /**
     * Abre o diálogo de impressão do sistema e imprime se o usuário confirmar.
     *
     * @param nomeTrabalho nome do trabalho na fila de impressão
     * @return {@code true} se foi enviado para impressão; {@code false} se o usuário cancelou
     * @throws PrinterException se não houver impressora ou ocorrer erro
     */
    public boolean imprimir(String nomeTrabalho) throws PrinterException {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(nomeTrabalho);
        job.setPrintable(this);
        if (!job.printDialog()) {
            return false;
        }
        job.print();
        return true;
    }

    @Override
    public int print(Graphics g, PageFormat formato, int pagina) {
        g.setFont(fonte);
        FontMetrics fm = g.getFontMetrics();
        int alturaLinha = fm.getHeight();
        int linhasPorPagina = Math.max(1, (int) (formato.getImageableHeight() / alturaLinha));
        int primeira = pagina * linhasPorPagina;
        if (primeira >= linhas.size()) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g2 = (Graphics2D) g;
        g2.translate(formato.getImageableX(), formato.getImageableY());
        int y = fm.getAscent();
        for (int i = primeira; i < Math.min(linhas.size(), primeira + linhasPorPagina); i++) {
            g2.drawString(linhas.get(i), 0, y);
            y += alturaLinha;
        }
        return PAGE_EXISTS;
    }
}
