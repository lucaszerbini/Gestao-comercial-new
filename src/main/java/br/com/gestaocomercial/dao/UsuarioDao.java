package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.Perfil;
import br.com.gestaocomercial.model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acesso à tabela {@code usuarios}.
 * <p>
 * Toda a senha trafega apenas como hash (coluna {@code senha_hash}); o DAO nunca
 * conhece a senha em texto puro. Todas as consultas usam {@link PreparedStatement}.
  * </p>
 *
 * @author Silvia Yukie Moriyama
 */
public class UsuarioDao implements DaoCadastro<Usuario> {

    private static final String COLUNAS = "id, nome, login, senha_hash, perfil, senha_provisoria, "
            + "ativo, criado_em, atualizado_em";

    /**
     * Cria o DAO de usuários.
     */
    public UsuarioDao() {
    }

    @Override
    public Usuario inserir(Connection c, Usuario usuario) throws SQLException {
        String sql = "INSERT INTO usuarios (nome, login, senha_hash, perfil, senha_provisoria) "
                + "VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, usuario.getNome());
            ps.setString(2, usuario.getLogin());
            ps.setString(3, usuario.getSenhaHash());
            ps.setString(4, usuario.getPerfil().getCodigo());
            ps.setBoolean(5, usuario.isSenhaProvisoria());
            usuario.setId(JdbcUtil.executarInsert(ps));
        }
        return usuario;
    }

    @Override
    public boolean atualizar(Connection c, Usuario usuario) throws SQLException {
        String sql = "UPDATE usuarios SET nome=?, login=?, perfil=? WHERE id=? AND ativo=1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, usuario.getNome());
            ps.setString(2, usuario.getLogin());
            ps.setString(3, usuario.getPerfil().getCodigo());
            ps.setLong(4, usuario.getId());
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public Optional<Usuario> buscarPorId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUNAS + " FROM usuarios WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Busca um usuário <em>ativo</em> pelo login, para a autenticação.
     *
     * @param c     conexão
     * @param login login digitado (comparação exata; o login já é gravado em minúsculas)
     * @return usuário encontrado, ou vazio se não existir ou estiver inativo
     * @throws SQLException erro de banco
     */
    public Optional<Usuario> buscarPorLogin(Connection c, String login) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUNAS + " FROM usuarios WHERE login=? AND ativo=1")) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Usuario> listar(Connection c, String busca, boolean incluirInativos) throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM usuarios "
                + "WHERE (ativo=1 OR ?) AND (nome LIKE ? OR login LIKE ?) "
                + "ORDER BY nome LIMIT 500";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            String termo = JdbcUtil.like(busca);
            ps.setBoolean(1, incluirInativos);
            ps.setString(2, termo);
            ps.setString(3, termo);
            List<Usuario> lista = new ArrayList<>();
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
        try (PreparedStatement ps = c.prepareStatement("UPDATE usuarios SET ativo=0 WHERE id=? AND ativo=1")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Troca o hash da senha e marca (ou não) a senha como provisória.
     *
     * @param c          conexão
     * @param id         usuário
     * @param senhaHash  novo hash da senha
     * @param provisoria {@code true} para exigir troca no próximo acesso (redefinição pelo admin)
     * @return {@code true} se o usuário existia e estava ativo
     * @throws SQLException erro de banco
     */
    public boolean atualizarSenha(Connection c, long id, String senhaHash, boolean provisoria) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE usuarios SET senha_hash=?, senha_provisoria=? WHERE id=? AND ativo=1")) {
            ps.setString(1, senhaHash);
            ps.setBoolean(2, provisoria);
            ps.setLong(3, id);
            return ps.executeUpdate() == 1;
        }
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setId(rs.getLong("id"));
        u.setNome(rs.getString("nome"));
        u.setLogin(rs.getString("login"));
        u.setSenhaHash(rs.getString("senha_hash"));
        u.setPerfil(Perfil.deCodigo(rs.getString("perfil")));
        u.setSenhaProvisoria(rs.getBoolean("senha_provisoria"));
        u.setAtivo(rs.getBoolean("ativo"));
        u.setCriadoEm(JdbcUtil.getDataHora(rs, "criado_em"));
        u.setAtualizadoEm(JdbcUtil.getDataHora(rs, "atualizado_em"));
        return u;
    }
}
