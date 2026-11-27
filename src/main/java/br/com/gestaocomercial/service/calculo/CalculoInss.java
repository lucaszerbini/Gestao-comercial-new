package br.com.gestaocomercial.service.calculo;

import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;
import java.util.List;

/**
 * INSS do empregado: tabela progressiva em que cada alíquota incide apenas
 * sobre a parcela do salário dentro da sua faixa, limitado ao teto
 * (limite da última faixa).
 */
public class CalculoInss implements CalculoTributo {

    private final List<FaixaTributaria> faixas;
    private final String vigencia;

    /**
     * Cria uma nova instância.
     *
     * @param faixas   faixas em ordem crescente; o limite da última é o teto
     * @param vigencia descrição da vigência, ex.: "2026"
     */
    public CalculoInss(List<FaixaTributaria> faixas, String vigencia) {
        this.faixas = List.copyOf(faixas);
        this.vigencia = vigencia;
    }

    @Override
    public String getNome() {
        return "INSS";
    }

    @Override
    public ResultadoTributo calcular(BaseTributavel base) {
        BigDecimal teto = faixas.get(faixas.size() - 1).limite();
        BigDecimal salario = base.rendimentoBruto().min(teto);
        BigDecimal contribuicao = BigDecimal.ZERO;
        BigDecimal limiteAnterior = BigDecimal.ZERO;
        String ultimaFaixa = "Isento";

        for (FaixaTributaria faixa : faixas) {
            if (salario.compareTo(limiteAnterior) <= 0) {
                break;
            }
            BigDecimal parcela = salario.min(faixa.limite()).subtract(limiteAnterior);
            contribuicao = contribuicao.add(parcela.multiply(faixa.aliquota()));
            ultimaFaixa = "Até " + faixa.aliquotaTexto() + " (progressivo, tabela " + vigencia + ")";
            limiteAnterior = faixa.limite();
        }
        return new ResultadoTributo(getNome(), salario, ultimaFaixa, Formatos.centavos(contribuicao), BigDecimal.ZERO);
    }
}
