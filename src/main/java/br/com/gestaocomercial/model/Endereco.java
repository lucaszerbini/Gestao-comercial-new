package br.com.gestaocomercial.model;

import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.util.Validacoes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Endereço de entrega de um cliente.
 * <p>
 * Faz parte do cliente (composição): não existe sozinho nem tem tabela própria.
 * As coordenadas são opcionais e permitem calcular a taxa de entrega pela distância
 * até a loja (fórmula de Haversine).
 * </p>
 */
public class Endereco implements Validavel {

    /**
     * Cria um endereço vazio.
     */
    public Endereco() {
    }

    private String logradouro;
    private String numero;
    private String complemento;
    private String bairro;
    private String cidade;
    private String estado;
    private String cep;
    private BigDecimal latitude;
    private BigDecimal longitude;

    @Override
    public List<String> validar() {
        List<String> erros = new ArrayList<>();
        if (Formatos.vazio(logradouro) || logradouro.trim().length() < 3) {
            erros.add("Logradouro: informe ao menos 3 caracteres.");
        }
        if (Formatos.vazio(numero)) {
            erros.add("Número: obrigatório (use S/N se não houver).");
        }
        if (Formatos.vazio(bairro)) {
            erros.add("Bairro: obrigatório.");
        }
        if (Formatos.vazio(cidade)) {
            erros.add("Cidade: obrigatória.");
        }
        if (!Validacoes.ufValida(estado)) {
            erros.add("UF: informe a sigla de um estado brasileiro.");
        }
        if (!Validacoes.cepValido(cep)) {
            erros.add("CEP: formato inválido (00000-000).");
        }
        if ((latitude == null) != (longitude == null)) {
            erros.add("Coordenadas: informe latitude e longitude juntas, ou deixe as duas em branco.");
        } else if (latitude != null) {
            if (latitude.abs().compareTo(BigDecimal.valueOf(90)) > 0) {
                erros.add("Latitude: deve estar entre -90 e 90.");
            }
            if (longitude.abs().compareTo(BigDecimal.valueOf(180)) > 0) {
                erros.add("Longitude: deve estar entre -180 e 180.");
            }
        }
        return erros;
    }

    /**
     * Retorna {@code true} se latitude e longitude estiverem preenchidas.
     *
     * @return {@code true} se latitude e longitude estiverem preenchidas
     */
    public boolean temCoordenadas() {
        return latitude != null && longitude != null;
    }

    /**
     * Retorna endereço em uma linha, para listas e cupom.
     *
     * @return endereço em uma linha, para listas e cupom
     */
    public String getResumo() {
        StringBuilder sb = new StringBuilder();
        sb.append(logradouro).append(", ").append(numero);
        if (!Formatos.vazio(complemento)) {
            sb.append(" - ").append(complemento);
        }
        sb.append(" - ").append(bairro).append(", ").append(cidade).append("/").append(estado);
        return sb.toString();
    }

    /**
     * Retorna rua, avenida etc.
     *
     * @return rua, avenida etc.
     */
    public String getLogradouro() { return logradouro; }
    /**
     * Define rua, avenida etc.
     *
     * @param logradouro rua, avenida etc.
     */
    public void setLogradouro(String logradouro) { this.logradouro = Formatos.limpar(logradouro); }
    /**
     * Retorna número do imóvel.
     *
     * @return número do imóvel
     */
    public String getNumero() { return numero; }
    /**
     * Define número do imóvel.
     *
     * @param numero número do imóvel
     */
    public void setNumero(String numero) { this.numero = Formatos.limpar(numero); }
    /**
     * Retorna complemento (opcional).
     *
     * @return complemento (opcional)
     */
    public String getComplemento() { return complemento; }
    /**
     * Define complemento (opcional).
     *
     * @param complemento complemento (opcional)
     */
    public void setComplemento(String complemento) { this.complemento = Formatos.limpar(complemento); }
    /**
     * Retorna bairro.
     *
     * @return bairro
     */
    public String getBairro() { return bairro; }
    /**
     * Define bairro.
     *
     * @param bairro bairro
     */
    public void setBairro(String bairro) { this.bairro = Formatos.limpar(bairro); }
    /**
     * Retorna cidade.
     *
     * @return cidade
     */
    public String getCidade() { return cidade; }
    /**
     * Define cidade.
     *
     * @param cidade cidade
     */
    public void setCidade(String cidade) { this.cidade = Formatos.limpar(cidade); }
    /**
     * Retorna sigla da UF.
     *
     * @return sigla da UF
     */
    public String getEstado() { return estado; }
    /**
     * Define sigla da UF (convertida para maiúsculas).
     *
     * @param estado sigla da UF (convertida para maiúsculas)
     */
    public void setEstado(String estado) { this.estado = estado == null ? null : estado.trim().toUpperCase(); }
    /**
     * Retorna cEP formatado.
     *
     * @return CEP formatado
     */
    public String getCep() { return cep; }
    /**
     * Define cEP com ou sem hífen (guardado como 00000-000).
     *
     * @param cep CEP com ou sem hífen (guardado como 00000-000)
     */
    public void setCep(String cep) { this.cep = cep == null ? null : Validacoes.formatarCep(cep.trim()); }
    /**
     * Retorna latitude em graus decimais, ou {@code null}.
     *
     * @return latitude em graus decimais, ou {@code null}
     */
    public BigDecimal getLatitude() { return latitude; }
    /**
     * Define latitude em graus decimais.
     *
     * @param latitude latitude em graus decimais
     */
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    /**
     * Retorna longitude em graus decimais, ou {@code null}.
     *
     * @return longitude em graus decimais, ou {@code null}
     */
    public BigDecimal getLongitude() { return longitude; }
    /**
     * Define longitude em graus decimais.
     *
     * @param longitude longitude em graus decimais
     */
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
}
