package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.model.MovimentacaoEstoque;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Coluna.Formato;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Dialogos;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.ModeloTabela;
import br.com.gestaocomercial.view.componentes.Tabela;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;
import br.com.gestaocomercial.view.formularios.FormularioMovimentacao;
import br.com.gestaocomercial.view.formularios.FormularioProduto;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.Dimension;
import java.util.List;

/**
 * Catálogo de produtos e controle de estoque. Produtos com estoque no mínimo ou
 * abaixo aparecem em âmbar.
 *
 * @serial exclude
 */
public class TelaProdutos extends TelaCrudBase<Produto> {

    private JCheckBox somenteBaixo;

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     */
    public TelaProdutos(Servicos servicos) {
        super(servicos, "Produtos e estoque", "Catálogo, preços e movimentações de estoque");
        tabela.setCorDaLinha(p -> !p.isAtivo() ? Tema.TEXTO_2 : p.isEstoqueBaixo() ? Tema.AMBAR : null);
    }

    @Override
    protected List<Coluna<Produto>> colunas() {
        return List.of(
                Coluna.de("Código", Formato.TEXTO, Produto::getCodigoBarras, 130),
                Coluna.texto("Nome", Produto::getNome),
                Coluna.de("Categoria", Formato.TEXTO, Produto::getCategoria, 120),
                Coluna.de("Un", Formato.TEXTO, p -> p.getUnidade().getCodigo(), 40),
                Coluna.de("Preço venda", Formato.MOEDA, Produto::getPrecoVenda, 100),
                Coluna.de("Estoque", Formato.QUANTIDADE, Produto::getEstoqueAtual, 80),
                Coluna.de("Mínimo", Formato.QUANTIDADE, Produto::getEstoqueMinimo, 70),
                Coluna.de("Margem %", Formato.QUANTIDADE, Produto::getMargemPercentual, 80));
    }

    @Override
    protected void filtrosExtras(JPanel painel) {
        somenteBaixo = new JCheckBox("Só estoque baixo");
        somenteBaixo.setOpaque(false);
        somenteBaixo.addActionListener(e -> atualizar());
        painel.add(somenteBaixo);
    }

    @Override
    protected List<Produto> carregar(String texto, boolean incluirInativos) {
        if (somenteBaixo != null && somenteBaixo.isSelected()) {
            return servicos.produtos().listarEstoqueBaixo();
        }
        return servicos.produtos().listar(texto, incluirInativos);
    }

    @Override
    protected void novo() {
        Tarefa.executar(this, servicos.produtos()::listarCategorias, categorias ->
                new FormularioProduto(servicos.produtos(), null, categorias).exibir(this, "Novo produto")
                        .ifPresent(p -> {
                            Mensagens.sucesso(this, "Produto cadastrado: " + p.getNome());
                            atualizar();
                        }));
    }

    @Override
    protected void editar(Produto item) {
        if (!item.isAtivo()) {
            Mensagens.aviso(this, "Produto inativo não pode ser editado.");
            return;
        }
        Tarefa.executar(this, servicos.produtos()::listarCategorias, categorias ->
                new FormularioProduto(servicos.produtos(), item, categorias)
                        .exibir(this, "Editar produto").ifPresent(p -> atualizar()));
    }

    @Override
    protected void excluir(Produto item) {
        if (Mensagens.confirmar(this, "Inativar o produto " + item.getNome() + "?\nEle deixa de aparecer nas vendas.")) {
            Tarefa.executar(this, () -> {
                servicos.produtos().inativar(item.getId());
                return null;
            }, r -> atualizar());
        }
    }

    @Override
    protected void botoesExtras(JPanel painel) {
        JButton movimentar = Componentes.botao("Movimentar estoque");
        movimentar.addActionListener(e -> comSelecionado(p -> {
            if (!p.isAtivo()) {
                Mensagens.aviso(this, "Produto inativo.");
                return;
            }
            new FormularioMovimentacao(servicos.produtos(), p).exibir(this, "Movimentar estoque")
                    .ifPresent(atualizado -> atualizar());
        }));
        JButton historico = Componentes.botao("Histórico de estoque");
        historico.addActionListener(e -> comSelecionado(this::mostrarHistorico));
        painel.add(historico);
        painel.add(movimentar);
    }

    private void mostrarHistorico(Produto p) {
        Tarefa.executar(this, () -> servicos.produtos().historico(p.getId()), lista -> {
            ModeloTabela<MovimentacaoEstoque> modelo = new ModeloTabela<>(List.of(
                    Coluna.de("Data", Formato.DATA_HORA, MovimentacaoEstoque::getCriadoEm, 130),
                    Coluna.de("Tipo", Formato.TEXTO, m -> m.getTipo().getDescricao(), 80),
                    Coluna.de("Quantidade", Formato.QUANTIDADE, MovimentacaoEstoque::getQuantidade, 90),
                    Coluna.texto("Motivo", MovimentacaoEstoque::getMotivo)));
            modelo.setDados(lista);
            Tabela<MovimentacaoEstoque> t = new Tabela<>(modelo);
            t.setCorDaLinha(m -> switch (m.getTipo()) {
                case ENTRADA -> Tema.VERDE;
                case SAIDA -> Tema.VERMELHO;
                case AJUSTE -> Tema.AMBAR;
            });
            JScrollPane rolagem = Componentes.rolagem(t);
            rolagem.setPreferredSize(new Dimension(620, 340));
            Dialogos.mostrar(this, "Movimentações — " + p.getNome(), rolagem);
        });
    }
}
