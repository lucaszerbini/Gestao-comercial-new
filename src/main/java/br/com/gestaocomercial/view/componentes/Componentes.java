package br.com.gestaocomercial.view.componentes;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

/**
 * Fábrica de componentes com o visual do sistema, para que todas as telas fiquem consistentes.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class Componentes {

    private Componentes() {
    }

    /**
     * Retorna botão de ação principal (azul).
     *
     * @param texto rótulo
     * @return botão de ação principal (azul)
     */
    public static JButton botaoPrimario(String texto) {
        JButton b = new JButton(texto);
        b.setBackground(Tema.AZUL);
        b.setForeground(Color.WHITE);
        b.setFont(Tema.fonte(Font.BOLD, 13));
        b.putClientProperty("JButton.buttonType", "roundRect");
        return b;
    }

    /**
     * Retorna botão secundário.
     *
     * @param texto rótulo
     * @return botão secundário
     */
    public static JButton botao(String texto) {
        JButton b = new JButton(texto);
        b.setBackground(Tema.FUNDO_3);
        b.setForeground(Tema.TEXTO);
        return b;
    }

    /**
     * Retorna botão de ação destrutiva (vermelho).
     *
     * @param texto rótulo
     * @return botão de ação destrutiva (vermelho)
     */
    public static JButton botaoPerigo(String texto) {
        JButton b = botao(texto);
        b.setForeground(Tema.VERMELHO);
        return b;
    }

    /**
     * Retorna rótulo configurado.
     *
     * @param texto  texto
     * @param tamanho tamanho da fonte
     * @param cor    cor
     * @param negrito negrito
     * @return rótulo configurado
     */
    public static JLabel rotulo(String texto, float tamanho, Color cor, boolean negrito) {
        JLabel l = new JLabel(texto);
        l.setFont(Tema.fonte(negrito ? Font.BOLD : Font.PLAIN, tamanho));
        l.setForeground(cor);
        return l;
    }

    /**
     * Retorna campo de texto.
     *
     * @param colunas    largura em caracteres
     * @param placeholder texto de ajuda exibido com o campo vazio (FlatLaf)
     * @return campo de texto
     */
    public static JTextField campo(int colunas, String placeholder) {
        JTextField f = new JTextField(colunas);
        if (placeholder != null) {
            f.putClientProperty("JTextField.placeholderText", placeholder);
            f.setToolTipText(placeholder);
        }
        return f;
    }

    /**
     * Retorna campo com máscara de digitação (só números; pontuação automática).
     *
     * @param mascara máscara a aplicar
     * @return campo com a máscara e o formato como texto de ajuda
     */
    public static JTextField campo(Mascara mascara) {
        String ajuda = switch (mascara) {
            case DATA -> "dd/mm/aaaa";
            case MES -> "mm/aaaa";
            case CPF_CNPJ -> "CPF ou CNPJ";
            default -> mascara.formatar("0".repeat(mascara.maxDigitos()));
        };
        JTextField f = campo(Math.max(7, mascara.maxDigitos() + 3), ajuda);
        mascara.aplicar(f);
        return f;
    }

    /**
     * Retorna campo de valor em reais no estilo caixa eletrônico.
     *
     * @return campo de moeda
     */
    public static CampoMoeda campoMoeda() {
        return new CampoMoeda(10);
    }

    /**
     * Retorna rótulo para mensagem de erro ao lado de um campo (estilo único: {@link Tema#TEXTO_ERRO}).
     *
     * @return rótulo vazio e invisível, pronto para receber a mensagem
     */
    public static JLabel rotuloErro() {
        JLabel l = rotulo(" ", 12, Tema.TEXTO_ERRO, false);
        l.setVisible(false);
        return l;
    }

    /**
     * Retorna painel de rolagem com borda do tema.
     *
     * @param conteudo componente a rolar
     * @return painel de rolagem com borda do tema
     */
    public static JScrollPane rolagem(Component conteudo) {
        JScrollPane s = new JScrollPane(conteudo);
        s.setBorder(BorderFactory.createLineBorder(Tema.BORDA));
        s.getViewport().setBackground(Tema.FUNDO_2);
        return s;
    }
}
