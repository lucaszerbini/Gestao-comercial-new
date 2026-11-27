package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.LancamentoFinanceiro;
import br.com.gestaocomercial.model.Relatorios.ResumoFinanceiro;
import br.com.gestaocomercial.model.Relatorios.TotalCategoria;
import br.com.gestaocomercial.model.Relatorios.TotalDiario;
import br.com.gestaocomercial.model.TipoLancamento;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acesso à tabela {@code lancamentos_financeiros} e consultas de fluxo de caixa.
 */
public class LancamentoDao implements Dao<LancamentoFinanceiro> {

    /**
     * Cria o DAO de lançamentos financeiros.
     */
    public LancamentoDao() {
    }

    @Override
    public LancamentoFinanceiro inserir(Connection c, LancamentoFinanceiro l) throws SQLException {
        String sql = "INSERT INTO lancamentos_financeiros (tipo, categoria, descricao, valor, data_lancamento, pedido_id) "
                + "VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, l.getTipo().getCodigo());
            ps.setString(2, l.getCategoria());
            ps.setString(3, l.getDescricao());
            ps.setBigDecimal(4, l.getValor());
            JdbcUtil.setData(ps, 5, l.getData());
            JdbcUtil.setLong(ps, 6, l.getPedidoId());
            l.setId(JdbcUtil.executarInsert(ps));
        }
        return l;
    }

    /**
     * Altera um lançamento manual. Lançamentos gerados por venda não são alterados
     * (condição {@code pedido_id IS NULL} no próprio SQL).
     */
    @Override
    public boolean atualizar(Connection c, LancamentoFinanceiro l) throws SQLException {
        String sql = "UPDATE lancamentos_financeiros SET tipo=?, categoria=?, descricao=?, valor=?, data_lancamento=? "
                + "WHERE id=? AND pedido_id IS NULL";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, l.getTipo().getCodigo());
            ps.setString(2, l.getCategoria());
            ps.setString(3, l.getDescricao());
            ps.setBigDecimal(4, l.getValor());
            JdbcUtil.setData(ps, 5, l.getData());
            ps.setLong(6, l.getId());
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public Optional<LancamentoFinanceiro> buscarPorId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM lancamentos_financeiros WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Exclui um lançamento manual (os de venda são protegidos pelo próprio SQL).
     *
     * @param c  conexão
     * @param id lançamento
     * @return {@code true} se excluiu
     * @throws SQLException erro de banco
     */
    public boolean excluir(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE FROM lancamentos_financeiros WHERE id=? AND pedido_id IS NULL")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Retorna lançamentos do período, do mais recente ao mais antigo.
     *
     * @param c         conexão
     * @param inicio    data inicial (inclusive)
     * @param fim       data final (inclusive)
     * @param tipo      receita, despesa ou {@code null} para ambos
     * @param categoria trecho da categoria, ou vazio
     * @return lançamentos do período, do mais recente ao mais antigo
     * @throws SQLException erro de banco
     */
    public List<LancamentoFinanceiro> listar(Connection c, LocalDate inicio, LocalDate fim,
                                             TipoLancamento tipo, String categoria) throws SQLException {
        String sql = "SELECT * FROM lancamentos_financeiros WHERE data_lancamento BETWEEN ? AND ? "
                + "AND (? IS NULL OR tipo=?) AND categoria LIKE ? ORDER BY data_lancamento DESC, id DESC";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.setData(ps, 1, inicio);
            JdbcUtil.setData(ps, 2, fim);
            String codigo = tipo == null ? null : tipo.getCodigo();
            ps.setString(3, codigo);
            ps.setString(4, codigo);
            ps.setString(5, JdbcUtil.like(categoria));
            List<LancamentoFinanceiro> lista = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
            return lista;
        }
    }

    /**
     * Retorna totais de receitas e despesas.
     *
     * @param c      conexão
     * @param inicio data inicial
     * @param fim    data final
     * @return totais de receitas e despesas
     * @throws SQLException erro de banco
     */
    public ResumoFinanceiro resumo(Connection c, LocalDate inicio, LocalDate fim) throws SQLException {
        String sql = "SELECT COALESCE(SUM(CASE WHEN tipo='receita' THEN valor END),0) AS receitas, "
                + "COALESCE(SUM(CASE WHEN tipo='despesa' THEN valor END),0) AS despesas "
                + "FROM lancamentos_financeiros WHERE data_lancamento BETWEEN ? AND ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.setData(ps, 1, inicio);
            JdbcUtil.setData(ps, 2, fim);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new ResumoFinanceiro(inicio, fim, JdbcUtil.getDecimalOuZero(rs, "receitas"),
                        JdbcUtil.getDecimalOuZero(rs, "despesas"));
            }
        }
    }

    /**
     * Retorna receitas e despesas por dia (só dias com lançamentos).
     *
     * @param c      conexão
     * @param inicio data inicial
     * @param fim    data final
     * @return receitas e despesas por dia (só dias com lançamentos)
     * @throws SQLException erro de banco
     */
    public List<TotalDiario> diario(Connection c, LocalDate inicio, LocalDate fim) throws SQLException {
        String sql = "SELECT data_lancamento, "
                + "COALESCE(SUM(CASE WHEN tipo='receita' THEN valor END),0) AS receitas, "
                + "COALESCE(SUM(CASE WHEN tipo='despesa' THEN valor END),0) AS despesas "
                + "FROM lancamentos_financeiros WHERE data_lancamento BETWEEN ? AND ? "
                + "GROUP BY data_lancamento ORDER BY data_lancamento";
        List<TotalDiario> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.setData(ps, 1, inicio);
            JdbcUtil.setData(ps, 2, fim);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new TotalDiario(JdbcUtil.getData(rs, "data_lancamento"),
                            JdbcUtil.getDecimalOuZero(rs, "receitas"), JdbcUtil.getDecimalOuZero(rs, "despesas")));
                }
            }
        }
        return lista;
    }

    /**
     * Retorna totais por tipo e categoria, maiores primeiro.
     *
     * @param c      conexão
     * @param inicio data inicial
     * @param fim    data final
     * @return totais por tipo e categoria, maiores primeiro
     * @throws SQLException erro de banco
     */
    public List<TotalCategoria> porCategoria(Connection c, LocalDate inicio, LocalDate fim) throws SQLException {
        String sql = "SELECT tipo, categoria, SUM(valor) AS total, COUNT(*) AS qtd FROM lancamentos_financeiros "
                + "WHERE data_lancamento BETWEEN ? AND ? GROUP BY tipo, categoria ORDER BY tipo, total DESC";
        List<TotalCategoria> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            JdbcUtil.setData(ps, 1, inicio);
            JdbcUtil.setData(ps, 2, fim);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new TotalCategoria(TipoLancamento.deCodigo(rs.getString("tipo")),
                            rs.getString("categoria"), rs.getBigDecimal("total"), rs.getInt("qtd")));
                }
            }
        }
        return lista;
    }

    private LancamentoFinanceiro mapear(ResultSet rs) throws SQLException {
        LancamentoFinanceiro l = new LancamentoFinanceiro();
        l.setId(rs.getLong("id"));
        l.setTipo(TipoLancamento.deCodigo(rs.getString("tipo")));
        l.setCategoria(rs.getString("categoria"));
        l.setDescricao(rs.getString("descricao"));
        l.setValor(rs.getBigDecimal("valor"));
        l.setData(JdbcUtil.getData(rs, "data_lancamento"));
        l.setPedidoId(JdbcUtil.getLong(rs, "pedido_id"));
        l.setCriadoEm(JdbcUtil.getDataHora(rs, "criado_em"));
        return l;
    }
}
