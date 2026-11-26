package br.com.gestaocomercial.view.formularios;

import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.ItemPedido;
import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.service.EntregaService;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.view.componentes.CampoMoeda;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Coluna.Formato;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.ModeloTabela;
import br.com.gestaocomercial.view.componentes.PainelFormulario;
import br.com.gestaocomercial.view.componentes.Tabela;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Lançamento de um novo pedido.
 * <p>
 * Itens podem ser adicionados pelo leitor de código de barras (o leitor USB "digita"
 * o código e tecla Enter no campo de código) ou escolhendo o produto na lista.
 * A taxa de entrega pode ser digitada ou calculada pela distância até o cliente.
 * O total é recalculado pelo próprio objeto {@link Pedido} a cada alteração.
 * </p>
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class FormularioPedido extends FormularioBase<Pedido> {

    private static final String BALCAO = "Venda de balcão (sem cliente)";

    private final Servicos servicos;
    private final Pedido rascunho = new Pedido();
    private final JComboBox<Object> cliente = new JComboBox<>();
    private final JTextField codigo = Componentes.campo(14, "código de barras + Enter");
    private final JComboBox<Produto> produto = new JComboBox<>();
    private final JTextField quantidade = Componentes.campo(5, "1");
    private final ModeloTabela<ItemPedido> modeloItens = new ModeloTabela<>(List.of(
            Coluna.texto("Produto", ItemPedido::getProdutoNome),
            Coluna.de("Qtd", Formato.QUANTIDADE, ItemPedido::getQuantidade, 60),
            Coluna.de("Un", Formato.TEXTO, i -> i.getUnidade().getCodigo(), 40),
            Coluna.de("Preço", Formato.MOEDA, ItemPedido::getPrecoUnitario, 90),
            Coluna.de("Subtotal", Formato.MOEDA, ItemPedido::getSubtotal, 100)));
    private final Tabela<ItemPedido> tabelaItens = new Tabela<>(modeloItens);
    private final CampoMoeda desconto = Componentes.campoMoeda();
    private final CampoMoeda taxaEntrega = Componentes.campoMoeda();
    /** Painéis com campos, onde os erros de validação aparecem. */
    private final PainelFormulario topo = new PainelFormulario();
    private final PainelFormulario valores = new PainelFormulario();
    private final JLabel distancia = Componentes.rotulo(" ", 12, Tema.TEXTO_2, false);
    private final JTextField observacoes = Componentes.campo(30, "opcional");
    private final JLabel subtotal = Componentes.rotulo("R$ 0,00", 14, Tema.TEXTO, false);
    private final JLabel total = Componentes.rotulo("R$ 0,00", 20, Tema.AZUL, true);
    private EntregaService.Cotacao cotacao;

    /**
     * Monta o formulário com os campos preenchidos.
     *
     * @param servicos serviços (produtos, entrega, pedidos)
     * @param clientes clientes ativos para seleção
     * @param produtos produtos ativos para seleção
     */
    public FormularioPedido(Servicos servicos, List<Cliente> clientes, List<Produto> produtos) {
        this.servicos = servicos;
        removeAll();
        setLayout(new BorderLayout(0, 12));

        cliente.addItem(BALCAO);
        clientes.forEach(cliente::addItem);
        produtos.forEach(produto::addItem);
        produto.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                String texto = v instanceof Produto p ? p.getNome() + " — " + Formatos.moeda(p.getPrecoVenda())
                        + "  (estoque " + Formatos.quantidade(p.getEstoqueAtual()) + ")" : "";
                return super.getListCellRendererComponent(l, texto, i, s, f);
            }
        });
        cliente.addActionListener(e -> {
            cotacao = null;
            distancia.setText(" ");
        });


        topo.adicionar("Cliente", cliente);
        add(topo, BorderLayout.NORTH);
        add(montarItens(), BorderLayout.CENTER);
        add(montarRodape(), BorderLayout.SOUTH);
        setPreferredSize(new Dimension(760, 560));

        codigo.addActionListener(e -> adicionarPorCodigo());
        DocumentListener recalculo = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { atualizarTotais(); }
            @Override public void removeUpdate(DocumentEvent e) { atualizarTotais(); }
            @Override public void changedUpdate(DocumentEvent e) { atualizarTotais(); }
        };
        desconto.getDocument().addDocumentListener(recalculo);
        taxaEntrega.getDocument().addDocumentListener(recalculo);
    }

    private JPanel montarItens() {
        JButton adicionar = Componentes.botaoPrimario("Adicionar");
        adicionar.addActionListener(e -> adicionarSelecionado());
        JButton remover = Componentes.botaoPerigo("Remover item");
        remover.addActionListener(e -> removerItem());

        JPanel entrada = new JPanel(new BorderLayout(8, 0));
        entrada.setOpaque(false);
        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        esquerda.setOpaque(false);
        esquerda.add(Componentes.rotulo("Código:", 12, Tema.TEXTO_2, false));
        esquerda.add(codigo);
        esquerda.add(Componentes.rotulo("ou produto:", 12, Tema.TEXTO_2, false));
        entrada.add(esquerda, BorderLayout.WEST);
        entrada.add(produto, BorderLayout.CENTER);
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        direita.setOpaque(false);
        direita.add(Componentes.rotulo("Qtd:", 12, Tema.TEXTO_2, false));
        direita.add(quantidade);
        direita.add(adicionar);
        entrada.add(direita, BorderLayout.EAST);

        JPanel painel = new JPanel(new BorderLayout(0, 8));
        painel.setOpaque(false);
        painel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Tema.BORDA), "Itens"));
        painel.add(entrada, BorderLayout.NORTH);
        painel.add(Componentes.rolagem(tabelaItens), BorderLayout.CENTER);
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        acoes.setOpaque(false);
        acoes.add(remover);
        painel.add(acoes, BorderLayout.SOUTH);
        return painel;
    }

    private JPanel montarRodape() {
        JButton calcular = Componentes.botao("Calcular pela distância");
        calcular.addActionListener(e -> calcularTaxa());
        JPanel linhaTaxa = new JPanel(new BorderLayout(8, 0));
        linhaTaxa.setOpaque(false);
        linhaTaxa.add(taxaEntrega, BorderLayout.WEST);
        linhaTaxa.add(calcular, BorderLayout.CENTER);
        linhaTaxa.add(distancia, BorderLayout.EAST);


        valores.adicionar("Desconto (R$)", desconto);
        valores.adicionar("Taxa de entrega (R$)", linhaTaxa);
        valores.adicionar("Observações", observacoes);

        JPanel totais = new JPanel(new GridLayout(4, 1, 0, 2));
        totais.setOpaque(false);
        totais.add(Componentes.rotulo("Subtotal", 11, Tema.TEXTO_2, false));
        totais.add(subtotal);
        totais.add(Componentes.rotulo("Total", 11, Tema.TEXTO_2, false));
        totais.add(total);
        totais.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 8));

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setOpaque(false);
        rodape.add(valores, BorderLayout.CENTER);
        rodape.add(totais, BorderLayout.EAST);
        return rodape;
    }

    private void adicionarPorCodigo() {
        String lido = codigo.getText();
        if (Formatos.vazio(lido)) {
            return;
        }
        Tarefa.executar(this, () -> servicos.produtos().buscarPorCodigoBarras(lido), encontrado -> {
            if (encontrado.isEmpty()) {
                Mensagens.aviso(this, "Nenhum produto ativo com o código " + lido + ".");
            } else {
                adicionar(encontrado.get());
            }
            codigo.setText("");
            codigo.requestFocusInWindow();
        });
    }

    private void adicionarSelecionado() {
        Produto p = (Produto) produto.getSelectedItem();
        if (p == null) {
            Mensagens.aviso(this, "Selecione um produto.");
            return;
        }
        adicionar(p);
    }

    private void adicionar(Produto p) {
        try {
            BigDecimal qtd = Optional.ofNullable(Formatos.decimal(quantidade.getText(), "Quantidade"))
                    .orElse(BigDecimal.ONE);
            if (qtd.signum() <= 0) {
                throw new ValidacaoException("Quantidade: deve ser maior que zero.");
            }
            if (!p.getUnidade().isFracionavel() && qtd.stripTrailingZeros().scale() > 0) {
                throw new ValidacaoException("A unidade " + p.getUnidade().getCodigo() + " não aceita quantidade fracionada.");
            }
            BigDecimal jaNoPedido = rascunho.getItens().stream()
                    .filter(i -> i.getProdutoId().equals(p.getId()))
                    .map(ItemPedido::getQuantidade).findFirst().orElse(BigDecimal.ZERO);
            if (jaNoPedido.add(qtd).compareTo(p.getEstoqueAtual()) > 0) {
                throw new RegraNegocioException("Estoque insuficiente para \"" + p.getNome() + "\". Disponível: "
                        + Formatos.quantidade(p.getEstoqueAtual()));
            }
            rascunho.adicionarItem(p, qtd);
            modeloItens.setDados(rascunho.getItens());
            quantidade.setText("");
            atualizarTotais();
        } catch (RuntimeException e) {
            Mensagens.erro(this, e);
        }
    }

    private void removerItem() {
        int linha = tabelaItens.getSelectedRow();
        if (linha < 0) {
            Mensagens.aviso(this, "Selecione o item a remover.");
            return;
        }
        rascunho.removerItem(tabelaItens.convertRowIndexToModel(linha));
        modeloItens.setDados(rascunho.getItens());
        atualizarTotais();
    }

    private void calcularTaxa() {
        if (!(cliente.getSelectedItem() instanceof Cliente c)) {
            Mensagens.aviso(this, "Selecione um cliente para calcular a entrega.");
            return;
        }
        Tarefa.executar(this, () -> servicos.entrega().calcularTaxa(c), r -> {
            cotacao = r;
            taxaEntrega.setValor(r.taxa());
            distancia.setText(Formatos.quantidade(r.distanciaKm()) + " km em linha reta");
        });
    }

    private void atualizarTotais() {
        subtotal.setText(Formatos.moeda(rascunho.getSubtotal()));
        try {
            rascunho.setDesconto(desconto.getValor());
            rascunho.setTaxaEntrega(taxaEntrega.getValor());
            total.setText(Formatos.moeda(rascunho.getTotal()));
            total.setForeground(rascunho.getTotal().signum() < 0 ? Tema.VERMELHO : Tema.AZUL);
        } catch (RuntimeException e) {
            total.setText("—");
        }
    }

    @Override
    protected List<PainelFormulario> paineisDeCampos() {
        return List.of(topo, valores);
    }

    @Override
    protected Pedido coletar() {
        rascunho.setClienteId(cliente.getSelectedItem() instanceof Cliente c ? c.getId() : null);
        rascunho.setDesconto(desconto.getValor());
        rascunho.setTaxaEntrega(taxaEntrega.getValor());
        boolean taxaCalculada = cotacao != null && cotacao.taxa().compareTo(rascunho.getTaxaEntrega()) == 0;
        rascunho.setDistanciaKm(taxaCalculada ? cotacao.distanciaKm() : null);
        rascunho.setObservacoes(observacoes.getText());
        rascunho.validarOuLancar();
        return rascunho;
    }

    @Override
    protected Pedido gravar(Pedido objeto) {
        return servicos.pedidos().criar(objeto);
    }

    @Override
    protected String rotuloSalvar() {
        return "Registrar pedido";
    }
}
