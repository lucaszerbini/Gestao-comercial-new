package br.com.gestaocomercial.config;

import br.com.gestaocomercial.exception.ConfiguracaoException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/**
 * Dados de conexão com o servidor MySQL, lidos do arquivo {@code db.properties}.
 * <p>
 * Cada computador da rede tem o seu arquivo, apontando para o IP do servidor.
 * Assim o mesmo {@code .jar} roda em qualquer máquina sem recompilar.
 * </p>
 * Ordem de busca do arquivo:
 * <ol>
 *   <li>caminho na propriedade de sistema {@code gestao.config} ({@code java -Dgestao.config=...});</li>
 *   <li>{@code ./db.properties} (pasta de onde o sistema foi iniciado);</li>
 *   <li>{@code ./config/db.properties}.</li>
 * </ol>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class ConfiguracaoBanco {

    private final String host;
    private final int porta;
    private final String banco;
    private final String usuario;
    private final String senha;
    private final Path origem;

    private ConfiguracaoBanco(Properties p, Path origem) {
        this.host = obrigatorio(p, "db.host");
        this.banco = obrigatorio(p, "db.banco");
        this.usuario = obrigatorio(p, "db.usuario");
        this.senha = p.getProperty("db.senha", "");
        this.origem = origem;
        String portaTexto = p.getProperty("db.porta", "3306").trim();
        try {
            this.porta = Integer.parseInt(portaTexto);
        } catch (NumberFormatException e) {
            throw new ConfiguracaoException("db.porta inválida em " + origem + ": " + portaTexto);
        }
    }

    /**
     * Localiza e lê o arquivo de configuração.
     *
     * @return configuração carregada
     * @throws ConfiguracaoException se o arquivo não existir ou faltar alguma chave
     */
    public static ConfiguracaoBanco carregar() {
        String explicito = System.getProperty("gestao.config");
        List<Path> candidatos = explicito != null
                ? List.of(Path.of(explicito))
                : List.of(Path.of("db.properties"), Path.of("config", "db.properties"));

        for (Path caminho : candidatos) {
            if (Files.isRegularFile(caminho)) {
                Properties p = new Properties();
                try (InputStream in = Files.newInputStream(caminho)) {
                    p.load(in);
                } catch (IOException e) {
                    throw new ConfiguracaoException("Não foi possível ler " + caminho.toAbsolutePath());
                }
                return new ConfiguracaoBanco(p, caminho.toAbsolutePath());
            }
        }
        throw new ConfiguracaoException(
                "Arquivo db.properties não encontrado.\n"
                + "Copie config/db.properties.exemplo para db.properties, na pasta do sistema,\n"
                + "e preencha com o IP do servidor MySQL.\n"
                + "Pasta atual: " + Path.of("").toAbsolutePath());
    }

    private static String obrigatorio(Properties p, String chave) {
        String valor = p.getProperty(chave);
        if (valor == null || valor.isBlank()) {
            throw new ConfiguracaoException("Chave obrigatória ausente no db.properties: " + chave);
        }
        return valor.trim();
    }

    /**
     * Monta a URL JDBC.
     * <p>
     * {@code allowPublicKeyRetrieval=true} é necessário para o método de autenticação
     * padrão do MySQL 8 quando a conexão não usa SSL; é aceitável dentro de uma rede local
     * confiável (limitação documentada em docs/REDE_LOCAL.md).
     * </p>
     *
     * @return URL no formato {@code jdbc:mysql://host:porta/banco?...}
     */
    public String getUrl() {
        return "jdbc:mysql://" + host + ":" + porta + "/" + banco
                + "?useUnicode=true&characterEncoding=UTF-8"
                + "&serverTimezone=America/Sao_Paulo"
                + "&connectTimeout=5000"
                + "&allowPublicKeyRetrieval=true";
    }

    /**
     * Retorna iP ou nome do servidor.
     *
     * @return IP ou nome do servidor
     */
    public String getHost() { return host; }

    /**
     * Retorna porta TCP do MySQL.
     *
     * @return porta TCP do MySQL
     */
    public int getPorta() { return porta; }

    /**
     * Retorna nome do banco de dados.
     *
     * @return nome do banco de dados
     */
    public String getBanco() { return banco; }

    /**
     * Retorna usuário do banco.
     *
     * @return usuário do banco
     */
    public String getUsuario() { return usuario; }

    /**
     * Retorna senha do banco (visível só dentro do pacote config).
     *
     * @return senha do banco (visível só dentro do pacote config)
     */
    String getSenha() { return senha; }

    /**
     * Retorna caminho absoluto do arquivo lido.
     *
     * @return caminho absoluto do arquivo lido
     */
    public Path getOrigem() { return origem; }
}
