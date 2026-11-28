package br.com.gestaocomercial.integracao.cep;

import br.com.gestaocomercial.model.Endereco;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViaCepClientTest {

    @Test
    void interpretaRespostaDoViaCep() {
        String json = "{\n \"cep\": \"01001-000\",\n \"logradouro\": \"Pra\\u00e7a da S\\u00e9\",\n"
                + " \"complemento\": \"lado \\u00edmpar\",\n \"bairro\": \"S\\u00e9\",\n"
                + " \"localidade\": \"S\\u00e3o Paulo\",\n \"uf\": \"SP\"\n}";
        Endereco e = ViaCepClient.interpretar(json, "01001000").orElseThrow();
        assertEquals("Praça da Sé", e.getLogradouro());
        assertEquals("São Paulo", e.getCidade());
        assertEquals("SP", e.getEstado());
        assertEquals("01001-000", e.getCep());
    }

    @Test
    void cepInexistente() {
        Optional<Endereco> e = ViaCepClient.interpretar("{\"erro\": \"true\"}", "99999999");
        assertTrue(e.isEmpty());
    }
}
