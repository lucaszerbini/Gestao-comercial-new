package br.com.gestaocomercial.service.calculo;

import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.ConfiguracaoEntrega;
import br.com.gestaocomercial.service.EntregaService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HaversineTest {

    @Test
    void distanciaSaoPauloRio() {
        double km = Haversine.distanciaKm(-23.5505, -46.6333, -22.9068, -43.1729);
        assertTrue(km > 355 && km < 362, "esperado ~360 km, obtido " + km);
    }

    @Test
    void mesmoPontoDistanciaZero() {
        assertEquals(0.0, Haversine.distanciaKm(-23.09, -47.21, -23.09, -47.21), 1e-9);
    }

    @Test
    void taxaDeEntregaBaseMaisKm() {
        ConfiguracaoEntrega cfg = new ConfiguracaoEntrega();
        cfg.setLatitudeLoja(new BigDecimal("-23.5505"));
        cfg.setLongitudeLoja(new BigDecimal("-46.6333"));
        cfg.setTaxaBase(new BigDecimal("5.00"));
        cfg.setValorPorKm(new BigDecimal("2.00"));
        Cliente c = new Cliente();
        c.setNome("Cliente");
        c.getEndereco().setLatitude(new BigDecimal("-23.5505"));
        c.getEndereco().setLongitude(new BigDecimal("-46.5333"));
        EntregaService.Cotacao cot = EntregaService.cotar(cfg, c);
        BigDecimal esperado = new BigDecimal("5.00").add(new BigDecimal("2.00").multiply(cot.distanciaKm()))
                .setScale(2, java.math.RoundingMode.HALF_UP);
        assertEquals(esperado, cot.taxa());
        assertTrue(cot.distanciaKm().doubleValue() > 10 && cot.distanciaKm().doubleValue() < 10.3);
    }

    @Test
    void semCoordenadasDoClienteNaoCalcula() {
        ConfiguracaoEntrega cfg = new ConfiguracaoEntrega();
        cfg.setLatitudeLoja(BigDecimal.ONE);
        cfg.setLongitudeLoja(BigDecimal.ONE);
        Cliente c = new Cliente();
        c.setNome("Sem coordenadas");
        assertThrows(RegraNegocioException.class, () -> EntregaService.cotar(cfg, c));
    }
}
