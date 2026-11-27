package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.Funcionario;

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
 * Acesso à tabela {@code funcionarios}.
 */
public class FuncionarioDao implements DaoCadastro<Funcionario> {

    /**
     * Cria o DAO de funcionários.
     */
    public FuncionarioDao() {
    }

    @Override
    public Funcionario inserir(Connection c, Funcionario f) throws SQLException {
        String sql = "INSERT INTO funcionarios (nome, cpf, cargo, salario_base, dependentes, data_admissao) "
                + "VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, f);
            f.setId(JdbcUtil.executarInsert(ps));
        }
        return f;
    }

    @Override
    public boolean atualizar(Connection c, Funcionario f) throws SQLException {
        String sql = "UPDATE funcionarios SET nome=?, cpf=?, cargo=?, salario_base=?, dependentes=?, data_admissao=? "
                + "WHERE id=? AND ativo=1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, f);
            ps.setLong(7, f.getId());
            return ps.executeUpdate() == 1;
        }
    }

    private void preencher(PreparedStatement ps, Funcionario f) throws SQLException {
        ps.setString(1, f.getNome());
        ps.setString(2, f.getCpf());
        ps.setString(3, f.getCargo());
        ps.setBigDecimal(4, f.getSalarioBase());
        ps.setInt(5, f.getDependentes());
        JdbcUtil.setData(ps, 6, f.getDataAdmissao());
    }

    @Override
    public Optional<Funcionario> buscarPorId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM funcionarios WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Retorna {@code true} se outro funcionário já usa o CPF.
     *
     * @param c         conexão
     * @param cpf       CPF formatado
     * @param ignorarId funcionário em edição, ou {@code null}
     * @return {@code true} se outro funcionário já usa o CPF
     * @throws SQLException erro de banco
     */
    public boolean cpfEmUso(Connection c, String cpf, Long ignorarId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM funcionarios WHERE cpf=? AND id <> ?")) {
            ps.setString(1, cpf);
            ps.setLong(2, ignorarId == null ? -1 : ignorarId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<Funcionario> listar(Connection c, String busca, boolean incluirInativos) throws SQLException {
        String sql = "SELECT * FROM funcionarios WHERE (ativo=1 OR ?) AND (nome LIKE ? OR cargo LIKE ? OR cpf LIKE ?) "
                + "ORDER BY nome LIMIT 500";
        List<Funcionario> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            String termo = JdbcUtil.like(busca);
            ps.setBoolean(1, incluirInativos);
            ps.setString(2, termo);
            ps.setString(3, termo);
            ps.setString(4, termo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    /**
     * Inativa com a data de hoje como demissão.
     */
    @Override
    public boolean inativar(Connection c, long id) throws SQLException {
        return demitir(c, id, LocalDate.now());
    }

    /**
     * Retorna {@code true} se o funcionário estava ativo.
     *
     * @param c    conexão
     * @param id   funcionário
     * @param data data de demissão
     * @return {@code true} se o funcionário estava ativo
     * @throws SQLException erro de banco
     */
    public boolean demitir(Connection c, long id, LocalDate data) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE funcionarios SET ativo=0, data_demissao=? WHERE id=? AND ativo=1")) {
            JdbcUtil.setData(ps, 1, data);
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    private Funcionario mapear(ResultSet rs) throws SQLException {
        Funcionario f = new Funcionario();
        f.setId(rs.getLong("id"));
        f.setNome(rs.getString("nome"));
        f.setCpf(rs.getString("cpf"));
        f.setCargo(rs.getString("cargo"));
        f.setSalarioBase(rs.getBigDecimal("salario_base"));
        f.setDependentes(rs.getInt("dependentes"));
        f.setDataAdmissao(JdbcUtil.getData(rs, "data_admissao"));
        f.setDataDemissao(JdbcUtil.getData(rs, "data_demissao"));
        f.setAtivo(rs.getBoolean("ativo"));
        f.setCriadoEm(JdbcUtil.getDataHora(rs, "criado_em"));
        f.setAtualizadoEm(JdbcUtil.getDataHora(rs, "atualizado_em"));
        return f;
    }
}
