package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.dao.ConfiguracaoEntregaDao;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.ConfiguracaoEntrega;
import br.com.gestaocomercial.model.Endereco;
import br.com.gestaocomercial.service.calculo.Haversine;
import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Configuração e cálculo da taxa de entrega por distância.
 */
public class EntregaService extends ServicoBase {

    /**
     * Resultado do cálculo de entrega.
     *
     * @param distanciaKm distância em linha reta, em km (2 casas)
     * @param taxa        taxa base + valor por km × distância
     */
    public record Cotacao(BigDecimal distanciaKm, BigDecimal taxa) {
    }

    private final ConfiguracaoEntregaDao dao = new ConfiguracaoEntregaDao();

    /**
     * Cria o serviço usando a fábrica de conexões informada.
     *
     * @param conexoes fábrica de conexões
     */
    public EntregaService(ConexaoFactory conexoes) {
        super(conexoes);
    }

    /**
     * Retorna configuração atual.
     *
     * @return configuração atual
     */
    public ConfiguracaoEntrega carregarConfiguracao() {
        return consultar(dao::carregar);
    }

    /**
     * Valida e grava os parâmetros de entrega.
     *
     * @param cfg nova configuração (vale para todos os computadores)
     */
    public void salvarConfiguracao(ConfiguracaoEntrega cfg) {
        cfg.validarOuLancar();
        emTransacao(c -> {
            dao.salvar(c, cfg);
            return null;
        });
    }

    /**
     * Calcula a taxa de entrega até o endereço do cliente.
     *
     * @param cliente cliente com coordenadas no endereço
     * @return distância e taxa
     * @throws RegraNegocioException se a loja ou o cliente não tiverem coordenadas
     */
    public Cotacao calcularTaxa(Cliente cliente) {
        return cotar(carregarConfiguracao(), cliente);
    }

    /**
     * Cálculo puro, sem banco (separado para poder ser testado).
     *
     * @param cfg     configuração de entrega
     * @param cliente cliente
     * @return distância e taxa
     */
    public static Cotacao cotar(ConfiguracaoEntrega cfg, Cliente cliente) {
        if (!cfg.isLocalizacaoDefinida()) {
            throw new RegraNegocioException("A localização da loja não foi configurada.\n"
                    + "Informe o CEP da loja em Ferramentas → Taxa de entrega, ou digite a taxa manualmente.");
        }
        Endereco e = cliente.getEndereco();
        if (e == null || !e.temCoordenadas()) {
            throw new RegraNegocioException("O endereço de " + cliente.getNome() + " não tem localização:\n"
                    + "o CEP dele não informou coordenadas (por exemplo, CEP geral de cidade).\n"
                    + "Digite a taxa manualmente, ou edite o cliente e use \"Buscar CEP\" com o CEP da rua.");
        }
        double km = Haversine.distanciaKm(cfg.getLatitudeLoja().doubleValue(), cfg.getLongitudeLoja().doubleValue(),
                e.getLatitude().doubleValue(), e.getLongitude().doubleValue());
        BigDecimal distancia = BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxa = Formatos.centavos(cfg.getTaxaBase().add(cfg.getValorPorKm().multiply(distancia)));
        return new Cotacao(distancia, taxa);
    }
}
