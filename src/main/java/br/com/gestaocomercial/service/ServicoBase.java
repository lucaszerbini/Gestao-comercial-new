package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.exception.PersistenciaException;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.SistemaException;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Map;

/**
 * Superclasse dos serviços: centraliza o controle de conexão, de transação e a
 * tradução de erros JDBC em mensagens compreensíveis.
 * <p>
 * Cada serviço concreto só escreve a regra de negócio dentro de
 * {@link #consultar(OperacaoJdbc)} (leitura) ou {@link #emTransacao(OperacaoJdbc)}
 * (escrita). Se qualquer passo falhar dentro da transação, todos os passos
 * anteriores são desfeitos (rollback).
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public abstract class ServicoBase {

    /**
     * Trecho de código que usa uma conexão e pode lançar {@link SQLException}.
     *
     * @param <R> tipo do resultado
     */
    @FunctionalInterface
    protected interface OperacaoJdbc<R> {
        /**
         * Retorna resultado da operação.
         *
         * @param c conexão aberta pelo serviço
         * @return resultado da operação
         * @throws SQLException erro de banco
         */
        R executar(Connection c) throws SQLException;
    }

    /** Mensagens para violações de restrições do banco, pelo nome da restrição no schema. */
    private static final Map<String, String> RESTRICOES = Map.of(
            "uk_produtos_codigo", "Já existe um produto com esse código de barras.",
            "uk_funcionarios_cpf", "Já existe um funcionário com esse CPF.",
            "uk_usuarios_login", "Já existe um usuário com esse nome.",
            "uk_lanc_pedido", "A receita deste pedido já foi registrada.",
            "ck_produtos_estoque", "O estoque não pode ficar negativo.");

    /** Fábrica de conexões com o servidor. */
    protected final ConexaoFactory conexoes;

    /**
     * Cria uma nova instância.
     *
     * @param conexoes fábrica de conexões
     */
    protected ServicoBase(ConexaoFactory conexoes) {
        this.conexoes = conexoes;
    }

    /**
     * Executa uma leitura com conexão própria, fechada ao final.
     *
     * @param operacao consulta
     * @param <R>      tipo do resultado
     * @return resultado da consulta
     */
    protected <R> R consultar(OperacaoJdbc<R> operacao) {
        try (Connection c = conexoes.abrir()) {
            return operacao.executar(c);
        } catch (SQLException e) {
            throw traduzir(e);
        }
    }

    /**
     * Executa uma operação de escrita em uma transação: confirma tudo ao final
     * ou desfaz tudo se ocorrer qualquer exceção (de banco ou de regra de negócio).
     *
     * @param operacao passos da transação
     * @param <R>      tipo do resultado
     * @return resultado da operação
     */
    protected <R> R emTransacao(OperacaoJdbc<R> operacao) {
        try (Connection c = conexoes.abrir()) {
            c.setAutoCommit(false);
            try {
                R resultado = operacao.executar(c);
                c.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                desfazer(c);
                throw e;
            }
        } catch (SQLException e) {
            throw traduzir(e);
        }
    }

    private static void desfazer(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignorada) {
            // A conexão será fechada em seguida; o servidor descarta a transação pendente.
        }
    }

    /**
     * Converte uma {@link SQLException} em exceção do sistema com mensagem amigável.
     *
     * @param e erro original
     * @return exceção a lançar
     */
    protected SistemaException traduzir(SQLException e) {
        String detalhe = e.getMessage() == null ? "" : e.getMessage();
        if (e instanceof SQLIntegrityConstraintViolationException || "23000".equals(e.getSQLState())
                || e.getErrorCode() == 3819) {
            for (Map.Entry<String, String> r : RESTRICOES.entrySet()) {
                if (detalhe.contains(r.getKey())) {
                    return new RegraNegocioException(r.getValue());
                }
            }
            if (detalhe.contains("foreign key")) {
                return new RegraNegocioException("O registro está vinculado a outros dados e não pode ser alterado.");
            }
            return new RegraNegocioException("Os dados violam uma regra do banco: " + detalhe);
        }
        return new PersistenciaException("Falha ao acessar o banco de dados.\nDetalhe técnico: " + detalhe, e);
    }
}
