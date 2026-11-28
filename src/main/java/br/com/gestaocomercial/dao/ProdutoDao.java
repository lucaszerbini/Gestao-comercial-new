package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.UnidadeMedida;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acesso à tabela {@code produtos}.
 * <p>
 * O estoque é alterado apenas pelos métodos específicos ({@link #baixarEstoque},
 * {@link #somarEstoque}, {@link #definirEstoque}), nunca pelo {@link #atualizar}.
 * </p>
 */
public class ProdutoDao implements DaoCadastro<Produto> {

    /**
     * Cria o DAO de produtos.
     */
    public ProdutoDao() {
    }

    private static final String COLUNAS = "id, nome, descricao, codigo_barras, preco_custo, preco_venda, "
            + "estoque_atual, estoque_minimo, unidade, categoria, ativo, criado_em, atualizado_em";

    @Override
    public Produto inserir(Connection c, Produto p) throws SQLException {
        String sql = "INSERT INTO produtos (nome, descricao, codigo_barras, preco_custo, preco_venda, "
                + "estoque_minimo, unidade, categoria, estoque_atual) VALUES (?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            int i = preencher(ps, p);
            ps.setBigDecimal(i, p.getEstoqueAtual());
            p.setId(JdbcUtil.executarInsert(ps));
        }
        return p;
    }

    @Override
    public boolean atualizar(Connection c, Produto p) throws SQLException {
        String sql = "UPDATE produtos SET nome=?, descricao=?, codigo_barras=?, preco_custo=?, preco_venda=?, "
                + "estoque_minimo=?, unidade=?, categoria=? WHERE id=? AND ativo=1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int i = preencher(ps, p);
            ps.setLong(i, p.getId());
            return ps.executeUpdate() == 1;
        }
    }

    private int preencher(PreparedStatement ps, Produto p) throws SQLException {
        int i = 1;
        ps.setString(i++, p.getNome());
        ps.setString(i++, p.getDescricao());
        ps.setString(i++, p.getCodigoBarras());
        ps.setBigDecimal(i++, p.getPrecoCusto());
        ps.setBigDecimal(i++, p.getPrecoVenda());
        ps.setBigDecimal(i++, p.getEstoqueMinimo());
        ps.setString(i++, p.getUnidade().getCodigo());
        ps.setString(i++, p.getCategoria());
        return i;
    }

    @Override
    public Optional<Produto> buscarPorId(Connection c, long id) throws SQLException {
        return buscarUm(c, "SELECT " + COLUNAS + " FROM produtos WHERE id=?", id);
    }

    /**
     * Retorna produto ativo com esse código, se houver.
     *
     * @param c      conexão
     * @param codigo código de barras lido ou digitado
     * @return produto ativo com esse código, se houver
     * @throws SQLException erro de banco
     */
    public Optional<Produto> buscarPorCodigoBarras(Connection c, String codigo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUNAS + " FROM produtos WHERE codigo_barras=? AND ativo=1")) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Confere se o código já pertence a outro produto (ativo ou não; a coluna é UNIQUE).
     *
     * @param c          conexão
     * @param codigo     código de barras
     * @param ignorarId  id do próprio produto em edição, ou {@code null}
     * @return {@code true} se já existe
     * @throws SQLException erro de banco
     */
    public boolean codigoEmUso(Connection c, String codigo, Long ignorarId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM produtos WHERE codigo_barras=? AND id <> ?")) {
            ps.setString(1, codigo);
            ps.setLong(2, ignorarId == null ? -1 : ignorarId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Optional<Produto> buscarUm(Connection c, String sql, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Produto> listar(Connection c, String busca, boolean incluirInativos) throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM produtos WHERE (ativo=1 OR ?) "
                + "AND (nome LIKE ? OR codigo_barras LIKE ? OR categoria LIKE ?) ORDER BY nome LIMIT 1000";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            String termo = JdbcUtil.like(busca);
            ps.setBoolean(1, incluirInativos);
            ps.setString(2, termo);
            ps.setString(3, termo);
            ps.setString(4, termo);
            return lista(ps);
        }
    }

    /**
     * Retorna produtos ativos com estoque menor ou igual ao mínimo.
     *
     * @param c conexão
     * @return produtos ativos com estoque menor ou igual ao mínimo
     * @throws SQLException erro de banco
     */
    public List<Produto> listarEstoqueBaixo(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS
                + " FROM produtos WHERE ativo=1 AND estoque_atual <= estoque_minimo ORDER BY nome")) {
            return lista(ps);
        }
    }

    /**
     * Retorna número de produtos ativos com estoque baixo.
     *
     * @param c conexão
     * @return número de produtos ativos com estoque baixo
     * @throws SQLException erro de banco
     */
    public int contarEstoqueBaixo(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM produtos WHERE ativo=1 AND estoque_atual <= estoque_minimo");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /**
     * Retorna categorias já usadas, para sugerir no cadastro.
     *
     * @param c conexão
     * @return categorias já usadas, para sugerir no cadastro
     * @throws SQLException erro de banco
     */
    public List<String> listarCategorias(Connection c) throws SQLException {
        List<String> categorias = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT DISTINCT categoria FROM produtos WHERE categoria IS NOT NULL ORDER BY categoria");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categorias.add(rs.getString(1));
            }
        }
        return categorias;
    }

    /**
     * Retorna próximo número sequencial para gerar código interno (maior id + 1).
     *
     * @param c conexão
     * @return próximo número sequencial para gerar código interno (maior id + 1)
     * @throws SQLException erro de banco
     */
    public long proximoSequencial(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COALESCE(MAX(id), 0) + 1 FROM produtos");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    @Override
    public boolean inativar(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE produtos SET ativo=0 WHERE id=? AND ativo=1")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Baixa estoque de forma atômica: a condição {@code estoque_atual >= ?} é avaliada
     * pelo próprio banco no momento do UPDATE. Se dois computadores venderem a última
     * unidade ao mesmo tempo, só um consegue; o outro recebe {@code false}.
     *
     * @param c          conexão (dentro de transação)
     * @param id         produto
     * @param quantidade quantidade a baixar
     * @return {@code true} se havia estoque e a baixa foi feita
     * @throws SQLException erro de banco
     */
    public boolean baixarEstoque(Connection c, long id, BigDecimal quantidade) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE produtos SET estoque_atual = estoque_atual - ? "
                + "WHERE id=? AND ativo=1 AND estoque_atual >= ?")) {
            ps.setBigDecimal(1, quantidade);
            ps.setLong(2, id);
            ps.setBigDecimal(3, quantidade);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Soma quantidade ao estoque (entrada ou estorno de cancelamento).
     *
     * @param c          conexão
     * @param id         produto
     * @param quantidade quantidade a somar (entrada ou estorno)
     * @throws SQLException erro de banco
     */
    public void somarEstoque(Connection c, long id, BigDecimal quantidade) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE produtos SET estoque_atual = estoque_atual + ? WHERE id=?")) {
            ps.setBigDecimal(1, quantidade);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    /**
     * Define o estoque com o valor do inventário (ajuste).
     *
     * @param c          conexão
     * @param id         produto
     * @param quantidade novo estoque (ajuste de inventário)
     * @throws SQLException erro de banco
     */
    public void definirEstoque(Connection c, long id, BigDecimal quantidade) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE produtos SET estoque_atual = ? WHERE id=? AND ativo=1")) {
            ps.setBigDecimal(1, quantidade);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private List<Produto> lista(PreparedStatement ps) throws SQLException {
        List<Produto> lista = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    private Produto mapear(ResultSet rs) throws SQLException {
        Produto p = new Produto();
        p.setId(rs.getLong("id"));
        p.setNome(rs.getString("nome"));
        p.setDescricao(rs.getString("descricao"));
        p.setCodigoBarras(rs.getString("codigo_barras"));
        p.setPrecoCusto(rs.getBigDecimal("preco_custo"));
        p.setPrecoVenda(rs.getBigDecimal("preco_venda"));
        p.setEstoqueAtual(rs.getBigDecimal("estoque_atual"));
        p.setEstoqueMinimo(rs.getBigDecimal("estoque_minimo"));
        p.setUnidade(UnidadeMedida.deCodigo(rs.getString("unidade")));
        p.setCategoria(rs.getString("categoria"));
        p.setAtivo(rs.getBoolean("ativo"));
        p.setCriadoEm(JdbcUtil.getDataHora(rs, "criado_em"));
        p.setAtualizadoEm(JdbcUtil.getDataHora(rs, "atualizado_em"));
        return p;
    }
}
