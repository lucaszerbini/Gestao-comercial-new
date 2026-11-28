package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.MovimentacaoEstoque;
import br.com.gestaocomercial.model.TipoMovimentacao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Acesso à tabela {@code movimentacoes_estoque}. Movimentações são apenas inseridas
 * e consultadas: o histórico não é editável.
 */
public class MovimentacaoDao {

    /**
     * Cria o DAO de movimentações de estoque.
     */
    public MovimentacaoDao() {
    }

    /**
     * Retorna a movimentação com id.
     *
     * @param c conexão (dentro da mesma transação que altera o estoque)
     * @param m movimentação
     * @return a movimentação com id
     * @throws SQLException erro de banco
     */
    public MovimentacaoEstoque inserir(Connection c, MovimentacaoEstoque m) throws SQLException {
        String sql = "INSERT INTO movimentacoes_estoque (produto_id, tipo, quantidade, motivo, pedido_id) "
                + "VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, m.getProdutoId());
            ps.setString(2, m.getTipo().getCodigo());
            ps.setBigDecimal(3, m.getQuantidade());
            ps.setString(4, m.getMotivo());
            JdbcUtil.setLong(ps, 5, m.getPedidoId());
            m.setId(JdbcUtil.executarInsert(ps));
        }
        return m;
    }

    /**
     * Retorna movimentações do produto, da mais recente para a mais antiga.
     *
     * @param c         conexão
     * @param produtoId produto
     * @param limite    quantidade máxima de registros
     * @return movimentações do produto, da mais recente para a mais antiga
     * @throws SQLException erro de banco
     */
    public List<MovimentacaoEstoque> listarPorProduto(Connection c, long produtoId, int limite) throws SQLException {
        String sql = "SELECT m.*, p.nome AS produto_nome FROM movimentacoes_estoque m "
                + "JOIN produtos p ON p.id = m.produto_id WHERE m.produto_id=? ORDER BY m.criado_em DESC, m.id DESC LIMIT ?";
        List<MovimentacaoEstoque> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, produtoId);
            ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MovimentacaoEstoque m = new MovimentacaoEstoque();
                    m.setId(rs.getLong("id"));
                    m.setProdutoId(rs.getLong("produto_id"));
                    m.setProdutoNome(rs.getString("produto_nome"));
                    m.setTipo(TipoMovimentacao.deCodigo(rs.getString("tipo")));
                    m.setQuantidade(rs.getBigDecimal("quantidade"));
                    m.setMotivo(rs.getString("motivo"));
                    m.setPedidoId(JdbcUtil.getLong(rs, "pedido_id"));
                    m.setCriadoEm(JdbcUtil.getDataHora(rs, "criado_em"));
                    lista.add(m);
                }
            }
        }
        return lista;
    }
}
