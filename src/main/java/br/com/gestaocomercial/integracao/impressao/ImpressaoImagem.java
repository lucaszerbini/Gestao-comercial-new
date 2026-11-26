package br.com.gestaocomercial.integracao.impressao;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

/**
 * Imprime uma imagem (ex.: etiqueta de código de barras) no canto superior da página,
 * em escala 1:1 com a resolução de impressão (72 pontos por polegada), sem distorcer.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class ImpressaoImagem implements Printable {

    private final BufferedImage imagem;

    /**
     * Cria uma nova instância.
     *
     * @param imagem imagem a imprimir
     */
    public ImpressaoImagem(BufferedImage imagem) {
        this.imagem = imagem;
    }

    /**
     * Retorna {@code true} se foi enviado; {@code false} se o usuário cancelou.
     *
     * @param nomeTrabalho nome na fila de impressão
     * @return {@code true} se foi enviado; {@code false} se o usuário cancelou
     * @throws PrinterException erro de impressão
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
        if (pagina > 0) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g2 = (Graphics2D) g;
        double escala = Math.min(1.0, formato.getImageableWidth() / imagem.getWidth());
        g2.translate(formato.getImageableX(), formato.getImageableY());
        g2.scale(escala, escala);
        g2.drawImage(imagem, 0, 0, null);
        return PAGE_EXISTS;
    }
}
