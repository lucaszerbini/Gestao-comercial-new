package br.com.gestaocomercial.view.formularios;

import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Validavel;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.util.Validacoes;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.PainelFormulario;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Base de todos os formulários de cadastro.
 * <p>
 * Implementa uma vez o fluxo comum — abrir a janela modal, botões Salvar/Cancelar,
 * gravar em segundo plano, mostrar erros e devolver o objeto gravado — e deixa para
 * cada subclasse apenas os campos ({@link #coletar()}) e a chamada ao serviço
 * ({@link #gravar(Object)}). É um uso de herança com método-modelo.
 * </p>
 *
 * @param <T> tipo de objeto editado
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public abstract class FormularioBase<T> extends JPanel {

    /** Grade de campos onde as subclasses adicionam os seus componentes. */
    protected final PainelFormulario form = new PainelFormulario();
    private final List<String> errosDeLeitura = new ArrayList<>();
    private T resultado;
    private JDialog dialogo;

    /** Monta o painel com a grade de campos no centro. */
    protected FormularioBase() {
        super(new BorderLayout());
        setOpaque(false);
        add(form, BorderLayout.CENTER);
    }

    /**
     * Lê os campos da tela e monta o objeto. Erros de conversão (número, data)
     * devem ser lançados como {@link br.com.gestaocomercial.exception.ValidacaoException}.
     *
     * @return objeto preenchido
     */
    protected abstract T coletar();

    /**
     * Grava o objeto pelo serviço. Executado fora da thread da interface.
     *
     * @param objeto objeto coletado
     * @return objeto gravado
     */
    protected abstract T gravar(T objeto);

    /**
     * Retorna texto do botão de confirmação.
     *
     * @return texto do botão de confirmação
     */
    protected String rotuloSalvar() {
        return "Salvar";
    }

    /**
     * Abre o formulário em uma janela modal e espera o usuário salvar ou cancelar.
     *
     * @param pai    componente de referência
     * @param titulo título da janela
     * @return objeto gravado, ou vazio se o usuário cancelou
     */
    public Optional<T> exibir(Component pai, String titulo) {
        Window dono = pai == null ? null : SwingUtilities.getWindowAncestor(pai);
        dialogo = new JDialog(dono, titulo, Dialog.ModalityType.APPLICATION_MODAL);
        JPanel raiz = new JPanel(new BorderLayout(0, 16));
        raiz.setBorder(Tema.margem(20));
        raiz.add(this, BorderLayout.CENTER);

        JButton salvar = Componentes.botaoPrimario(rotuloSalvar());
        JButton cancelar = Componentes.botao("Cancelar");
        salvar.addActionListener(e -> salvar(salvar));
        cancelar.addActionListener(e -> dialogo.dispose());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(cancelar);
        botoes.add(salvar);
        raiz.add(botoes, BorderLayout.SOUTH);

        dialogo.setContentPane(raiz);
        dialogo.getRootPane().setDefaultButton(salvar);
        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogo.pack();
        dialogo.setMinimumSize(dialogo.getSize());
        dialogo.setLocationRelativeTo(dono);
        dialogo.setVisible(true);
        return Optional.ofNullable(resultado);
    }

    /**
     * Painéis onde os erros são mostrados ao lado dos campos. Por padrão, a grade {@link #form};
     * formulários com layout próprio devolvem os seus painéis.
     *
     * @return painéis de campos do formulário
     */
    protected List<PainelFormulario> paineisDeCampos() {
        return List.of(form);
    }

    /**
     * Lê uma data dd/mm/aaaa. Se for inválida, registra o erro para ser mostrado ao lado do campo
     * e devolve {@code null} (a validação do modelo acusará o campo obrigatório, se for o caso).
     *
     * @param campo campo da tela
     * @param nome  nome do campo nas mensagens (igual ao rótulo)
     * @return data lida, ou {@code null}
     */
    protected LocalDate lerData(JTextField campo, String nome) {
        String texto = campo.getText();
        if (!Formatos.vazio(texto) && Validacoes.digitos(texto).length() < 8) {
            errosDeLeitura.add(nome + ": data incompleta, use dd/mm/aaaa.");
            return null;
        }
        try {
            return Formatos.data(texto, nome);
        } catch (ValidacaoException e) {
            errosDeLeitura.add(nome + ": data inexistente (" + texto.trim() + ").");
            return null;
        }
    }

    /**
     * Lê um número (quantidade, estoque etc.). Se for inválido, registra o erro e devolve {@code null}.
     *
     * @param campo campo da tela
     * @param nome  nome do campo nas mensagens (igual ao rótulo)
     * @return número lido, ou {@code null}
     */
    protected BigDecimal lerDecimal(JTextField campo, String nome) {
        try {
            return Formatos.decimal(campo.getText(), nome);
        } catch (ValidacaoException e) {
            errosDeLeitura.addAll(e.getErros());
            return null;
        }
    }

    /**
     * Lê um número inteiro. Se for inválido, registra o erro e devolve {@code null}.
     *
     * @param campo campo da tela
     * @param nome  nome do campo nas mensagens (igual ao rótulo)
     * @return número lido, ou {@code null}
     */
    protected Integer lerInteiro(JTextField campo, String nome) {
        try {
            return Formatos.inteiro(campo.getText(), nome);
        } catch (ValidacaoException e) {
            errosDeLeitura.addAll(e.getErros());
            return null;
        }
    }

    /*
     * Fluxo do botão Salvar: lê os campos, valida com as mesmas regras do modelo que o serviço
     * usará e, havendo erro, mostra cada mensagem ao lado do campo e NÃO envia. O serviço valida
     * de novo antes de gravar (a validação da tela sozinha poderia ser contornada).
     * Visível no pacote apenas para os testes.
     */
    void salvar(JButton botao) {
        paineisDeCampos().forEach(PainelFormulario::limparErros);
        errosDeLeitura.clear();
        Set<String> erros = new LinkedHashSet<>();
        T objeto;
        try {
            objeto = coletar();
        } catch (ValidacaoException e) {
            erros.addAll(errosDeLeitura);
            erros.addAll(e.getErros());
            exibirErros(new ArrayList<>(erros));
            return;
        } catch (RuntimeException e) {
            Mensagens.erro(this, e);
            return;
        }
        erros.addAll(errosDeLeitura);
        if (objeto instanceof Validavel v) {
            erros.addAll(v.validar());
        }
        if (!erros.isEmpty()) {
            exibirErros(new ArrayList<>(erros));
            return;
        }
        botao.setEnabled(false);
        Tarefa.executar(this, () -> gravar(objeto), gravado -> {
            resultado = gravado;
            if (dialogo != null) {
                dialogo.dispose();
            }
        });
        SwingUtilities.invokeLater(() -> botao.setEnabled(true));
    }

    /** Mostra os erros ao lado dos campos; os que não têm campo vão para uma janela de aviso. */
    private void exibirErros(List<String> erros) {
        List<String> restantes = erros;
        for (PainelFormulario painel : paineisDeCampos()) {
            restantes = painel.mostrarErros(restantes);
        }
        if (dialogo != null) {
            dialogo.pack(); // abre espaço para as mensagens
        }
        if (!restantes.isEmpty()) {
            Mensagens.erro(this, new ValidacaoException(restantes));
        }
    }
}
