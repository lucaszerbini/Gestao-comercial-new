package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.dao.LancamentoDao;
import br.com.gestaocomercial.exception.RegistroNaoEncontradoException;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.LancamentoFinanceiro;
import br.com.gestaocomercial.model.Relatorios.ResumoFinanceiro;
import br.com.gestaocomercial.model.Relatorios.TotalCategoria;
import br.com.gestaocomercial.model.Relatorios.TotalDiario;
import br.com.gestaocomercial.model.TipoLancamento;

import java.time.LocalDate;
import java.util.List;

/**
 * Regras do módulo financeiro: lançamentos manuais e relatórios de fluxo de caixa.
 * Lançamentos gerados por venda são somente leitura.
 */
public class FinanceiroService extends ServicoBase {

    private final LancamentoDao dao = new LancamentoDao();

    /**
     * Cria o serviço usando a fábrica de conexões informada.
     *
     * @param conexoes fábrica de conexões
     */
    public FinanceiroService(ConexaoFactory conexoes) {
        super(conexoes);
    }

    /**
     * Retorna lançamentos do período.
     *
     * @param inicio    data inicial
     * @param fim       data final
     * @param tipo      receita, despesa ou {@code null}
     * @param categoria trecho da categoria
     * @return lançamentos do período
     */
    public List<LancamentoFinanceiro> listar(LocalDate inicio, LocalDate fim, TipoLancamento tipo, String categoria) {
        validarPeriodo(inicio, fim);
        return consultar(c -> dao.listar(c, inicio, fim, tipo, categoria));
    }

    /**
     * Grava um lançamento manual (novo ou editado).
     *
     * @param l lançamento
     * @return lançamento gravado
     * @throws RegraNegocioException ao tentar editar um lançamento gerado por venda
     */
    public LancamentoFinanceiro salvar(LancamentoFinanceiro l) {
        l.validarOuLancar();
        return emTransacao(c -> {
            if (l.isNovo()) {
                l.setPedidoId(null);
                return dao.inserir(c, l);
            }
            LancamentoFinanceiro atual = dao.buscarPorId(c, l.getId())
                    .orElseThrow(() -> new RegistroNaoEncontradoException("Lançamento", l.getId()));
            if (atual.isGeradoPorVenda()) {
                throw new RegraNegocioException("Lançamentos gerados por venda não podem ser alterados.");
            }
            dao.atualizar(c, l);
            return l;
        });
    }

    /**
     * Exclui um lançamento manual.
     *
     * @param id lançamento manual a excluir
     * @throws RegraNegocioException se o lançamento for de venda
     */
    public void excluir(long id) {
        emTransacao(c -> {
            LancamentoFinanceiro l = dao.buscarPorId(c, id)
                    .orElseThrow(() -> new RegistroNaoEncontradoException("Lançamento", id));
            if (l.isGeradoPorVenda()) {
                throw new RegraNegocioException("Lançamento de venda não pode ser removido manualmente.\n"
                        + "Para estornar, registre uma despesa.");
            }
            dao.excluir(c, id);
            return null;
        });
    }

    /**
     * Retorna totais e saldo do período.
     *
     * @param inicio data inicial
     * @param fim    data final
     * @return totais e saldo do período
     */
    public ResumoFinanceiro resumo(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        return consultar(c -> dao.resumo(c, inicio, fim));
    }

    /**
     * Retorna receitas e despesas por dia.
     *
     * @param inicio data inicial
     * @param fim    data final
     * @return receitas e despesas por dia
     */
    public List<TotalDiario> diario(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        return consultar(c -> dao.diario(c, inicio, fim));
    }

    /**
     * Retorna totais por categoria.
     *
     * @param inicio data inicial
     * @param fim    data final
     * @return totais por categoria
     */
    public List<TotalCategoria> porCategoria(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        return consultar(c -> dao.porCategoria(c, inicio, fim));
    }

    /**
     * Confere se o período informado é válido.
     *
     * @param inicio data inicial
     * @param fim    data final
     * @throws ValidacaoException se faltar data ou o início for depois do fim
     */
    static void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null) {
            throw new ValidacaoException("Período: informe data inicial e final.");
        }
        if (inicio.isAfter(fim)) {
            throw new ValidacaoException("Período: a data inicial é posterior à final.");
        }
    }
}
