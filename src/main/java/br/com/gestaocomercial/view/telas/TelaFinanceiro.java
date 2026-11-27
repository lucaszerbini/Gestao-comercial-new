package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.model.LancamentoFinanceiro;
import br.com.gestaocomercial.model.Relatorios.ResumoFinanceiro;
import br.com.gestaocomercial.model.Relatorios.TotalCategoria;
import br.com.gestaocomercial.model.TipoLancamento;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Coluna.Formato;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mascara;
import br.com.gestaocomercial.view.componentes.Dialogos;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.ModeloTabela;
import br.com.gestaocomercial.view.componentes.Tabela;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;
import br.com.gestaocomercial.view.formularios.FormularioLancamento;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Fluxo de caixa: lançamentos por período, totais e resumo por categoria.
 * A busca filtra por categoria. Receitas de vendas são geradas pelos pedidos entregues.
 *
 * @serial exclude
 */
public class TelaFinanceiro extends TelaCrudBase<LancamentoFinanceiro> {

    private JTextField inicio;
    private JTextField fim;
    private JComboBox<Object> tipo;
    private JLabel receitas;
    private JLabel despesas;
    private JLabel saldo;

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     */
    public TelaFinanceiro(Servicos servicos) {
        super(servicos, "Financeiro", "Receitas, despesas e fluxo de caixa por período");
        tabela.setCorDaLinha(l -> l.getTipo() == TipoLancamento.RECEITA ? Tema.VERDE : Tema.VERMELHO);
    }

    @Override
    protected List<Coluna<LancamentoFinanceiro>> colunas() {
        return List.of(
                Coluna.de("Data", Formato.DATA, LancamentoFinanceiro::getData, 100),
                Coluna.de("Tipo", Formato.TEXTO, l -> l.getTipo().getDescricao(), 80),
                Coluna.de("Categoria", Formato.TEXTO, LancamentoFinanceiro::getCategoria, 130),
                Coluna.texto("Descrição", LancamentoFinanceiro::getDescricao),
                Coluna.de("Valor", Formato.MOEDA, LancamentoFinanceiro::getValor, 110),
                Coluna.de("Origem", Formato.TEXTO, l -> l.isGeradoPorVenda() ? "Pedido #" + l.getPedidoId() : "Manual", 100));
    }

    @Override
    protected boolean permiteInativos() {
        return false;
    }

    @Override
    protected void filtrosExtras(JPanel painel) {
        YearMonth mes = YearMonth.now();
        inicio = Componentes.campo(Mascara.DATA);
        fim = Componentes.campo(Mascara.DATA);
        inicio.setText(Formatos.data(mes.atDay(1)));
        fim.setText(Formatos.data(mes.atEndOfMonth()));
        tipo = new JComboBox<>(new Object[]{"Receitas e despesas", TipoLancamento.RECEITA, TipoLancamento.DESPESA});
        tipo.addActionListener(e -> atualizar());
        inicio.addActionListener(e -> atualizar());
        fim.addActionListener(e -> atualizar());
        painel.add(Componentes.rotulo("De", 12, Tema.TEXTO_2, false));
        painel.add(inicio);
        painel.add(Componentes.rotulo("até", 12, Tema.TEXTO_2, false));
        painel.add(fim);
        painel.add(tipo);
    }

    @Override
    protected List<LancamentoFinanceiro> carregar(String texto, boolean incluirInativos) {
        LocalDate de = Formatos.data(inicio.getText(), "Data inicial");
        LocalDate ate = Formatos.data(fim.getText(), "Data final");
        TipoLancamento t = tipo.getSelectedItem() instanceof TipoLancamento tl ? tl : null;
        ResumoFinanceiro resumo = servicos.financeiro().resumo(de, ate);
        javax.swing.SwingUtilities.invokeLater(() -> mostrarResumo(resumo));
        return servicos.financeiro().listar(de, ate, t, texto);
    }

    private void mostrarResumo(ResumoFinanceiro r) {
        receitas.setText("Receitas: " + Formatos.moeda(r.totalReceitas()));
        despesas.setText("Despesas: " + Formatos.moeda(r.totalDespesas()));
        saldo.setText("Saldo: " + Formatos.moeda(r.saldo()));
        saldo.setForeground(r.saldo().signum() < 0 ? Tema.VERMELHO : Tema.AZUL);
    }

    @Override
    protected JComponent rodape() {
        receitas = Componentes.rotulo("Receitas: —", 14, Tema.VERDE, true);
        despesas = Componentes.rotulo("Despesas: —", 14, Tema.VERMELHO, true);
        saldo = Componentes.rotulo("Saldo: —", 14, Tema.AZUL, true);
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 24, 0));
        p.setOpaque(false);
        p.add(receitas);
        p.add(despesas);
        p.add(saldo);
        return p;
    }

    @Override
    protected String rotuloNovo() {
        return "Novo lançamento";
    }

    @Override
    protected String rotuloExcluir() {
        return "Excluir";
    }

    @Override
    protected void novo() {
        new FormularioLancamento(servicos.financeiro(), null).exibir(this, "Novo lançamento")
                .ifPresent(l -> atualizar());
    }

    @Override
    protected void editar(LancamentoFinanceiro item) {
        if (item.isGeradoPorVenda()) {
            Mensagens.aviso(this, "Este lançamento foi gerado pelo pedido #" + item.getPedidoId()
                    + " e não pode ser alterado.");
            return;
        }
        new FormularioLancamento(servicos.financeiro(), item).exibir(this, "Editar lançamento")
                .ifPresent(l -> atualizar());
    }

    @Override
    protected void excluir(LancamentoFinanceiro item) {
        if (Mensagens.confirmar(this, "Excluir o lançamento \"" + item.getDescricao() + "\"?")) {
            Tarefa.executar(this, () -> {
                servicos.financeiro().excluir(item.getId());
                return null;
            }, r -> atualizar());
        }
    }

    @Override
    protected void botoesExtras(JPanel painel) {
        JButton categorias = Componentes.botao("Resumo por categoria");
        categorias.addActionListener(e -> {
            LocalDate de = Formatos.data(inicio.getText(), "Data inicial");
            LocalDate ate = Formatos.data(fim.getText(), "Data final");
            Tarefa.executar(this, () -> servicos.financeiro().porCategoria(de, ate), this::mostrarCategorias);
        });
        painel.add(categorias);
    }

    private void mostrarCategorias(List<TotalCategoria> totais) {
        ModeloTabela<TotalCategoria> modelo = new ModeloTabela<>(List.of(
                Coluna.de("Tipo", Formato.TEXTO, t -> t.tipo().getDescricao(), 80),
                Coluna.texto("Categoria", TotalCategoria::categoria),
                Coluna.de("Lançamentos", Formato.NUMERO, t -> (long) t.quantidade(), 90),
                Coluna.de("Total", Formato.MOEDA, TotalCategoria::total, 120)));
        modelo.setDados(totais);
        Tabela<TotalCategoria> t = new Tabela<>(modelo);
        t.setCorDaLinha(c -> c.tipo() == TipoLancamento.RECEITA ? Tema.VERDE : Tema.VERMELHO);
        JScrollPane rolagem = Componentes.rolagem(t);
        rolagem.setPreferredSize(new Dimension(520, 300));
        Dialogos.mostrar(this, "Resumo por categoria", rolagem);
    }
}
