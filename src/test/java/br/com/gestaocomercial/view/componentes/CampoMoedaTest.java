package br.com.gestaocomercial.view.componentes;

import org.junit.jupiter.api.Test;

import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Campo de moeda estilo caixa eletrônico, digitado pelo documento do campo (sem abrir janela). */
class CampoMoedaTest {

    private static void tecla(CampoMoeda c, String texto) throws BadLocationException {
        Document d = c.getDocument();
        d.insertString(d.getLength(), texto, null);
    }

    private static void backspace(CampoMoeda c) throws BadLocationException {
        c.getDocument().remove(c.getDocument().getLength() - 1, 1);
    }

    @Test
    void digitosEntramPelaDireita() throws BadLocationException {
        CampoMoeda c = new CampoMoeda(10);
        assertEquals("R$ 0,00", c.getText());
        tecla(c, "1");
        assertEquals("R$ 0,01", c.getText());
        tecla(c, "2");
        assertEquals("R$ 0,12", c.getText());
        tecla(c, "5");
        assertEquals("R$ 1,25", c.getText());
        tecla(c, "0");
        assertEquals("R$ 12,50", c.getText());
        assertEquals(new BigDecimal("12.50"), c.getValor());
    }

    @Test
    void backspaceRemoveOUltimoDigito() throws BadLocationException {
        CampoMoeda c = new CampoMoeda(10);
        tecla(c, "1250");
        backspace(c);
        assertEquals("R$ 1,25", c.getText());
        backspace(c);
        backspace(c);
        backspace(c);
        assertEquals("R$ 0,00", c.getText());
        backspace(c);
        assertEquals("R$ 0,00", c.getText(), "não fica negativo nem vazio");
    }

    @Test
    void letrasSinaisESeparadoresSaoIgnorados() throws BadLocationException {
        CampoMoeda c = new CampoMoeda(10);
        tecla(c, "a-,.1x2");
        assertEquals("R$ 0,12", c.getText());
        assertEquals(new BigDecimal("0.12"), c.getValor());
    }

    @Test
    void separadorDeMilharEValorExato() throws BadLocationException {
        CampoMoeda c = new CampoMoeda(10);
        tecla(c, "123456");
        assertEquals("R$ 1.234,56", c.getText());
        tecla(c, "789");
        assertEquals("R$ 1.234.567,89", c.getText());
        assertEquals(new BigDecimal("1234567.89"), c.getValor(), "sem erro de ponto flutuante");
    }

    @Test
    void limiteDoBanco() throws BadLocationException {
        CampoMoeda c = new CampoMoeda(10);
        tecla(c, "99999999999999");
        assertEquals(new BigDecimal("9999999999.99"), c.getValor(), "DECIMAL(12,2)");
    }

    @Test
    void selecionarTudoEDigitarSubstitui() throws BadLocationException {
        CampoMoeda c = new CampoMoeda(10);
        tecla(c, "1250");
        c.getDocument().remove(0, c.getDocument().getLength());
        assertEquals("R$ 0,00", c.getText());
        tecla(c, "7");
        assertEquals("R$ 0,07", c.getText());
    }

    @Test
    void carregarRegistroParaEdicao() {
        CampoMoeda c = new CampoMoeda(10);
        c.setValor(new BigDecimal("27.9"));
        assertEquals("R$ 27,90", c.getText());
        assertEquals(new BigDecimal("27.90"), c.getValor());
        c.setValor(null);
        assertEquals(BigDecimal.ZERO.setScale(2), c.getValor());
        c.setText("8,02");
        assertEquals(new BigDecimal("8.02"), c.getValor());
        c.setText("R$ 1.234,56");
        assertEquals(new BigDecimal("1234.56"), c.getValor());
    }
}
