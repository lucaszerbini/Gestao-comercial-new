package br.com.gestaocomercial.view.componentes;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.List;

/**
 * Identidade visual: tema claro (escolha do grupo na verificação de 12/11/2026), mantendo as
 * cores de significado do frontend web original: azul de destaque, verde para receitas,
 * vermelho para despesas, âmbar para alertas e fonte DM Sans (quando instalada).
 * Os tons de destaque são mais escuros que os do original para ficarem legíveis sobre o branco.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class Tema {

    /** Fundo da janela. */
    public static final Color FUNDO = new Color(0xf3f5f9);
    /** Fundo de painéis e barra lateral. */
    public static final Color FUNDO_2 = new Color(0xffffff);
    /** Fundo de cartões e campos. */
    public static final Color FUNDO_3 = new Color(0xeef1f6);
    /** Fundo de destaque (linha selecionada, hover). */
    public static final Color FUNDO_4 = new Color(0xdde8fc);
    /** Bordas. */
    public static final Color BORDA = new Color(0xd3d9e4);
    /** Texto principal. */
    public static final Color TEXTO = new Color(0x1b2333);
    /** Texto secundário. */
    public static final Color TEXTO_2 = new Color(0x5a6478);
    /** Azul de destaque. */
    public static final Color AZUL = new Color(0x2563eb);
    /** Verde (receitas, sucesso). */
    public static final Color VERDE = new Color(0x047857);
    /** Vermelho (despesas, erros). */
    public static final Color VERMELHO = new Color(0xc81e1e);
    /** Âmbar (alertas, estoque baixo). */
    public static final Color AMBAR = new Color(0xb45309);
    /** Roxo (informação). */
    public static final Color ROXO = new Color(0x6d28d9);
    /**
     * Texto de todas as mensagens de erro (ao lado do campo e nas janelas de aviso): preto, para
     * contraste máximo. O campo com erro é destacado pela borda vermelha do FlatLaf ({@link #marcarErro}).
     */
    public static final Color TEXTO_ERRO = Color.BLACK;

    /**
     * Liga ou desliga o destaque de erro (borda vermelha) de um campo.
     *
     * @param campo campo a destacar
     * @param erro  {@code true} para destacar
     */
    public static void marcarErro(javax.swing.JComponent campo, boolean erro) {
        campo.putClientProperty("JComponent.outline", erro ? "error" : null);
    }

    private static final String FAMILIA = escolherFamilia();

    private Tema() {
    }

    private static String escolherFamilia() {
        if (GraphicsEnvironment.isHeadless()) {
            return Font.SANS_SERIF;
        }
        List<String> instaladas = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String preferida : List.of("DM Sans", "Segoe UI", "Inter", "Roboto", "Ubuntu")) {
            if (instaladas.contains(preferida)) {
                return preferida;
            }
        }
        return Font.SANS_SERIF;
    }

    /**
     * Retorna fonte do tema.
     *
     * @param estilo {@link Font#PLAIN} ou {@link Font#BOLD}
     * @param tamanho tamanho em pontos
     * @return fonte do tema
     */
    public static Font fonte(int estilo, float tamanho) {
        return new Font(FAMILIA, estilo, Math.round(tamanho));
    }

    /**
     * Retorna borda vazia.
     *
     * @param espaco margem interna em pixels
     * @return borda vazia
     */
    public static Border margem(int espaco) {
        return BorderFactory.createEmptyBorder(espaco, espaco, espaco, espaco);
    }

    /**
     * Aplica o tema a todos os componentes Swing. Usa o FlatLaf claro se a biblioteca
     * estiver no classpath (carregado pelo nome, sem dependência de compilação);
     * caso contrário, ajusta as cores do tema padrão do Java.
     */
    public static void aplicar() {
        boolean flat = false;
        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf");
            flat = true;
        } catch (Exception semFlatLaf) {
            // Segue com o tema padrão e ajusta as cores abaixo.
        }
        Font base = fonte(Font.PLAIN, 13);
        String[] chavesFonte = {"Label.font", "Button.font", "TextField.font", "TextArea.font", "ComboBox.font",
                "Table.font", "TableHeader.font", "CheckBox.font", "List.font", "OptionPane.messageFont",
                "FormattedTextField.font", "Spinner.font", "TabbedPane.font", "ToggleButton.font"};
        for (String chave : chavesFonte) {
            UIManager.put(chave, base);
        }
        UIManager.put("Panel.background", FUNDO);
        UIManager.put("Label.foreground", TEXTO);
        UIManager.put("Table.background", FUNDO_2);
        UIManager.put("Table.foreground", TEXTO);
        UIManager.put("Table.selectionBackground", FUNDO_4);
        UIManager.put("Table.selectionForeground", TEXTO);
        UIManager.put("Table.gridColor", BORDA);
        UIManager.put("TableHeader.background", FUNDO_3);
        UIManager.put("TableHeader.foreground", TEXTO_2);
        UIManager.put("ScrollPane.background", FUNDO_2);
        UIManager.put("Viewport.background", FUNDO_2);
        UIManager.put("TextField.background", FUNDO_3);
        UIManager.put("TextField.foreground", TEXTO);
        UIManager.put("TextField.caretForeground", TEXTO);
        UIManager.put("TextArea.background", FUNDO_3);
        UIManager.put("TextArea.foreground", TEXTO);
        UIManager.put("ComboBox.background", FUNDO_3);
        UIManager.put("ComboBox.foreground", TEXTO);
        UIManager.put("CheckBox.background", FUNDO);
        UIManager.put("CheckBox.foreground", TEXTO);
        UIManager.put("OptionPane.background", FUNDO_2);
        UIManager.put("OptionPane.messageForeground", TEXTO_ERRO);
        if (flat) {
            UIManager.put("Component.focusColor", AZUL);
            UIManager.put("Component.arc", 10);
            UIManager.put("Button.arc", 10);
            UIManager.put("TextComponent.arc", 8);
            // Botão padrão das janelas (OK, Sim): texto preto sobre azul-claro. Com texto branco, o OK
            // ficava invisível quando selecionado, porque o FlatLaf clareia o fundo do botão com foco.
            UIManager.put("Button.default.background", FUNDO_4);
            UIManager.put("Button.default.foreground", Color.BLACK);
            UIManager.put("Button.default.focusedBackground", FUNDO_4);
            UIManager.put("Table.rowHeight", 30);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("ScrollBar.thumbArc", 999);
        } else {
            UIManager.put("Button.background", FUNDO_3);
            UIManager.put("Button.foreground", TEXTO);
        }
    }
}
