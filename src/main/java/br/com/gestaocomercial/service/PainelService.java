package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.dao.LancamentoDao;
import br.com.gestaocomercial.dao.PedidoDao;
import br.com.gestaocomercial.dao.ProdutoDao;
import br.com.gestaocomercial.model.Relatorios.Painel;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Indicadores do painel inicial, lidos em uma única conexão.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class PainelService extends ServicoBase {

    private final LancamentoDao lancamentoDao = new LancamentoDao();
    private final ProdutoDao produtoDao = new ProdutoDao();
    private final PedidoDao pedidoDao = new PedidoDao();

    /**
     * Cria o serviço usando a fábrica de conexões informada.
     *
     * @param conexoes fábrica de conexões
     */
    public PainelService(ConexaoFactory conexoes) {
        super(conexoes);
    }

    /**
     * Retorna indicadores do mês atual.
     *
     * @return indicadores do mês atual
     */
    public Painel carregar() {
        YearMonth mes = YearMonth.now();
        LocalDate inicio = mes.atDay(1);
        LocalDate fim = mes.atEndOfMonth();
        return consultar(c -> new Painel(
                lancamentoDao.resumo(c, inicio, fim),
                produtoDao.contarEstoqueBaixo(c),
                lancamentoDao.diario(c, inicio, fim),
                pedidoDao.contarPorStatus(c),
                pedidoDao.listar(c, new PedidoDao.Filtro(null, null, null, null, 8))));
    }
}
