package br.com.gestaocomercial.service.calculo;

import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;
import java.util.List;

/**
 * Imposto de Renda Retido na Fonte sobre rendimentos do trabalho.
 * <ol>
 *   <li>Deduções: o maior valor entre (INSS + dependentes × dedução por dependente)
 *       e o desconto simplificado mensal.</li>
 *   <li>Imposto pela tabela progressiva: base × alíquota da faixa − parcela a deduzir.</li>
 *   <li>Redutor mensal (Lei 15.270/2025, a partir de 2026), calculado sobre o rendimento
 *       bruto: zera o imposto até o limite de isenção e diminui linearmente até o limite de redução.</li>
 * </ol>
 */
public class CalculoIrrf implements CalculoTributo {

    /**
     * Parâmetros do redutor mensal do imposto.
     *
     * @param limiteIsencao   rendimento até o qual o imposto é zerado
     * @param reducaoMaxima   redução máxima nessa faixa
     * @param limiteReducao   rendimento a partir do qual não há redução
     * @param constante       termo fixo da fórmula de redução decrescente
     * @param fator           multiplicador do rendimento na fórmula
     */
    public record Redutor(BigDecimal limiteIsencao, BigDecimal reducaoMaxima, BigDecimal limiteReducao,
                          BigDecimal constante, BigDecimal fator) {
    }

    private final List<FaixaTributaria> faixas;
    private final BigDecimal deducaoPorDependente;
    private final BigDecimal descontoSimplificado;
    private final Redutor redutor;
    private final String vigencia;

    /**
     * Cria uma nova instância.
     *
     * @param faixas               faixas da tabela progressiva mensal (a última sem limite)
     * @param deducaoPorDependente dedução mensal por dependente
     * @param descontoSimplificado desconto simplificado mensal (alternativo às deduções legais)
     * @param redutor              redutor mensal; {@code null} se a tabela não tiver
     * @param vigencia             descrição da vigência
     */
    public CalculoIrrf(List<FaixaTributaria> faixas, BigDecimal deducaoPorDependente,
                       BigDecimal descontoSimplificado, Redutor redutor, String vigencia) {
        this.faixas = List.copyOf(faixas);
        this.deducaoPorDependente = deducaoPorDependente;
        this.descontoSimplificado = descontoSimplificado;
        this.redutor = redutor;
        this.vigencia = vigencia;
    }

    @Override
    public String getNome() {
        return "IRRF";
    }

    @Override
    public ResultadoTributo calcular(BaseTributavel base) {
        BigDecimal bruto = base.rendimentoBruto();
        BigDecimal deducoesLegais = base.inssRetido()
                .add(deducaoPorDependente.multiply(BigDecimal.valueOf(base.dependentes())));
        BigDecimal deducao = deducoesLegais.max(descontoSimplificado);
        BigDecimal baseCalculo = bruto.subtract(deducao).max(BigDecimal.ZERO);

        FaixaTributaria faixa = faixas.stream().filter(f -> f.contem(baseCalculo)).findFirst()
                .orElse(faixas.get(faixas.size() - 1));
        BigDecimal imposto = Formatos.centavos(
                baseCalculo.multiply(faixa.aliquota()).subtract(faixa.parcelaDeduzir()).max(BigDecimal.ZERO));

        BigDecimal reducao = calcularReducao(bruto, imposto);
        String descricao = (faixa.aliquota().signum() == 0 ? "Isento" : faixa.aliquotaTexto())
                + (deducao.equals(descontoSimplificado) && deducoesLegais.compareTo(descontoSimplificado) < 0
                ? ", desconto simplificado" : ", deduções legais")
                + " (tabela " + vigencia + ")";
        return new ResultadoTributo(getNome(), Formatos.centavos(baseCalculo), descricao, imposto, reducao);
    }

    private BigDecimal calcularReducao(BigDecimal bruto, BigDecimal imposto) {
        if (redutor == null || imposto.signum() == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal reducao;
        if (bruto.compareTo(redutor.limiteIsencao()) <= 0) {
            reducao = redutor.reducaoMaxima();
        } else if (bruto.compareTo(redutor.limiteReducao()) <= 0) {
            reducao = redutor.constante().subtract(redutor.fator().multiply(bruto)).max(BigDecimal.ZERO);
        } else {
            reducao = BigDecimal.ZERO;
        }
        return Formatos.centavos(reducao.min(imposto));
    }
}
