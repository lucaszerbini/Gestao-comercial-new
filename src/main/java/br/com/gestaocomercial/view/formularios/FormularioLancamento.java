package br.com.gestaocomercial.view.formularios;

import br.com.gestaocomercial.model.LancamentoFinanceiro;
import br.com.gestaocomercial.model.TipoLancamento;
import br.com.gestaocomercial.service.FinanceiroService;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.view.componentes.CampoMoeda;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mascara;

import javax.swing.JComboBox;
import javax.swing.JTextField;

/**
 * Cadastro e edição de lançamento financeiro manual.
 *
 * @serial exclude
 */
public class FormularioLancamento extends FormularioBase<LancamentoFinanceiro> {

    private final FinanceiroService servico;
    private final LancamentoFinanceiro lancamento;

    private final JComboBox<TipoLancamento> tipo = new JComboBox<>(TipoLancamento.values());
    private final JTextField categoria = Componentes.campo(16, "ex.: Aluguel, Fornecedores");
    private final JTextField descricao = Componentes.campo(26, null);
    private final CampoMoeda valor = Componentes.campoMoeda();
    private final JTextField data = Componentes.campo(Mascara.DATA);

    /**
     * Monta o formulário com os campos preenchidos.
     *
     * @param servico   serviço financeiro
     * @param existente lançamento a editar, ou {@code null} para novo
     */
    public FormularioLancamento(FinanceiroService servico, LancamentoFinanceiro existente) {
        this.servico = servico;
        this.lancamento = existente != null ? existente : new LancamentoFinanceiro();
        form.adicionarPar("Tipo *", tipo, "Data *", data);
        form.adicionar("Categoria *", categoria);
        form.adicionar("Descrição *", descricao);
        form.adicionar("Valor *", valor);
        tipo.setSelectedItem(lancamento.getTipo() == null ? TipoLancamento.DESPESA : lancamento.getTipo());
        categoria.setText(lancamento.getCategoria());
        descricao.setText(lancamento.getDescricao());
        valor.setValor(lancamento.getValor());
        data.setText(Formatos.data(lancamento.getData()));
    }

    @Override
    protected LancamentoFinanceiro coletar() {
        lancamento.setTipo((TipoLancamento) tipo.getSelectedItem());
        lancamento.setCategoria(categoria.getText());
        lancamento.setDescricao(descricao.getText());
        lancamento.setValor(valor.getValor());
        lancamento.setData(lerData(data, "Data"));
        return lancamento;
    }

    @Override
    protected LancamentoFinanceiro gravar(LancamentoFinanceiro objeto) {
        return servico.salvar(objeto);
    }
}
