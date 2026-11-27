package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.model.Funcionario;
import br.com.gestaocomercial.service.FuncionarioService;
import br.com.gestaocomercial.service.calculo.CalculadoraFolha.CalculoFerias;
import br.com.gestaocomercial.service.calculo.CalculadoraFolha.CalculoSalario;
import br.com.gestaocomercial.service.calculo.ResultadoTributo;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.view.componentes.CampoMoeda;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Coluna.Formato;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mascara;
import br.com.gestaocomercial.view.componentes.ModeloTabela;
import br.com.gestaocomercial.view.componentes.PainelFormulario;
import br.com.gestaocomercial.view.componentes.Tabela;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Demonstrativos de salário e de férias (INSS e IRRF com as tabelas vigentes),
 * exibidos linha a linha como em um holerite.
 *
 * @serial exclude
 */
public class PainelCalculoFolha extends JPanel {

    /**
     * Linha do demonstrativo.
     *
     * @param descricao  descrição do provento ou desconto
     * @param referencia faixa, alíquota ou observação
     * @param valor      valor (negativo para descontos)
     */
    record Linha(String descricao, String referencia, BigDecimal valor) {
    }

    private final ModeloTabela<Linha> modelo = new ModeloTabela<>(List.of(
            Coluna.texto("Descrição", Linha::descricao),
            Coluna.texto("Referência", Linha::referencia),
            Coluna.de("Valor", Formato.MOEDA, Linha::valor, 120)));

    private PainelCalculoFolha(PainelFormulario entradas, JButton calcular) {
        super(new BorderLayout(0, 12));
        JPanel topo = new JPanel(new BorderLayout(12, 0));
        topo.setOpaque(false);
        topo.add(entradas, BorderLayout.CENTER);
        topo.add(calcular, BorderLayout.EAST);
        add(topo, BorderLayout.NORTH);
        Tabela<Linha> tabela = new Tabela<>(modelo);
        tabela.setCorDaLinha(l -> l.descricao().startsWith("(=)") ? Tema.AZUL
                : l.valor() != null && l.valor().signum() < 0 ? Tema.VERMELHO : null);
        JScrollPane rolagem = Componentes.rolagem(tabela);
        rolagem.setPreferredSize(new Dimension(640, 330));
        add(rolagem, BorderLayout.CENTER);
    }

    /**
     * Retorna painel de cálculo de salário.
     *
     * @param servico     serviço de funcionários
     * @param funcionario funcionário
     * @return painel de cálculo de salário
     */
    public static PainelCalculoFolha salario(FuncionarioService servico, Funcionario funcionario) {
        JTextField mes = Componentes.campo(Mascara.MES);
        mes.setText(YearMonth.now().format(DateTimeFormatter.ofPattern("MM/yyyy")));
        CampoMoeda beneficios = Componentes.campoMoeda();
        CampoMoeda descontos = Componentes.campoMoeda();
        PainelFormulario f = new PainelFormulario();
        f.adicionar("Funcionário", Componentes.rotulo(funcionario.getNome() + " — "
                + funcionario.getDependentes() + " dependente(s)", 13, Tema.TEXTO, true));
        f.adicionar("Mês de referência", mes);
        f.adicionarPar("Outros benefícios", beneficios, "Outros descontos", descontos);
        JButton calcular = Componentes.botaoPrimario("Calcular");
        PainelCalculoFolha painel = new PainelCalculoFolha(f, calcular);
        calcular.addActionListener(e -> {
            f.limparErros();
            try {
                YearMonth ym = YearMonth.parse(mes.getText().trim(), DateTimeFormatter.ofPattern("MM/yyyy"));
                BigDecimal b = beneficios.getValor();
                BigDecimal d = descontos.getValor();
                Tarefa.executar(painel, () -> servico.calcularSalario(funcionario.getId(), ym, b, d), painel::mostrar);
            } catch (DateTimeParseException ex) {
                f.mostrarErros(List.of("Mês de referência: mês inexistente ou incompleto, use mm/aaaa (01 a 12)."));
            } catch (RuntimeException ex) {
                br.com.gestaocomercial.view.componentes.Mensagens.erro(painel, ex);
            }
        });
        return painel;
    }

    /**
     * Retorna painel de cálculo de férias.
     *
     * @param servico     serviço de funcionários
     * @param funcionario funcionário
     * @return painel de cálculo de férias
     */
    public static PainelCalculoFolha ferias(FuncionarioService servico, Funcionario funcionario) {
        JTextField dias = Componentes.campo(4, "30");
        dias.setText("30");
        JCheckBox abono = new JCheckBox("Vender 10 dias (abono pecuniário)");
        abono.setOpaque(false);
        abono.addActionListener(e -> dias.setEnabled(!abono.isSelected()));
        PainelFormulario f = new PainelFormulario();
        f.adicionar("Funcionário", Componentes.rotulo(funcionario.getNome() + " — admitido em "
                + Formatos.data(funcionario.getDataAdmissao()), 13, Tema.TEXTO, true));
        f.adicionarPar("Dias de férias", dias, "", abono);
        JButton calcular = Componentes.botaoPrimario("Calcular");
        PainelCalculoFolha painel = new PainelCalculoFolha(f, calcular);
        calcular.addActionListener(e -> {
            try {
                Integer d = Formatos.inteiro(dias.getText(), "Dias de férias");
                int qtd = d == null ? 30 : d;
                boolean vender = abono.isSelected();
                Tarefa.executar(painel, () -> servico.calcularFerias(funcionario.getId(), qtd, vender), painel::mostrar);
            } catch (RuntimeException ex) {
                br.com.gestaocomercial.view.componentes.Mensagens.erro(painel, ex);
            }
        });
        return painel;
    }

    private void mostrar(CalculoSalario c) {
        List<Linha> l = new ArrayList<>();
        l.add(new Linha("Salário base", c.mesReferencia().format(DateTimeFormatter.ofPattern("MM/yyyy")), c.salarioBase()));
        if (c.outrosBeneficios().signum() > 0) {
            l.add(new Linha("Outros benefícios", "", c.outrosBeneficios()));
        }
        l.add(new Linha("(=) Salário bruto", "", c.bruto()));
        adicionarTributos(l, c.inss(), c.irrf(), c.bruto());
        if (c.outrosDescontos().signum() > 0) {
            l.add(new Linha("Outros descontos", "", c.outrosDescontos().negate()));
        }
        l.add(new Linha("(=) Salário líquido", "", c.liquido()));
        modelo.setDados(l);
    }

    private void mostrar(CalculoFerias c) {
        List<Linha> l = new ArrayList<>();
        String periodo = "Período aquisitivo " + Formatos.data(c.periodoInicio()) + " a " + Formatos.data(c.periodoFim());
        l.add(new Linha("Férias (" + c.diasGozo() + " dias)", periodo, c.valorFerias()));
        l.add(new Linha("1/3 constitucional", "", c.tercoConstitucional()));
        if (c.diasAbono() > 0) {
            l.add(new Linha("Abono pecuniário (" + c.diasAbono() + " dias + 1/3)", "isento de INSS/IRRF", c.valorAbono()));
        }
        l.add(new Linha("(=) Total bruto", "", c.totalBruto()));
        adicionarTributos(l, c.inss(), c.irrf(), c.valorFerias().add(c.tercoConstitucional()));
        l.add(new Linha("(=) Total líquido", "", c.totalLiquido()));
        modelo.setDados(l);
    }

    private static void adicionarTributos(List<Linha> l, ResultadoTributo inss, ResultadoTributo irrf, BigDecimal base) {
        l.add(new Linha("INSS", inss.faixa() + " — efetivo " + Formatos.quantidade(inss.aliquotaEfetiva(base)) + "%",
                inss.valor().negate()));
        l.add(new Linha("IRRF pela tabela", irrf.faixa() + " — base " + Formatos.moeda(irrf.baseCalculo()),
                irrf.valorApurado().negate()));
        if (irrf.reducao().signum() > 0) {
            l.add(new Linha("Redução do IRRF", "Lei 15.270/2025", irrf.reducao()));
        }
        l.add(new Linha("IRRF retido", "", irrf.valor().negate()));
    }
}
