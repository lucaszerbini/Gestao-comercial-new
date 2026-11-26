package br.com.gestaocomercial.view.componentes;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Painel de formulário em grade (rótulo à esquerda, campo à direita), com opção de
 * dois campos por linha. Esconde a complexidade do {@link GridBagLayout}.
 * <p>
 * Cada campo ganha, logo abaixo, um rótulo de erro (invisível até ser usado). As mensagens de
 * validação do sistema seguem o formato {@code "Rótulo: problema"}; {@link #mostrarErros(List)}
 * coloca cada uma embaixo do campo com aquele rótulo e destaca o campo com borda vermelha.
 * </p>
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class PainelFormulario extends JPanel {

    private int linha;
    private final Map<String, JComponent> camposPorRotulo = new LinkedHashMap<>();
    private final Map<JComponent, JLabel> errosPorCampo = new LinkedHashMap<>();

    /** Cria o painel vazio. */
    public PainelFormulario() {
        super(new GridBagLayout());
        setOpaque(false);
    }

    /**
     * Adiciona um campo ocupando a linha inteira.
     *
     * @param rotulo texto do rótulo
     * @param campo  componente de entrada
     */
    public void adicionar(String rotulo, JComponent campo) {
        add(criarRotulo(rotulo), restricao(0, 1, 0));
        add(campo, restricao(1, 3, 1));
        linha++;
        add(registrar(rotulo, campo), restricaoErro(1, 3));
        linha++;
    }

    /**
     * Adiciona dois campos lado a lado na mesma linha.
     *
     * @param rotulo1 rótulo do primeiro campo
     * @param campo1  primeiro campo
     * @param rotulo2 rótulo do segundo campo
     * @param campo2  segundo campo
     */
    public void adicionarPar(String rotulo1, JComponent campo1, String rotulo2, JComponent campo2) {
        add(criarRotulo(rotulo1), restricao(0, 1, 0));
        add(campo1, restricao(1, 1, 1));
        add(criarRotulo(rotulo2), restricao(2, 1, 0));
        add(campo2, restricao(3, 1, 1));
        linha++;
        add(registrar(rotulo1, campo1), restricaoErro(1, 1));
        add(registrar(rotulo2, campo2), restricaoErro(3, 1));
        linha++;
    }

    /**
     * Faz as mensagens que começam com {@code nome} aparecerem embaixo de um campo já adicionado
     * (para quando o rótulo da tela é diferente do nome usado na validação).
     *
     * @param nome  nome usado nas mensagens de validação (antes dos dois-pontos)
     * @param campo campo já adicionado ao painel
     */
    public void apelido(String nome, JComponent campo) {
        camposPorRotulo.put(chave(nome), campo);
    }

    /**
     * Adiciona um título de seção ao formulário.
     *
     * @param titulo título de uma nova seção do formulário
     */
    public void adicionarSecao(String titulo) {
        GridBagConstraints c = restricao(0, 4, 1);
        c.insets = new Insets(14, 4, 4, 4);
        JPanel secao = new JPanel(new java.awt.BorderLayout(8, 0));
        secao.setOpaque(false);
        secao.add(Componentes.rotulo(titulo, 12, Tema.AZUL, true), java.awt.BorderLayout.WEST);
        secao.add(new JSeparator(), java.awt.BorderLayout.CENTER);
        add(secao, c);
        linha++;
    }

    /**
     * Mostra cada mensagem embaixo do campo correspondente. Só a primeira mensagem de cada campo é
     * exibida. As mensagens que não correspondem a nenhum campo deste painel são devolvidas.
     *
     * @param erros mensagens no formato {@code "Rótulo: problema"}
     * @return mensagens sem campo correspondente (para exibir de outra forma)
     */
    public List<String> mostrarErros(List<String> erros) {
        List<String> semCampo = new ArrayList<>();
        for (String erro : erros) {
            int doisPontos = erro.indexOf(':');
            JComponent campo = doisPontos < 0 ? null : camposPorRotulo.get(chave(erro.substring(0, doisPontos)));
            if (campo == null) {
                semCampo.add(erro);
                continue;
            }
            JLabel rotulo = errosPorCampo.get(campo);
            if (rotulo.isVisible()) {
                continue;
            }
            String texto = erro.substring(doisPontos + 1).trim();
            rotulo.setText(texto.isEmpty() ? erro : Character.toUpperCase(texto.charAt(0)) + texto.substring(1));
            rotulo.setVisible(true);
            Tema.marcarErro(campoDeTexto(campo), true);
        }
        revalidate();
        repaint();
        return semCampo;
    }

    /** Esconde todas as mensagens de erro e tira o destaque dos campos. */
    public void limparErros() {
        errosPorCampo.forEach((campo, rotulo) -> {
            rotulo.setVisible(false);
            Tema.marcarErro(campoDeTexto(campo), false);
        });
        revalidate();
    }

    /**
     * Informa se algum erro está visível.
     *
     * @return {@code true} se há ao menos um campo com erro
     */
    public boolean temErros() {
        return errosPorCampo.values().stream().anyMatch(Component::isVisible);
    }

    /**
     * Retorna a mensagem de erro exibida embaixo do campo, se houver.
     *
     * @param nome rótulo do campo (ou apelido)
     * @return mensagem visível, ou {@code null} se o campo não tem erro
     */
    public String erroDoCampo(String nome) {
        JComponent campo = camposPorRotulo.get(chave(nome));
        JLabel rotulo = campo == null ? null : errosPorCampo.get(campo);
        return rotulo != null && rotulo.isVisible() ? rotulo.getText() : null;
    }

    private JLabel registrar(String rotulo, JComponent campo) {
        JLabel erro = Componentes.rotuloErro();
        if (rotulo != null && !rotulo.isBlank()) {
            camposPorRotulo.putIfAbsent(chave(rotulo), campo);
        }
        errosPorCampo.put(campo, erro);
        return erro;
    }

    /** "Preço de venda *" e "Taxa base (R$)" viram "preço de venda" e "taxa base". */
    private static String chave(String rotulo) {
        return rotulo.replace("*", "").replaceAll("\\(.*\\)", "").trim().toLowerCase(Locale.ROOT);
    }

    /** O destaque vai no campo de texto (ex.: o CEP dentro da linha "CEP + botão"). */
    private static JComponent campoDeTexto(JComponent campo) {
        if (campo instanceof JTextComponent) {
            return campo;
        }
        if (campo instanceof Container c) {
            for (Component filho : c.getComponents()) {
                if (filho instanceof JTextComponent t) {
                    return t;
                }
            }
        }
        return campo;
    }

    private JLabel criarRotulo(String texto) {
        return Componentes.rotulo(texto, 12, Tema.TEXTO_2, false);
    }

    private GridBagConstraints restricao(int coluna, int largura, double peso) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = coluna;
        c.gridy = linha;
        c.gridwidth = largura;
        c.weightx = peso;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 4, 4, 8);
        return c;
    }

    private GridBagConstraints restricaoErro(int coluna, int largura) {
        GridBagConstraints c = restricao(coluna, largura, 0);
        c.insets = new Insets(0, 6, 2, 8);
        return c;
    }
}
