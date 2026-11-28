package br.com.gestaocomercial.view.formularios;

import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.TipoMovimentacao;
import br.com.gestaocomercial.service.ProdutoService;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;
import java.math.BigDecimal;

/**
 * Entrada, saída ou ajuste de estoque de um produto, com motivo obrigatório.
 *
 * @serial exclude
 */
public class FormularioMovimentacao extends FormularioBase<Produto> {

    private final ProdutoService servico;
    private final Produto produto;
    private final JComboBox<TipoMovimentacao> tipo = new JComboBox<>(TipoMovimentacao.values());
    private final JTextField quantidade = Componentes.campo(8, null);
    private final JTextField motivo = Componentes.campo(26, "ex.: Compra de fornecedor - NF 001234");
    private final JLabel previa = Componentes.rotulo(" ", 12, Tema.TEXTO_2, false);
    private BigDecimal quantidadeLida;

    /**
     * Monta o formulário com os campos preenchidos.
     *
     * @param servico serviço de produtos
     * @param produto produto a movimentar
     */
    public FormularioMovimentacao(ProdutoService servico, Produto produto) {
        this.servico = servico;
        this.produto = produto;
        form.adicionar("Produto", Componentes.rotulo(produto.getNome() + "  (estoque atual: "
                + Formatos.quantidade(produto.getEstoqueAtual()) + " " + produto.getUnidade().getCodigo() + ")",
                13, Tema.TEXTO, true));
        form.adicionarPar("Tipo *", tipo, "Quantidade *", quantidade);
        form.adicionar("Motivo *", motivo);
        form.adicionar("Resultado", previa);
        tipo.addActionListener(e -> atualizarPrevia());
        quantidade.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { atualizarPrevia(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { atualizarPrevia(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { atualizarPrevia(); }
        });
    }

    /** Mostra o estoque resultante usando a regra polimórfica de {@link TipoMovimentacao}. */
    private void atualizarPrevia() {
        try {
            BigDecimal q = Formatos.decimal(quantidade.getText(), "Quantidade");
            TipoMovimentacao t = (TipoMovimentacao) tipo.getSelectedItem();
            if (q == null || t == null) {
                previa.setText(" ");
                return;
            }
            BigDecimal novo = t.aplicar(produto.getEstoqueAtual(), q);
            previa.setForeground(novo.signum() < 0 ? Tema.VERMELHO : Tema.VERDE);
            previa.setText("Estoque passará a " + Formatos.quantidade(novo) + " " + produto.getUnidade().getCodigo());
        } catch (RuntimeException e) {
            previa.setText(" ");
        }
    }

    @Override
    protected Produto coletar() {
        quantidadeLida = Formatos.decimal(quantidade.getText(), "Quantidade");
        return produto;
    }

    @Override
    protected Produto gravar(Produto objeto) {
        return servico.movimentar(objeto.getId(), (TipoMovimentacao) tipo.getSelectedItem(), quantidadeLida,
                motivo.getText());
    }

    @Override
    protected String rotuloSalvar() {
        return "Registrar movimentação";
    }
}
