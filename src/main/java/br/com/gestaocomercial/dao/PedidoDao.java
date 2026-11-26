package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.ItemPedido;
import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.model.Relatorios.PedidosPorStatus;
import br.com.gestaocomercial.model.Relatorios.ResumoVendas;
import br.com.gestaocomercial.model.StatusPedido;
import br.com.gestaocomercial.model.UnidadeMedida;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Acesso às tabelas {@code pedidos} e {@code itens_pedido}.
 * O pedido é sempre lido junto com os seus itens, porque o total é calculado a partir deles.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class PedidoDao implements Dao<Pedido> {

    /**
     * Cria o DAO de pedidos.
     */
    public PedidoDao() {
    }

    private static final String SELECT_PEDIDO = "SELECT p.*, cl.nome AS cliente_nome FROM pedidos p "
            + "LEFT JOIN clientes cl ON cl.id = p.cliente_id ";

    /**
     * Filtros da listagem de pedidos. Campos {@code null} são ignorados.
     *
     * @param status    status desejado
     * @param clienteId cliente
     * @param inicio    data inicial (inclusive)
     * @param fim       data final (inclusive)
     * @param limite    máximo de pedidos
     */
    public record Filtro(StatusPedido status, Long clienteId, LocalDate inicio, LocalDate fim, int limite) {
    }

    @Override
    public Pedido inserir(Connection c, Pedido pedido) throws SQLException {
        String sql = "INSERT INTO pedidos (cliente_id, status, subtotal, desconto, taxa_entrega, distancia_km, "
                + "total, observacoes) VALUES (?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            JdbcUtil.setLong(ps, 1, pedido.getClienteId());
            ps.setString(2, pedido.getStatus().getCodigo());
            ps.setBigDecimal(3, pedido.getSubtotal());
            ps.setBigDecimal(4, pedido.getDesconto());
            ps.setBigDecimal(5, pedido.getTaxaEntrega());
            JdbcUtil.setDecimal(ps, 6, pedido.getDistanciaKm());
            ps.setBigDecimal(7, pedido.getTotal());
            ps.setString(8, pedido.getObservacoes());
            pedido.setId(JdbcUtil.executarInsert(ps));
        }
        String sqlItem = "INSERT INTO itens_pedido (pedido_id, produto_id, quantidade, preco_unitario, subtotal) "
                + "VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sqlItem)) {
            for (ItemPedido item : pedido.getItens()) {
                ps.setLong(1, pedido.getId());
                ps.setLong(2, item.getProdutoId());
                ps.setBigDecimal(3, item.getQuantidade());
                ps.setBigDecimal(4, item.getPrecoUnitario());
                ps.setBigDecimal(5, item.getSubtotal());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        return pedido;
    }

    /**
     * Grava status e observações. Itens e valores não mudam depois de criado o pedido.
     */
    @Override
    public boolean atualizar(Connection c, Pedido pedido) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE pedidos SET status=?, observacoes=? WHERE id=?")) {
            ps.setString(1, pedido.getStatus().getCodigo());
            ps.setString(2, pedido.getObservacoes());
            ps.setLong(3, pedido.getId());
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public Optional<Pedido> buscarPorId(Connection c, long id) throws SQLException {
        return buscar(c, SELECT_PEDIDO + "WHERE p.id=?", id);
    }

    /**
     * Lê o pedido e <strong>trava a linha</strong> ({@code SELECT ... FOR UPDATE}) até o fim da transação.
     * Impede que dois computadores mudem o status do mesmo pedido ao mesmo tempo
     * (ex.: dois cancelamentos devolvendo o estoque em dobro).
     *
     * @param c  conexão com transação aberta
     * @param id pedido
     * @return pedido travado, se existir
     * @throws SQLException erro de banco
     */
    public Optional<Pedido> buscarParaAtualizar(Connection c, long id) throws SQLException {
        return buscar(c, SELECT_PEDIDO + "WHERE p.id=? FOR UPDATE OF p", id);
    }

    private Optional<Pedido> buscar(Connection c, String sql, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            List<Pedido> pedidos = lista(c, ps);
            return pedidos.isEmpty() ? Optional.empty() : Optional.of(pedidos.get(0));
        }
    }

    /**
     * Retorna pedidos com itens, do mais recente ao mais antigo.
     *
     * @param c      conexão
     * @param filtro filtros opcionais
     * @return pedidos com itens, do mais recente ao mais antigo
     * @throws SQLException erro de banco
     */
    public List<Pedido> listar(Connection c, Filtro filtro) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_PEDIDO).append("WHERE 1=1 ");
        List<Object> args = new ArrayList<>();
        if (filtro.status() != null) {
            sql.append("AND p.status=? ");
            args.add(filtro.status().getCodigo());
        }
        if (filtro.clienteId() != null) {
            sql.append("AND p.cliente_id=? ");
            args.add(filtro.clienteId());
        }
        if (filtro.inicio() != null) {
            sql.append("AND p.criado_em >= ? ");
            args.add(java.sql.Date.valueOf(filtro.inicio()));
        }
        if (filtro.fim() != null) {
            sql.append("AND p.criado_em < ? ");
            args.add(java.sql.Date.valueOf(filtro.fim().plusDays(1)));
        }
        sql.append("ORDER BY p.criado_em DESC, p.id DESC LIMIT ?");
        args.add(filtro.limite());
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < args.size(); i++) {
                ps.setObject(i + 1, args.get(i));
            }
            return lista(c, ps);
        }
    }

    /**
     * Retorna totais de vendas do período.
     *
     * @param c      conexão
     * @param inicio data inicial
     * @param fim    data final
     * @return totais de vendas do período
     * @throws SQLException erro de banco
     */
    public ResumoVendas resumoVendas(Connection c, LocalDate inicio, LocalDate fim) throws SQLException {
        String sql = "SELECT COUNT(*) AS total, "
                + "COALESCE(SUM(status='entregue'),0) AS entregues, "
                + "COALESCE(SUM(status='cancelado'),0) AS cancelados, "
                + "COALESCE(SUM(CASE WHEN status='entregue' THEN total ELSE 0 END),0) AS receita "
                + "FROM pedidos WHERE criado_em >= ? AND criado_em < ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(inicio));
            ps.setDate(2, java.sql.Date.valueOf(fim.plusDays(1)));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new ResumoVendas(rs.getInt("total"), rs.getInt("entregues"), rs.getInt("cancelados"),
                        JdbcUtil.getDecimalOuZero(rs, "receita"));
            }
        }
    }

    /**
     * Retorna quantidade de pedidos em cada status (status sem pedidos aparecem com zero).
     *
     * @param c conexão
     * @return quantidade de pedidos em cada status (status sem pedidos aparecem com zero)
     * @throws SQLException erro de banco
     */
    public List<PedidosPorStatus> contarPorStatus(Connection c) throws SQLException {
        Map<StatusPedido, Integer> contagem = new LinkedHashMap<>();
        for (StatusPedido s : StatusPedido.values()) {
            contagem.put(s, 0);
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT status, COUNT(*) FROM pedidos GROUP BY status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                contagem.put(StatusPedido.deCodigo(rs.getString(1)), rs.getInt(2));
            }
        }
        List<PedidosPorStatus> lista = new ArrayList<>();
        contagem.forEach((s, n) -> lista.add(new PedidosPorStatus(s, n)));
        return lista;
    }

    private List<Pedido> lista(Connection c, PreparedStatement ps) throws SQLException {
        Map<Long, Pedido> pedidos = new LinkedHashMap<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Pedido p = mapear(rs);
                pedidos.put(p.getId(), p);
            }
        }
        carregarItens(c, pedidos);
        return new ArrayList<>(pedidos.values());
    }

    private void carregarItens(Connection c, Map<Long, Pedido> pedidos) throws SQLException {
        if (pedidos.isEmpty()) {
            return;
        }
        String marcadores = String.join(",", Collections.nCopies(pedidos.size(), "?"));
        String sql = "SELECT i.*, pr.nome AS produto_nome, pr.unidade FROM itens_pedido i "
                + "JOIN produtos pr ON pr.id = i.produto_id WHERE i.pedido_id IN (" + marcadores + ") ORDER BY i.id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            for (Long id : pedidos.keySet()) {
                ps.setLong(i++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemPedido item = new ItemPedido();
                    item.setId(rs.getLong("id"));
                    item.setProdutoId(rs.getLong("produto_id"));
                    item.setProdutoNome(rs.getString("produto_nome"));
                    item.setUnidade(UnidadeMedida.deCodigo(rs.getString("unidade")));
                    item.setQuantidade(rs.getBigDecimal("quantidade"));
                    item.setPrecoUnitario(rs.getBigDecimal("preco_unitario"));
                    pedidos.get(rs.getLong("pedido_id")).carregarItem(item);
                }
            }
        }
    }

    private Pedido mapear(ResultSet rs) throws SQLException {
        Pedido p = new Pedido();
        p.setId(rs.getLong("id"));
        p.setClienteId(JdbcUtil.getLong(rs, "cliente_id"));
        p.setClienteNome(rs.getString("cliente_nome"));
        p.setStatus(StatusPedido.deCodigo(rs.getString("status")));
        p.setDesconto(rs.getBigDecimal("desconto"));
        p.setTaxaEntrega(rs.getBigDecimal("taxa_entrega"));
        p.setDistanciaKm(rs.getBigDecimal("distancia_km"));
        p.setObservacoes(rs.getString("observacoes"));
        p.setCriadoEm(JdbcUtil.getDataHora(rs, "criado_em"));
        p.setAtualizadoEm(JdbcUtil.getDataHora(rs, "atualizado_em"));
        return p;
    }
}
