package br.com.gestaocomercial.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Parâmetros de cálculo da taxa de entrega, compartilhados por todos os computadores
 * (ficam no banco, em uma tabela de linha única).
 * <p>
 * Taxa = taxa base + valor por km × distância em linha reta (Haversine) entre a loja
 * e o endereço do cliente.
 * </p>
 */
public class ConfiguracaoEntrega implements Validavel {

    /**
     * Cria a configuração com taxas zeradas e sem localização.
     */
    public ConfiguracaoEntrega() {
    }

    private String cepLoja;
    private BigDecimal latitudeLoja;
    private BigDecimal longitudeLoja;
    private BigDecimal taxaBase = BigDecimal.ZERO;
    private BigDecimal valorPorKm = BigDecimal.ZERO;

    @Override
    public List<String> validar() {
        List<String> erros = new ArrayList<>();
        if ((latitudeLoja == null) != (longitudeLoja == null)) {
            erros.add("Localização da loja: informe latitude e longitude juntas.");
        } else if (latitudeLoja != null) {
            if (latitudeLoja.abs().compareTo(BigDecimal.valueOf(90)) > 0) {
                erros.add("Latitude da loja: deve estar entre -90 e 90.");
            }
            if (longitudeLoja.abs().compareTo(BigDecimal.valueOf(180)) > 0) {
                erros.add("Longitude da loja: deve estar entre -180 e 180.");
            }
        }
        if (taxaBase == null || taxaBase.signum() < 0) {
            erros.add("Taxa base: não pode ser negativa.");
        } else if (!br.com.gestaocomercial.util.Validacoes.centavosValidos(taxaBase)) {
            erros.add("Taxa base: use no máximo 2 casas decimais.");
        }
        if (valorPorKm == null || valorPorKm.signum() < 0) {
            erros.add("Valor por km: não pode ser negativo.");
        } else if (!br.com.gestaocomercial.util.Validacoes.centavosValidos(valorPorKm)) {
            erros.add("Valor por km: use no máximo 2 casas decimais.");
        }
        if (cepLoja != null && !br.com.gestaocomercial.util.Validacoes.cepValido(cepLoja)) {
            erros.add("CEP da loja: informe 8 dígitos.");
        }
        return erros;
    }

    /**
     * Retorna {@code true} se as coordenadas da loja foram configuradas.
     *
     * @return {@code true} se as coordenadas da loja foram configuradas
     */
    public boolean isLocalizacaoDefinida() {
        return latitudeLoja != null && longitudeLoja != null;
    }

    /**
     * Retorna latitude da loja.
     *
     * @return latitude da loja
     */
    public BigDecimal getLatitudeLoja() { return latitudeLoja; }
    /**
     * Define latitude da loja.
     *
     * @param latitudeLoja latitude da loja
     */
    public void setLatitudeLoja(BigDecimal latitudeLoja) { this.latitudeLoja = latitudeLoja; }
    /**
     * Retorna longitude da loja.
     *
     * @return longitude da loja
     */
    public BigDecimal getLongitudeLoja() { return longitudeLoja; }
    /**
     * Define longitude da loja.
     *
     * @param longitudeLoja longitude da loja
     */
    public void setLongitudeLoja(BigDecimal longitudeLoja) { this.longitudeLoja = longitudeLoja; }
    /**
     * Retorna valor fixo cobrado em toda entrega.
     *
     * @return valor fixo cobrado em toda entrega
     */
    public BigDecimal getTaxaBase() { return taxaBase; }
    /**
     * Define valor fixo cobrado em toda entrega.
     *
     * @param taxaBase valor fixo cobrado em toda entrega
     */
    public void setTaxaBase(BigDecimal taxaBase) { this.taxaBase = taxaBase; }
    /**
     * Retorna valor cobrado por quilômetro.
     *
     * @return valor cobrado por quilômetro
     */
    public BigDecimal getValorPorKm() { return valorPorKm; }
    /**
     * Define valor cobrado por quilômetro.
     *
     * @param valorPorKm valor cobrado por quilômetro
     */
    public void setValorPorKm(BigDecimal valorPorKm) { this.valorPorKm = valorPorKm; }

    /**
     * Retorna o CEP da loja, de onde vêm as coordenadas.
     *
     * @return CEP no formato 00000-000, ou {@code null}
     */
    public String getCepLoja() { return cepLoja; }

    /**
     * Define o CEP da loja.
     *
     * @param cepLoja CEP com ou sem máscara
     */
    public void setCepLoja(String cepLoja) {
        this.cepLoja = cepLoja == null || cepLoja.isBlank() ? null : br.com.gestaocomercial.util.Validacoes.formatarCep(cepLoja.trim());
    }
}
