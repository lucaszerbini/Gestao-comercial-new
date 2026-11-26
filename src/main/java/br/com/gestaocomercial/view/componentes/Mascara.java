package br.com.gestaocomercial.view.componentes;

import br.com.gestaocomercial.util.Validacoes;

import javax.swing.SwingUtilities;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;

/**
 * Máscaras de digitação: o campo aceita só números e a pontuação é inserida automaticamente
 * enquanto o usuário digita (ex.: {@code 12112026} vira {@code 12/11/2026}).
 * <p>
 * A máscara só formata; quem decide se o valor é válido (dígitos verificadores, data existente,
 * DDD etc.) é a validação do modelo, a mesma usada pelo serviço antes de gravar.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public enum Mascara {

    /** CPF: {@code 000.000.000-00}. */
    CPF("000.000.000-00"),
    /** CPF ou CNPJ, escolhido pela quantidade de dígitos: {@code 000.000.000-00} ou {@code 00.000.000/0000-00}. */
    CPF_CNPJ("00.000.000/0000-00"),
    /** Celular com DDD: {@code (00) 00000-0000}. */
    TELEFONE("(00) 00000-0000"),
    /** CEP: {@code 00000-000}. */
    CEP("00000-000"),
    /** Data: {@code dd/mm/aaaa}. */
    DATA("00/00/0000"),
    /** Mês de referência: {@code mm/aaaa}. */
    MES("00/0000");

    private final String padrao;

    Mascara(String padrao) {
        this.padrao = padrao;
    }

    /**
     * Retorna a quantidade máxima de dígitos aceita.
     *
     * @return quantidade máxima de dígitos
     */
    public int maxDigitos() {
        return (int) padrao.chars().filter(ch -> ch == '0').count();
    }

    /**
     * Formata os dígitos já digitados. A pontuação só aparece quando há dígito depois dela,
     * para o campo crescer naturalmente enquanto se digita.
     *
     * @param texto texto qualquer; só os dígitos são considerados, até o máximo da máscara
     * @return texto formatado
     */
    public String formatar(String texto) {
        String d = Validacoes.digitos(texto);
        if (d.length() > maxDigitos()) {
            d = d.substring(0, maxDigitos());
        }
        String p = this == CPF_CNPJ && d.length() <= 11 ? CPF.padrao : padrao;
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (int k = 0; k < p.length() && i < d.length(); k++) {
            char ch = p.charAt(k);
            sb.append(ch == '0' ? d.charAt(i++) : ch);
        }
        return sb.toString();
    }

    /**
     * Aplica a máscara ao campo, substituindo qualquer filtro anterior.
     *
     * @param campo campo de texto
     */
    public void aplicar(JTextComponent campo) {
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new Filtro(campo));
    }

    /** Reformata o texto inteiro a cada alteração e mantém o cursor depois do último dígito editado. */
    private final class Filtro extends DocumentFilter {

        private final JTextComponent campo;

        Filtro(JTextComponent campo) {
            this.campo = campo;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String texto, AttributeSet attr) throws BadLocationException {
            replace(fb, offset, 0, texto, attr);
        }

        @Override
        public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
            String atual = fb.getDocument().getText(0, fb.getDocument().getLength());
            // Apagar só pontuação (ex.: Backspace logo após "/") apaga o dígito anterior a ela.
            if (Validacoes.digitos(atual.substring(offset, offset + length)).isEmpty() && length > 0) {
                int antes = Validacoes.digitos(atual.substring(0, offset)).length();
                if (antes == 0) {
                    return;
                }
                String d = Validacoes.digitos(atual);
                trocar(fb, d.substring(0, antes - 1) + d.substring(antes), antes - 1);
                return;
            }
            replace(fb, offset, length, "", null);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String texto, AttributeSet attrs)
                throws BadLocationException {
            String atual = fb.getDocument().getText(0, fb.getDocument().getLength());
            String novos = Validacoes.digitos(texto);
            String antes = Validacoes.digitos(atual.substring(0, offset));
            String depois = Validacoes.digitos(atual.substring(offset + length));
            int espaco = Math.max(0, maxDigitos() - antes.length() - depois.length());
            if (novos.length() > espaco) {
                novos = novos.substring(0, espaco);
            }
            trocar(fb, antes + novos + depois, antes.length() + novos.length());
        }

        private void trocar(FilterBypass fb, String digitos, int digitosAntesDoCursor) throws BadLocationException {
            String formatado = formatar(digitos);
            fb.replace(0, fb.getDocument().getLength(), formatado, null);
            int pos = posicaoDoDigito(formatado, digitosAntesDoCursor);
            SwingUtilities.invokeLater(() -> campo.setCaretPosition(Math.min(pos, campo.getDocument().getLength())));
        }

        private int posicaoDoDigito(String formatado, int quantidade) {
            if (quantidade == 0) {
                return 0;
            }
            int vistos = 0;
            for (int i = 0; i < formatado.length(); i++) {
                if (Character.isDigit(formatado.charAt(i)) && ++vistos == quantidade) {
                    return i + 1;
                }
            }
            return formatado.length();
        }
    }
}
