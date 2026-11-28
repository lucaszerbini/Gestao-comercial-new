package br.com.gestaocomercial.integracao.cep;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoordenadasCepTest {

    @Test
    void interpretaRespostaDaAwesomeApi() {
        // Resposta real obtida para o CEP 13334-100 (Indaiatuba) em 12/11/2026
        String json = "{\"cep\":\"13334100\",\"address_type\":\"Rua\",\"address_name\":\"Dom Pedro I\","
                + "\"state\":\"SP\",\"district\":\"Cidade Nova\",\"lat\":\"-23.0843214\",\"lng\":\"-47.2013889\","
                + "\"city\":\"Indaiatuba\",\"city_ibge\":\"3520509\",\"ddd\":\"19\"}";
        CoordenadasCep.Coordenadas c = CoordenadasCep.interpretar(json).orElseThrow();
        assertEquals(new BigDecimal("-23.084321"), c.latitude());
        assertEquals(new BigDecimal("-47.201389"), c.longitude());
    }

    @Test
    void cepSemCoordenadaOuInvalido() {
        assertTrue(CoordenadasCep.interpretar("{\"code\":\"not_found\",\"message\":\"O CEP 13330000 nao foi encontrado\"}").isEmpty());
        assertTrue(CoordenadasCep.interpretar("{\"lat\":\"\",\"lng\":\"\"}").isEmpty());
        assertTrue(CoordenadasCep.interpretar("{\"lat\":\"abc\",\"lng\":\"1\"}").isEmpty());
        assertTrue(new CoordenadasCep().buscar("123").isEmpty());
    }
}
