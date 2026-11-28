package br.com.gestaocomercial.integracao.cep;

import br.com.gestaocomercial.util.Validacoes;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

/**
 * Obtém a latitude e a longitude aproximadas de um CEP, para a taxa de entrega por distância.
 * <p>
 * O ViaCEP não informa coordenadas; por isso elas vêm do serviço gratuito AwesomeAPI
 * ({@code cep.awesomeapi.com.br}). A coordenada é a do trecho de rua do CEP (precisão de
 * quarteirão). CEPs gerais de cidade não têm coordenada. Em qualquer falha (sem internet, CEP
 * desconhecido, serviço fora do ar) devolve vazio, e o pedido aceita a taxa digitada à mão.
 * </p>
 */
public class CoordenadasCep {

    /** Latitude e longitude, com até 6 casas decimais (como as colunas do banco). */
    public record Coordenadas(BigDecimal latitude, BigDecimal longitude) {
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /**
     * Cria uma nova instância.
     */
    public CoordenadasCep() {
    }

    /**
     * Consulta as coordenadas do CEP.
     *
     * @param cep CEP com ou sem máscara
     * @return coordenadas, ou vazio se o CEP for inválido, desconhecido ou o serviço não responder
     */
    public Optional<Coordenadas> buscar(String cep) {
        String digitos = Validacoes.digitos(cep);
        if (digitos.length() != 8) {
            return Optional.empty();
        }
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://cep.awesomeapi.com.br/json/" + digitos))
                .timeout(Duration.ofSeconds(8)).GET().build();
        try {
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            return resp.statusCode() == 200 ? interpretar(resp.body()) : Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    /**
     * Lê {@code lat} e {@code lng} da resposta JSON.
     *
     * @param json corpo da resposta
     * @return coordenadas, ou vazio se ausentes ou fora da faixa válida
     */
    static Optional<Coordenadas> interpretar(String json) {
        try {
            String lat = ViaCepClient.campo(json, "lat");
            String lng = ViaCepClient.campo(json, "lng");
            if (lat == null || lng == null || lat.isBlank() || lng.isBlank()) {
                return Optional.empty();
            }
            BigDecimal la = new BigDecimal(lat.trim()).setScale(6, RoundingMode.HALF_UP);
            BigDecimal lo = new BigDecimal(lng.trim()).setScale(6, RoundingMode.HALF_UP);
            if (la.abs().compareTo(BigDecimal.valueOf(90)) > 0 || lo.abs().compareTo(BigDecimal.valueOf(180)) > 0) {
                return Optional.empty();
            }
            return Optional.of(new Coordenadas(la, lo));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
