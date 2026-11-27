package br.com.gestaocomercial.model;

import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.util.Validacoes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Funcionário da empresa.
 * <p>
 * O número de dependentes entra no cálculo do IRRF (dedução por dependente);
 * no sistema original a função aceitava dependentes, mas o valor nunca era informado.
 * </p>
 */
public class Funcionario extends EntidadeCadastro implements Validavel {

    /**
     * Cria um funcionário vazio.
     */
    public Funcionario() {
    }

    private String nome;
    private String cpf;
    private String cargo;
    private BigDecimal salarioBase;
    private int dependentes;
    private LocalDate dataAdmissao;
    private LocalDate dataDemissao;

    @Override
    public List<String> validar() {
        List<String> erros = new ArrayList<>();
        if (Formatos.vazio(nome) || nome.length() < 2) {
            erros.add("Nome: informe ao menos 2 caracteres.");
        }
        if (!Validacoes.cpfValido(cpf)) {
            erros.add("CPF: inválido (confira os dígitos).");
        }
        if (Formatos.vazio(cargo) || cargo.length() < 2) {
            erros.add("Cargo: informe ao menos 2 caracteres.");
        }
        if (salarioBase == null || salarioBase.signum() <= 0) {
            erros.add("Salário base: deve ser maior que zero.");
        } else if (!br.com.gestaocomercial.util.Validacoes.centavosValidos(salarioBase)) {
            erros.add("Salário base: use no máximo 2 casas decimais.");
        }
        if (dependentes < 0) {
            erros.add("Dependentes: não pode ser negativo.");
        }
        if (dataAdmissao == null) {
            erros.add("Data de admissão: obrigatória.");
        } else if (dataAdmissao.isAfter(LocalDate.now())) {
            erros.add("Data de admissão: não pode estar no futuro.");
        }
        return erros;
    }

    @Override
    public String getDescricaoResumida() {
        return nome + " — " + cargo;
    }

    /**
     * Retorna nome completo.
     *
     * @return nome completo
     */
    public String getNome() { return nome; }
    /**
     * Define nome completo.
     *
     * @param nome nome completo
     */
    public void setNome(String nome) { this.nome = Formatos.limpar(nome); }
    /**
     * Retorna cPF formatado.
     *
     * @return CPF formatado
     */
    public String getCpf() { return cpf; }
    /**
     * Define cPF com ou sem pontuação.
     *
     * @param cpf CPF com ou sem pontuação
     */
    public void setCpf(String cpf) { this.cpf = cpf == null ? null : Validacoes.formatarDocumento(cpf.trim()); }
    /**
     * Retorna cargo.
     *
     * @return cargo
     */
    public String getCargo() { return cargo; }
    /**
     * Define cargo.
     *
     * @param cargo cargo
     */
    public void setCargo(String cargo) { this.cargo = Formatos.limpar(cargo); }
    /**
     * Retorna salário base mensal.
     *
     * @return salário base mensal
     */
    public BigDecimal getSalarioBase() { return salarioBase; }
    /**
     * Define salário base mensal.
     *
     * @param salarioBase salário base mensal
     */
    public void setSalarioBase(BigDecimal salarioBase) { this.salarioBase = salarioBase; }
    /**
     * Retorna número de dependentes para IRRF.
     *
     * @return número de dependentes para IRRF
     */
    public int getDependentes() { return dependentes; }
    /**
     * Define número de dependentes para IRRF.
     *
     * @param dependentes número de dependentes para IRRF
     */
    public void setDependentes(int dependentes) { this.dependentes = dependentes; }
    /**
     * Retorna data de admissão.
     *
     * @return data de admissão
     */
    public LocalDate getDataAdmissao() { return dataAdmissao; }
    /**
     * Define data de admissão.
     *
     * @param dataAdmissao data de admissão
     */
    public void setDataAdmissao(LocalDate dataAdmissao) { this.dataAdmissao = dataAdmissao; }
    /**
     * Retorna data de demissão, ou {@code null} se ativo.
     *
     * @return data de demissão, ou {@code null} se ativo
     */
    public LocalDate getDataDemissao() { return dataDemissao; }
    /**
     * Define data de demissão.
     *
     * @param dataDemissao data de demissão
     */
    public void setDataDemissao(LocalDate dataDemissao) { this.dataDemissao = dataDemissao; }
}
