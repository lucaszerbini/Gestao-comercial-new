package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.config.ConfiguracaoBanco;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prepara o banco usado pelos testes de integração (*IT).
 * <p>
 * Lê o {@code db.properties} da raiz do projeto, troca o banco por {@code gestao_comercial_teste}
 * (ou o informado em {@code -Dgestao.it.banco}) e recria as tabelas a partir de
 * {@code sql/01_schema.sql}, para que os testes usem exatamente o schema entregue.
 * Sem {@code db.properties}, os testes de integração são ignorados.
 * </p>
 */
final class BancoDeTeste {

    /** Tabelas em ordem segura para apagar dados (filhas antes das mães). */
    private static final String[] TABELAS = {
        "lancamentos_financeiros", "movimentacoes_estoque", "itens_pedido", "pedidos",
        "produtos", "clientes", "funcionarios", "configuracao_entrega"
    };

    private static ConexaoFactory conexoes;

    private BancoDeTeste() {
    }

    /**
     * Devolve a fábrica de conexões do banco de teste, recriando o schema na primeira chamada.
     *
     * @return fábrica apontando para o banco de teste
     */
    static synchronized ConexaoFactory conexoes() {
        Path arquivo = Path.of("db.properties");
        assumeTrue(Files.isRegularFile(arquivo), "db.properties ausente: testes de integração ignorados");
        if (conexoes == null) {
            conexoes = new ConexaoFactory(configuracaoDeTeste(arquivo));
            recriarSchema();
        }
        return conexoes;
    }

    private static ConfiguracaoBanco configuracaoDeTeste(Path arquivo) {
        String banco = System.getProperty("gestao.it.banco", "gestao_comercial_teste");
        if (banco.equals("gestao_comercial")) {
            throw new IllegalStateException("Os testes apagam as tabelas: nunca use o banco gestao_comercial.");
        }
        try {
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(arquivo)) {
                p.load(in);
            }
            p.setProperty("db.banco", banco);
            Path temporario = Files.createTempFile("gestao-it", ".properties");
            temporario.toFile().deleteOnExit();
            try (OutputStream out = Files.newOutputStream(temporario)) {
                p.store(out, "gerado pelos testes de integração");
            }
            String anterior = System.getProperty("gestao.config");
            System.setProperty("gestao.config", temporario.toString());
            try {
                return ConfiguracaoBanco.carregar();
            } finally {
                if (anterior == null) {
                    System.clearProperty("gestao.config");
                } else {
                    System.setProperty("gestao.config", anterior);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível preparar a configuração de teste", e);
        }
    }

    /** Apaga as tabelas do banco de teste e executa sql/01_schema.sql (sem CREATE DATABASE/USE). */
    private static void recriarSchema() {
        try (Connection c = conexoes.abrir(); Statement st = c.createStatement()) {
            for (String tabela : TABELAS) {
                st.execute("DROP TABLE IF EXISTS " + tabela);
            }
            StringBuilder sem = new StringBuilder();
            for (String linha : Files.readAllLines(Path.of("sql", "01_schema.sql"), StandardCharsets.UTF_8)) {
                if (!linha.trim().startsWith("--")) {
                    sem.append(linha).append('\n');
                }
            }
            for (String comando : sem.toString().split(";")) {
                String sql = comando.trim();
                String inicio = sql.toUpperCase();
                if (sql.isEmpty() || inicio.startsWith("CREATE DATABASE") || inicio.startsWith("USE ")) {
                    continue;
                }
                st.execute(sql);
            }
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Falha ao recriar o schema de teste. Rodou sql/04_banco_testes.sql?\n"
                    + e.getMessage(), e);
        }
    }

    /** Apaga todos os dados e restaura a linha de configuração de entrega. */
    static void limpar() {
        try (Connection c = conexoes().abrir(); Statement st = c.createStatement()) {
            for (String tabela : TABELAS) {
                st.executeUpdate("DELETE FROM " + tabela);
            }
            st.executeUpdate("INSERT INTO configuracao_entrega (id) VALUES (1)");
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Executa uma consulta que devolve um único número (para conferências diretas no banco).
     *
     * @param sql consulta com uma coluna e uma linha
     * @return valor lido
     */
    static long numero(String sql) {
        try (Connection c = conexoes().abrir(); Statement st = c.createStatement();
             var rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Executa um comando direto no banco (para simular dados fora das regras do sistema).
     *
     * @param sql comando
     * @throws SQLException se o banco recusar
     */
    static void executar(String sql) throws SQLException {
        try (Connection c = conexoes().abrir(); Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        }
    }
}
