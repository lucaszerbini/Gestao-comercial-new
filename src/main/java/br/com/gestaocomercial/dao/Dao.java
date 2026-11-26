package br.com.gestaocomercial.dao;

import br.com.gestaocomercial.model.EntidadeBase;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Operações básicas de persistência de uma entidade.
 * <p>
 * Todos os métodos recebem a {@link Connection}: quem decide quando a transação
 * começa e termina é a camada de serviço. Assim, várias operações de DAOs diferentes
 * (ex.: gravar pedido, baixar estoque, registrar movimentação) entram na mesma
 * transação e são confirmadas ou desfeitas juntas. O DAO só conhece SQL.
 * </p>
 *
 * @param <T> tipo da entidade
 * @author Lucas Nelson Nascimento Zerbini
 */
public interface Dao<T extends EntidadeBase> {

    /**
     * Grava uma nova entidade e preenche o id gerado nela.
     *
     * @param c        conexão (transação controlada pelo serviço)
     * @param entidade entidade nova
     * @return a mesma entidade, com id
     * @throws SQLException erro de banco
     */
    T inserir(Connection c, T entidade) throws SQLException;

    /**
     * Grava alterações de uma entidade existente.
     *
     * @param c        conexão
     * @param entidade entidade com id
     * @return {@code true} se alguma linha foi alterada
     * @throws SQLException erro de banco
     */
    boolean atualizar(Connection c, T entidade) throws SQLException;

    /**
     * Retorna entidade, ou vazio se não existir.
     *
     * @param c  conexão
     * @param id identificador
     * @return entidade, ou vazio se não existir
     * @throws SQLException erro de banco
     */
    Optional<T> buscarPorId(Connection c, long id) throws SQLException;
}
