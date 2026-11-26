package br.com.gestaocomercial.view.componentes;

import org.junit.jupiter.api.Test;

import javax.swing.JTextField;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Máscaras: formatação e digitação real pelo documento do campo (sem abrir janela). */
class MascaraTest {

    private static JTextField digitar(Mascara m, String teclas) throws BadLocationException {
        JTextField f = new JTextField();
        m.aplicar(f);
        Document d = f.getDocument();
        for (char ch : teclas.toCharArray()) {
            d.insertString(d.getLength(), String.valueOf(ch), null);
        }
        return f;
    }

    @Test
    void cpfFormataEnquantoDigitaEIgnoraLetras() throws BadLocationException {
        assertEquals("123.4", digitar(Mascara.CPF, "1234").getText());
        assertEquals("123.456.789-09", digitar(Mascara.CPF, "1a2b3.4-5 6789 09").getText());
        assertEquals("123.456.789-09", digitar(Mascara.CPF, "12345678909999").getText(), "para em 11 dígitos");
    }

    @Test
    void cpfOuCnpjTrocaDeMascaraPelaQuantidade() {
        assertEquals("529.982.247-25", Mascara.CPF_CNPJ.formatar("52998224725"));
        assertEquals("11.222.333/0001-81", Mascara.CPF_CNPJ.formatar("11222333000181"));
        assertEquals("112.223.330", Mascara.CPF_CNPJ.formatar("112223330"), "até 11 dígitos: CPF");
        assertEquals("11.222.333/0001", Mascara.CPF_CNPJ.formatar("112223330001"), "12 ou mais: CNPJ");
    }

    @Test
    void telefoneCepDataEMes() throws BadLocationException {
        assertEquals("(19) 99999-0001", digitar(Mascara.TELEFONE, "19999990001").getText());
        assertEquals("(1", digitar(Mascara.TELEFONE, "1").getText());
        assertEquals("13334-100", digitar(Mascara.CEP, "13334100").getText());
        assertEquals("12/11/2026", digitar(Mascara.DATA, "12112026").getText());
        assertEquals("12/1", digitar(Mascara.DATA, "121").getText());
        assertEquals("03/2026", digitar(Mascara.MES, "032026").getText());
    }

    @Test
    void backspaceDepoisDaBarraApagaODigitoAnterior() throws BadLocationException {
        JTextField f = digitar(Mascara.DATA, "1211");   // "12/11"
        f.getDocument().remove(4, 1);                    // apaga o último dígito → "12/1"
        assertEquals("12/1", f.getText());
        f.getDocument().remove(2, 1);                    // tenta apagar só a "/" → apaga o "2"
        assertEquals("11", f.getText());
    }

    @Test
    void colarTextoFormatadoOuSujo() {
        JTextField f = new JTextField();
        Mascara.CEP.aplicar(f);
        f.setText("CEP: 13.334-100");
        assertEquals("13334-100", f.getText());
        f.setText("");
        assertEquals("", f.getText());
    }
}
