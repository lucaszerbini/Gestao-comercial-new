package br.com.gestaocomercial.integracao.cep;

import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Endereco;
import br.com.gestaocomercial.util.Validacoes;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Consulta de endereço pelo CEP no serviço público ViaCEP (o mesmo que o frontend original usava).
 * Precisa de internet; sem conexão, o usuário preenche o endereço manualmente.
 */
public class ViaCepClient {

    /**
     * Cria o cliente HTTP com tempo limite de conexão de 5 segundos.
     */
    public ViaCepClient() {
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /**
     * Retorna endereço com logradouro, bairro, cidade e UF; vazio se o CEP não existir.
     *
     * @param cep CEP com ou sem hífen
     * @return endereço com logradouro, bairro, cidade e UF; vazio se o CEP não existir
     * @throws ValidacaoException     se o CEP tiver formato inválido
     * @throws RegraNegocioException se não houver internet ou o serviço falhar
     */
    public Optional<Endereco> buscar(String cep) {
        String digitos = Validacoes.digitos(cep);
        if (digitos.length() != 8) {
            throw new ValidacaoException("CEP: informe 8 dígitos.");
        }
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://viacep.com.br/ws/" + digitos + "/json/"))
                .timeout(Duration.ofSeconds(8)).GET().build();
        try {
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                throw new RegraNegocioException("ViaCEP respondeu com erro " + resp.statusCode() + ".");
            }
            return interpretar(resp.body(), digitos);
        } catch (IOException e) {
            throw new RegraNegocioException("Não foi possível consultar o CEP (sem internet?).\n"
                    + "Preencha o endereço manualmente.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RegraNegocioException("Consulta de CEP interrompida.");
        }
    }

    /**
     * Interpreta a resposta JSON do ViaCEP (estrutura plana, lida campo a campo).
     *
     * @param json    corpo da resposta
     * @param digitos CEP consultado
     * @return endereço, ou vazio se o ViaCEP indicar CEP inexistente
     */
    static Optional<Endereco> interpretar(String json, String digitos) {
        if (json.matches("(?s).*\"erro\"\\s*:\\s*(true|\"true\").*")) {
            return Optional.empty();
        }
        Endereco e = new Endereco();
        e.setCep(digitos);
        e.setLogradouro(campo(json, "logradouro"));
        e.setComplemento(campo(json, "complemento"));
        e.setBairro(campo(json, "bairro"));
        e.setCidade(campo(json, "localidade"));
        e.setEstado(campo(json, "uf"));
        return Optional.of(e);
    }

    // Também usado por CoordenadasCep (mesmo pacote).
    static String campo(String json, String nome) {
        Matcher m = Pattern.compile("\"" + nome + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(json);
        return m.find() ? desescapar(m.group(1)) : null;
    }

    private static String desescapar(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' && i + 1 < s.length()) {
                char prox = s.charAt(++i);
                if (prox == 'u' && i + 4 < s.length()) {
                    sb.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                    i += 4;
                } else {
                    sb.append(prox);
                }
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }
}
