package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.EntidadeCadastro;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * DAO de cadastros com busca textual e inativação (soft-delete).
 *
 * @param <T> tipo do cadastro
 * @author Lucas Nelson Nascimento Zerbini
 */
public interface DaoCadastro<T extends EntidadeCadastro> extends Dao<T> {

    /**
     * Retorna registros encontrados, ordenados por nome.
     *
     * @param c               conexão
     * @param busca           texto procurado (nome, documento etc.); vazio lista todos
     * @param incluirInativos {@code true} para trazer também os inativados
     * @return registros encontrados, ordenados por nome
     * @throws SQLException erro de banco
     */
    List<T> listar(Connection c, String busca, boolean incluirInativos) throws SQLException;

    /**
     * Inativa o registro, preservando o histórico.
     *
     * @param c  conexão
     * @param id identificador
     * @return {@code true} se o registro existia e estava ativo
     * @throws SQLException erro de banco
     */
    boolean inativar(Connection c, long id) throws SQLException;
}
