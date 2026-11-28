package br.com.gestaocomercial.integracao.codigobarras;

import br.com.gestaocomercial.exception.ValidacaoException;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Código de barras linear.
 * <p>
 * Esta classe abstrata sabe <em>desenhar</em> qualquer código de barras a partir de uma
 * sequência de módulos (barra/espaço). Cada subclasse sabe apenas <em>codificar</em> o
 * seu formato ({@link CodigoEan13}, {@link CodigoCode128}). No sistema original o SVG
 * era só decorativo e não podia ser lido por leitores; aqui a codificação segue as
 * especificações dos formatos.
 * </p>
 */
public abstract class CodigoBarras {

    /** Margem branca obrigatória antes e depois das barras, em módulos. */
    protected static final int ZONA_SILENCIO = 10;

    private final String conteudo;

    /**
     * Cria uma nova instância.
     *
     * @param conteudo texto já validado pela subclasse
     */
    protected CodigoBarras(String conteudo) {
        this.conteudo = conteudo;
    }

    /**
     * Cria o código no formato desejado.
     *
     * @param formato  formato
     * @param conteudo texto a codificar
     * @return código de barras
     * @throws ValidacaoException se o conteúdo não servir para o formato
     */
    public static CodigoBarras criar(FormatoCodigoBarras formato, String conteudo) {
        if (conteudo == null || conteudo.isBlank()) {
            throw new ValidacaoException("Código: informe o conteúdo a codificar.");
        }
        return switch (formato) {
            case EAN13 -> new CodigoEan13(conteudo.trim());
            case CODE128 -> new CodigoCode128(conteudo.trim());
        };
    }

    /**
     * Retorna nome do formato.
     *
     * @return nome do formato
     */
    public abstract String getFormato();

    /**
     * Converte o conteúdo na sequência de módulos do formato.
     *
     * @return {@code true} = barra preta, {@code false} = espaço
     */
    public abstract boolean[] codificar();

    /**
     * Retorna conteúdo codificado (para EAN-13, com o dígito verificador).
     *
     * @return conteúdo codificado (para EAN-13, com o dígito verificador)
     */
    public String getConteudo() {
        return conteudo;
    }

    /**
     * Desenha o código com o texto legível embaixo.
     *
     * @param larguraModulo largura de cada módulo em pixels (2 ou 3 é legível por leitores)
     * @param alturaBarras  altura das barras em pixels
     * @return imagem pronta para exibir, salvar em PNG ou imprimir
     */
    public BufferedImage renderizar(int larguraModulo, int alturaBarras) {
        boolean[] modulos = codificar();
        int largura = (modulos.length + 2 * ZONA_SILENCIO) * larguraModulo;
        int alturaTexto = Math.max(18, alturaBarras / 5);
        BufferedImage img = new BufferedImage(largura, alturaBarras + alturaTexto + 8, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, img.getWidth(), img.getHeight());
            g.setColor(Color.BLACK);
            for (int i = 0; i < modulos.length; i++) {
                if (modulos[i]) {
                    g.fillRect((ZONA_SILENCIO + i) * larguraModulo, 4, larguraModulo, alturaBarras);
                }
            }
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, alturaTexto - 4));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(conteudo, (largura - fm.stringWidth(conteudo)) / 2, alturaBarras + 4 + fm.getAscent());
        } finally {
            g.dispose();
        }
        return img;
    }

    /**
     * Acrescenta ao vetor de módulos uma sequência de larguras alternando barra e espaço,
     * começando por barra (formato usado nas tabelas do Code 128).
     *
     * @param destino  vetor de módulos
     * @param posicao  posição inicial
     * @param larguras larguras, ex.: "212222"
     * @return próxima posição livre
     */
    protected static int escreverLarguras(boolean[] destino, int posicao, String larguras) {
        boolean barra = true;
        for (char ch : larguras.toCharArray()) {
            int n = ch - '0';
            for (int k = 0; k < n; k++) {
                destino[posicao++] = barra;
            }
            barra = !barra;
        }
        return posicao;
    }

    /**
     * Acrescenta módulos descritos como texto binário ("1" = barra, "0" = espaço),
     * formato usado nas tabelas do EAN-13.
     *
     * @param destino vetor de módulos
     * @param posicao posição inicial
     * @param bits    ex.: "0001101"
     * @return próxima posição livre
     */
    protected static int escreverBits(boolean[] destino, int posicao, String bits) {
        for (char ch : bits.toCharArray()) {
            destino[posicao++] = ch == '1';
        }
        return posicao;
    }
}
