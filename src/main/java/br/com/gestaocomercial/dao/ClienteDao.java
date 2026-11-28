package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.Endereco;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acesso à tabela {@code clientes}.
 */
public class ClienteDao implements DaoCadastro<Cliente> {

    /**
     * Cria o DAO de clientes.
     */
    public ClienteDao() {
    }

    private static final String COLUNAS = "id, nome, telefone, email, documento, logradouro, numero, complemento, "
            + "bairro, cidade, estado, cep, latitude, longitude, total_pedidos, ativo, criado_em, atualizado_em";

    @Override
    public Cliente inserir(Connection c, Cliente cliente) throws SQLException {
        String sql = "INSERT INTO clientes (nome, telefone, email, documento, logradouro, numero, complemento, "
                + "bairro, cidade, estado, cep, latitude, longitude) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, cliente);
            cliente.setId(JdbcUtil.executarInsert(ps));
        }
        return cliente;
    }

    @Override
    public boolean atualizar(Connection c, Cliente cliente) throws SQLException {
        String sql = "UPDATE clientes SET nome=?, telefone=?, email=?, documento=?, logradouro=?, numero=?, "
                + "complemento=?, bairro=?, cidade=?, estado=?, cep=?, latitude=?, longitude=? WHERE id=? AND ativo=1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int i = preencher(ps, cliente);
            ps.setLong(i, cliente.getId());
            return ps.executeUpdate() == 1;
        }
    }

    private int preencher(PreparedStatement ps, Cliente cl) throws SQLException {
        Endereco e = cl.getEndereco();
        int i = 1;
        ps.setString(i++, cl.getNome());
        ps.setString(i++, cl.getTelefone());
        ps.setString(i++, cl.getEmail());
        ps.setString(i++, cl.getDocumento());
        ps.setString(i++, e.getLogradouro());
        ps.setString(i++, e.getNumero());
        ps.setString(i++, e.getComplemento());
        ps.setString(i++, e.getBairro());
        ps.setString(i++, e.getCidade());
        ps.setString(i++, e.getEstado());
        ps.setString(i++, e.getCep());
        JdbcUtil.setDecimal(ps, i++, e.getLatitude());
        JdbcUtil.setDecimal(ps, i++, e.getLongitude());
        return i;
    }

    @Override
    public Optional<Cliente> buscarPorId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM clientes WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Cliente> listar(Connection c, String busca, boolean incluirInativos) throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM clientes "
                + "WHERE (ativo=1 OR ?) AND (nome LIKE ? OR telefone LIKE ? OR documento LIKE ?) "
                + "ORDER BY nome LIMIT 500";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            String termo = JdbcUtil.like(busca);
            ps.setBoolean(1, incluirInativos);
            ps.setString(2, termo);
            ps.setString(3, termo);
            ps.setString(4, termo);
            List<Cliente> lista = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
            return lista;
        }
    }

    @Override
    public boolean inativar(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE clientes SET ativo=0 WHERE id=? AND ativo=1")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Soma (ou subtrai) do contador de pedidos do cliente, sem deixar negativo.
     *
     * @param c     conexão
     * @param id    cliente
     * @param delta +1 ao criar pedido, -1 ao cancelar
     * @throws SQLException erro de banco
     */
    public void ajustarTotalPedidos(Connection c, long id, int delta) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE clientes SET total_pedidos = GREATEST(0, total_pedidos + ?) WHERE id=?")) {
            ps.setInt(1, delta);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private Cliente mapear(ResultSet rs) throws SQLException {
        Cliente cl = new Cliente();
        cl.setId(rs.getLong("id"));
        cl.setNome(rs.getString("nome"));
        cl.setTelefone(rs.getString("telefone"));
        cl.setEmail(rs.getString("email"));
        cl.setDocumento(rs.getString("documento"));
        Endereco e = new Endereco();
        e.setLogradouro(rs.getString("logradouro"));
        e.setNumero(rs.getString("numero"));
        e.setComplemento(rs.getString("complemento"));
        e.setBairro(rs.getString("bairro"));
        e.setCidade(rs.getString("cidade"));
        e.setEstado(rs.getString("estado"));
        e.setCep(rs.getString("cep"));
        e.setLatitude(rs.getBigDecimal("latitude"));
        e.setLongitude(rs.getBigDecimal("longitude"));
        cl.setEndereco(e);
        cl.setTotalPedidos(rs.getInt("total_pedidos"));
        cl.setAtivo(rs.getBoolean("ativo"));
        cl.setCriadoEm(JdbcUtil.getDataHora(rs, "criado_em"));
        cl.setAtualizadoEm(JdbcUtil.getDataHora(rs, "atualizado_em"));
        return cl;
    }
}
