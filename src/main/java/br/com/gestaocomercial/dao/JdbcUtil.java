package br.com.gestaocomercial.dao;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Conversões repetitivas entre tipos Java e JDBC (valores nulos, datas, chaves geradas).
 * Evita duplicar esse código em todos os DAOs.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class JdbcUtil {

    private JdbcUtil() {
    }

    /**
     * Define um parâmetro inteiro longo, aceitando {@code null}.
     *
     * @param ps    comando preparado
     * @param i     posição do parâmetro
     * @param valor valor ou {@code null}
     * @throws SQLException erro do driver
     */
    public static void setLong(PreparedStatement ps, int i, Long valor) throws SQLException {
        if (valor == null) {
            ps.setNull(i, Types.BIGINT);
        } else {
            ps.setLong(i, valor);
        }
    }

    /**
     * Define um parâmetro decimal, aceitando {@code null}.
     *
     * @param ps    comando preparado
     * @param i     posição do parâmetro
     * @param valor valor ou {@code null}
     * @throws SQLException erro do driver
     */
    public static void setDecimal(PreparedStatement ps, int i, BigDecimal valor) throws SQLException {
        if (valor == null) {
            ps.setNull(i, Types.DECIMAL);
        } else {
            ps.setBigDecimal(i, valor);
        }
    }

    /**
     * Define um parâmetro de data, aceitando {@code null}.
     *
     * @param ps    comando preparado
     * @param i     posição do parâmetro
     * @param valor data ou {@code null}
     * @throws SQLException erro do driver
     */
    public static void setData(PreparedStatement ps, int i, LocalDate valor) throws SQLException {
        if (valor == null) {
            ps.setNull(i, Types.DATE);
        } else {
            ps.setDate(i, Date.valueOf(valor));
        }
    }

    /**
     * Retorna valor ou {@code null}.
     *
     * @param rs     resultado
     * @param coluna nome da coluna
     * @return valor ou {@code null}
     * @throws SQLException erro do driver
     */
    public static Long getLong(ResultSet rs, String coluna) throws SQLException {
        long v = rs.getLong(coluna);
        return rs.wasNull() ? null : v;
    }

    /**
     * Retorna data ou {@code null}.
     *
     * @param rs     resultado
     * @param coluna nome da coluna
     * @return data ou {@code null}
     * @throws SQLException erro do driver
     */
    public static LocalDate getData(ResultSet rs, String coluna) throws SQLException {
        Date d = rs.getDate(coluna);
        return d == null ? null : d.toLocalDate();
    }

    /**
     * Retorna data e hora ou {@code null}.
     *
     * @param rs     resultado
     * @param coluna nome da coluna
     * @return data e hora ou {@code null}
     * @throws SQLException erro do driver
     */
    public static LocalDateTime getDataHora(ResultSet rs, String coluna) throws SQLException {
        Timestamp t = rs.getTimestamp(coluna);
        return t == null ? null : t.toLocalDateTime();
    }

    /**
     * Retorna valor; zero se a coluna for {@code NULL} (útil em somas sem linhas).
     *
     * @param rs     resultado
     * @param coluna nome da coluna
     * @return valor; zero se a coluna for {@code NULL} (útil em somas sem linhas)
     * @throws SQLException erro do driver
     */
    public static BigDecimal getDecimalOuZero(ResultSet rs, String coluna) throws SQLException {
        BigDecimal v = rs.getBigDecimal(coluna);
        return v == null ? BigDecimal.ZERO : v;
    }

    /**
     * Executa um INSERT preparado com {@link Statement#RETURN_GENERATED_KEYS} e devolve o id gerado.
     *
     * @param ps comando preparado com retorno de chaves
     * @return id gerado pelo AUTO_INCREMENT
     * @throws SQLException se o banco não devolver a chave
     */
    public static long executarInsert(PreparedStatement ps) throws SQLException {
        ps.executeUpdate();
        try (ResultSet chaves = ps.getGeneratedKeys()) {
            if (!chaves.next()) {
                throw new SQLException("O banco não retornou o id gerado.");
            }
            return chaves.getLong(1);
        }
    }

    /**
     * Retorna padrão para {@code LIKE}: {@code %texto%}; {@code %} se vazio.
     *
     * @param texto texto da busca
     * @return padrão para {@code LIKE}: {@code %texto%}; {@code %} se vazio
     */
    public static String like(String texto) {
        return texto == null || texto.isBlank() ? "%" : "%" + texto.trim() + "%";
    }
}
