package br.com.gestaocomercial.view.formularios;

import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.UnidadeMedida;
import br.com.gestaocomercial.service.ProdutoService;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.view.componentes.CampoMoeda;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Tarefa;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.util.List;

/**
 * Cadastro e edição de produto. O estoque inicial só pode ser informado no cadastro;
 * depois disso o estoque muda apenas por movimentação.
 *
 * @serial exclude
 */
public class FormularioProduto extends FormularioBase<Produto> {

    private final ProdutoService servico;
    private final Produto produto;

    private final JTextField nome = Componentes.campo(28, null);
    private final JTextField codigo = Componentes.campo(16, "leia com o leitor ou digite");
    private final JTextField descricao = Componentes.campo(28, "opcional");
    private final JComboBox<String> categoria = new JComboBox<>();
    private final JComboBox<UnidadeMedida> unidade = new JComboBox<>(UnidadeMedida.values());
    private final CampoMoeda precoCusto = Componentes.campoMoeda();
    private final CampoMoeda precoVenda = Componentes.campoMoeda();
    private final JTextField estoqueMinimo = Componentes.campo(8, "0");
    private final JTextField estoqueInicial = Componentes.campo(8, "0");

    /**
     * Monta o formulário com os campos preenchidos.
     *
     * @param servico    serviço de produtos
     * @param existente  produto a editar, ou {@code null} para novo
     * @param categorias categorias já usadas (sugestões)
     */
    public FormularioProduto(ProdutoService servico, Produto existente, List<String> categorias) {
        this.servico = servico;
        this.produto = existente != null ? existente : new Produto();
        categoria.setEditable(true);
        categoria.addItem("");
        categorias.forEach(categoria::addItem);

        JButton gerar = Componentes.botao("Gerar código interno");
        gerar.setToolTipText("EAN-13 com prefixo 2 (uso interno), para produtos sem código de fábrica");
        gerar.addActionListener(e -> Tarefa.executar(this, servico::sugerirCodigoInterno, codigo::setText));
        JPanel linhaCodigo = new JPanel(new BorderLayout(8, 0));
        linhaCodigo.setOpaque(false);
        linhaCodigo.add(codigo, BorderLayout.CENTER);
        linhaCodigo.add(gerar, BorderLayout.EAST);

        form.adicionarSecao("Identificação");
        form.adicionar("Nome *", nome);
        form.adicionar("Código de barras *", linhaCodigo);
        form.adicionar("Descrição", descricao);
        form.adicionarPar("Categoria", categoria, "Unidade *", unidade);
        form.adicionarSecao("Preços e estoque");
        form.adicionarPar("Preço de custo", precoCusto, "Preço de venda *", precoVenda);
        form.adicionarPar("Estoque mínimo", estoqueMinimo, "Estoque inicial", estoqueInicial);
        form.apelido("Estoque", estoqueInicial);
        preencher();
    }

    private void preencher() {
        nome.setText(produto.getNome());
        codigo.setText(produto.getCodigoBarras());
        descricao.setText(produto.getDescricao());
        categoria.setSelectedItem(produto.getCategoria() == null ? "" : produto.getCategoria());
        unidade.setSelectedItem(produto.getUnidade());
        precoCusto.setValor(produto.getPrecoCusto());
        precoVenda.setValor(produto.getPrecoVenda());
        estoqueMinimo.setText(Formatos.quantidade(produto.getEstoqueMinimo()));
        estoqueInicial.setText(Formatos.quantidade(produto.getEstoqueAtual()));
        if (!produto.isNovo()) {
            estoqueInicial.setEnabled(false);
            estoqueInicial.setToolTipText("Para alterar o estoque, use \"Movimentar estoque\" na lista de produtos.");
        }
    }

    @Override
    protected Produto coletar() {
        produto.setNome(nome.getText());
        produto.setCodigoBarras(codigo.getText());
        produto.setDescricao(descricao.getText());
        Object cat = categoria.getEditor().getItem();
        produto.setCategoria(cat == null ? null : cat.toString());
        produto.setUnidade((UnidadeMedida) unidade.getSelectedItem());
        produto.setPrecoCusto(precoCusto.getValor());
        produto.setPrecoVenda(precoVenda.getValor());
        produto.setEstoqueMinimo(zeroSeVazio(lerDecimal(estoqueMinimo, "Estoque mínimo")));
        if (produto.isNovo()) {
            produto.setEstoqueAtual(zeroSeVazio(lerDecimal(estoqueInicial, "Estoque inicial")));
        }
        return produto;
    }

    private static BigDecimal zeroSeVazio(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    @Override
    protected Produto gravar(Produto objeto) {
        return servico.salvar(objeto);
    }
}
