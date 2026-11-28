package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.ConfiguracaoEntrega;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Acesso à tabela de linha única {@code configuracao_entrega}.
 */
public class ConfiguracaoEntregaDao {

    /**
     * Cria o DAO de configuração de entrega.
     */
    public ConfiguracaoEntregaDao() {
    }

    /**
     * Retorna configuração atual (a linha é criada pelo script do banco).
     *
     * @param c conexão
     * @return configuração atual (a linha é criada pelo script do banco)
     * @throws SQLException erro de banco ou linha ausente
     */
    public ConfiguracaoEntrega carregar(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM configuracao_entrega WHERE id=1");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("Linha de configuracao_entrega ausente. Execute sql/01_schema.sql.");
            }
            ConfiguracaoEntrega cfg = new ConfiguracaoEntrega();
            cfg.setCepLoja(rs.getString("cep_loja"));
            cfg.setLatitudeLoja(rs.getBigDecimal("latitude_loja"));
            cfg.setLongitudeLoja(rs.getBigDecimal("longitude_loja"));
            cfg.setTaxaBase(rs.getBigDecimal("taxa_base"));
            cfg.setValorPorKm(rs.getBigDecimal("valor_por_km"));
            return cfg;
        }
    }

    /**
     * Grava os parâmetros de entrega.
     *
     * @param c   conexão
     * @param cfg nova configuração
     * @throws SQLException erro de banco
     */
    public void salvar(Connection c, ConfiguracaoEntrega cfg) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE configuracao_entrega SET latitude_loja=?, "
                + "longitude_loja=?, taxa_base=?, valor_por_km=?, cep_loja=? WHERE id=1")) {
            JdbcUtil.setDecimal(ps, 1, cfg.getLatitudeLoja());
            JdbcUtil.setDecimal(ps, 2, cfg.getLongitudeLoja());
            ps.setBigDecimal(3, cfg.getTaxaBase());
            ps.setBigDecimal(4, cfg.getValorPorKm());
            ps.setString(5, cfg.getCepLoja());
            ps.executeUpdate();
        }
    }
}
