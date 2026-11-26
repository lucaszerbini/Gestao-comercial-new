package br.com.gestaocomercial.view.componentes;

import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.util.Validacoes;

import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.math.BigDecimal;
import java.text.NumberFormat;

/**
 * Campo de valor em reais no estilo caixa eletrônico.
 * <p>
 * Só dígitos são aceitos; cada dígito entra pela direita e empurra os anteriores
 * (1, 2, 5, 0 → R$ 0,01 → R$ 0,12 → R$ 1,25 → R$ 12,50). Backspace remove o último dígito.
 * Sempre há exatamente 2 casas decimais, e o valor nunca é negativo. O valor fica guardado em
 * centavos ({@code long}), sem ponto flutuante, e é entregue como {@link BigDecimal}.
 * </p>
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class CampoMoeda extends JTextField {

    /** Limite das colunas {@code DECIMAL(12,2)} do banco: 9.999.999.999,99. */
    static final long MAXIMO_CENTAVOS = 999_999_999_999L;

    private long centavos;

    /**
     * Cria o campo com R$ 0,00.
     *
     * @param colunas largura em caracteres
     */
    public CampoMoeda(int colunas) {
        super(colunas);
        setHorizontalAlignment(SwingConstants.RIGHT);
        ((AbstractDocument) getDocument()).setDocumentFilter(new Filtro());
        exibir();
    }

    /**
     * Retorna o valor digitado.
     *
     * @return valor com 2 casas decimais (nunca {@code null} nem negativo)
     */
    public BigDecimal getValor() {
        return BigDecimal.valueOf(centavos, 2);
    }

    /**
     * Exibe um valor já gravado (ex.: ao abrir um registro para edição).
     *
     * @param valor valor; {@code null} é tratado como zero
     */
    public void setValor(BigDecimal valor) {
        centavos = valor == null ? 0 : Math.min(MAXIMO_CENTAVOS,
                Formatos.centavos(valor).abs().movePointRight(2).longValueExact());
        exibir();
    }

    /**
     * Aceita texto como {@code "12,50"} ou {@code "R$ 1.234,56"} (por exemplo, de {@code Formatos.numero}).
     * Os dígitos são lidos como centavos.
     *
     * @param texto texto com o valor
     */
    @Override
    public void setText(String texto) {
        centavos = centavosDe(texto);
        exibir();
    }

    /**
     * Converte texto em centavos considerando apenas os dígitos.
     *
     * @param texto texto qualquer
     * @return centavos, limitados ao máximo do banco
     */
    static long centavosDe(String texto) {
        String d = Validacoes.digitos(texto).replaceFirst("^0+(?=\\d)", "");
        if (d.isEmpty()) {
            return 0;
        }
        return d.length() > 12 ? MAXIMO_CENTAVOS : Math.min(MAXIMO_CENTAVOS, Long.parseLong(d));
    }

    /**
     * Acrescenta um dígito pela direita (comportamento do caixa eletrônico).
     *
     * @param atual  centavos atuais
     * @param digito dígito de 0 a 9
     * @return novos centavos; se passar do máximo, mantém o atual
     */
    static long empurrar(long atual, int digito) {
        long novo = atual * 10 + digito;
        return novo > MAXIMO_CENTAVOS ? atual : novo;
    }

    /**
     * Formata centavos como moeda brasileira, com separador de milhar.
     *
     * @param centavos valor em centavos
     * @return texto como {@code R$ 1.234,56}
     */
    static String formatar(long centavos) {
        NumberFormat f = NumberFormat.getNumberInstance(Formatos.BRASIL);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return "R$ " + f.format(BigDecimal.valueOf(centavos, 2));
    }

    private void exibir() {
        String texto = formatar(centavos);
        AbstractDocument doc = (AbstractDocument) getDocument();
        DocumentFilter filtro = doc.getDocumentFilter();
        doc.setDocumentFilter(null);
        try {
            doc.replace(0, doc.getLength(), texto, null);
        } catch (BadLocationException impossivel) {
            throw new IllegalStateException(impossivel);
        } finally {
            doc.setDocumentFilter(filtro);
        }
        SwingUtilities.invokeLater(() -> setCaretPosition(getDocument().getLength()));
    }

    /** Traduz cada edição do usuário em operações sobre os centavos. */
    private final class Filtro extends DocumentFilter {

        @Override
        public void insertString(FilterBypass fb, int offset, String texto, AttributeSet attr) throws BadLocationException {
            replace(fb, offset, 0, texto, attr);
        }

        @Override
        public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
            if (length >= fb.getDocument().getLength()) {
                centavos = 0;
            } else {
                centavos /= 10;
            }
            mostrar(fb);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String texto, AttributeSet attrs)
                throws BadLocationException {
            if (length > 0 && length >= fb.getDocument().getLength()) {
                centavos = 0; // tudo selecionado: o que for digitado substitui o valor
            }
            if (texto != null) {
                for (char ch : texto.toCharArray()) {
                    if (Character.isDigit(ch)) {
                        centavos = empurrar(centavos, ch - '0');
                    }
                }
            }
            mostrar(fb);
        }

        private void mostrar(FilterBypass fb) throws BadLocationException {
            fb.replace(0, fb.getDocument().getLength(), formatar(centavos), null);
            SwingUtilities.invokeLater(() -> setCaretPosition(getDocument().getLength()));
        }
    }
}
