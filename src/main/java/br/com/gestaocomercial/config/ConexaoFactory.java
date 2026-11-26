package br.com.gestaocomercial.config;

import br.com.gestaocomercial.exception.PersistenciaException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Abre conexões JDBC com o servidor MySQL central.
 * <p>
 * Cada operação abre a sua conexão e a fecha ao terminar (try-with-resources na camada
 * de serviço). Para o número de computadores de uma rede local de comércio isso é
 * suficiente e evita conexões ociosas presas a um cliente; um pool de conexões
 * não se justificaria aqui.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class ConexaoFactory {

    private final ConfiguracaoBanco configuracao;

    /**
     * Cria uma nova instância.
     *
     * @param configuracao dados do servidor
     */
    public ConexaoFactory(ConfiguracaoBanco configuracao) {
        this.configuracao = configuracao;
    }

    /**
     * Abre uma nova conexão. Quem chama é responsável por fechá-la.
     *
     * @return conexão aberta, em modo auto-commit
     * @throws SQLException se o servidor não responder ou recusar o login
     */
    public Connection abrir() throws SQLException {
        return DriverManager.getConnection(configuracao.getUrl(), configuracao.getUsuario(), configuracao.getSenha());
    }

    /**
     * Verifica se o servidor está acessível; usado na abertura do sistema.
     *
     * @throws PersistenciaException com mensagem orientando o usuário, se falhar
     */
    public void testar() {
        try (Connection c = abrir()) {
            if (!c.isValid(3)) {
                throw new SQLException("Conexão inválida");
            }
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "Não foi possível conectar ao servidor MySQL em "
                    + configuracao.getHost() + ":" + configuracao.getPorta()
                    + " (banco " + configuracao.getBanco() + ").\n\n"
                    + "Verifique se o servidor está ligado, se o IP no db.properties está correto\n"
                    + "e se a porta está liberada no firewall.\n\n"
                    + "Configuração lida de: " + configuracao.getOrigem() + "\n"
                    + "Detalhe técnico: " + e.getMessage(), e);
        }
    }

    /**
     * Retorna configuração em uso.
     *
     * @return configuração em uso
     */
    public ConfiguracaoBanco getConfiguracao() {
        return configuracao;
    }
}
