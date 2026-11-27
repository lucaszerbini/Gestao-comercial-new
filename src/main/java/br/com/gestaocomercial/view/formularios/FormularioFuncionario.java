package br.com.gestaocomercial.view.formularios;

import br.com.gestaocomercial.model.Funcionario;
import br.com.gestaocomercial.service.FuncionarioService;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.view.componentes.CampoMoeda;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mascara;

import javax.swing.JTextField;

/**
 * Cadastro e edição de funcionário.
 *
 * @serial exclude
 */
public class FormularioFuncionario extends FormularioBase<Funcionario> {

    private final FuncionarioService servico;
    private final Funcionario funcionario;

    private final JTextField nome = Componentes.campo(26, null);
    private final JTextField cpf = Componentes.campo(Mascara.CPF);
    private final JTextField cargo = Componentes.campo(16, null);
    private final CampoMoeda salario = Componentes.campoMoeda();
    private final JTextField dependentes = Componentes.campo(4, "0");
    private final JTextField admissao = Componentes.campo(Mascara.DATA);

    /**
     * Monta o formulário com os campos preenchidos.
     *
     * @param servico   serviço de funcionários
     * @param existente funcionário a editar, ou {@code null} para novo
     */
    public FormularioFuncionario(FuncionarioService servico, Funcionario existente) {
        this.servico = servico;
        this.funcionario = existente != null ? existente : new Funcionario();
        form.adicionar("Nome *", nome);
        form.adicionarPar("CPF *", cpf, "Cargo *", cargo);
        form.adicionarPar("Salário base *", salario, "Dependentes (IRRF)", dependentes);
        form.adicionar("Data de admissão *", admissao);
        nome.setText(funcionario.getNome());
        cpf.setText(funcionario.getCpf());
        cargo.setText(funcionario.getCargo());
        salario.setValor(funcionario.getSalarioBase());
        dependentes.setText(String.valueOf(funcionario.getDependentes()));
        admissao.setText(Formatos.data(funcionario.getDataAdmissao()));
    }

    @Override
    protected Funcionario coletar() {
        funcionario.setNome(nome.getText());
        funcionario.setCpf(cpf.getText());
        funcionario.setCargo(cargo.getText());
        funcionario.setSalarioBase(salario.getValor());
        Integer dep = lerInteiro(dependentes, "Dependentes");
        funcionario.setDependentes(dep == null ? 0 : dep);
        funcionario.setDataAdmissao(lerData(admissao, "Data de admissão"));
        return funcionario;
    }

    @Override
    protected Funcionario gravar(Funcionario objeto) {
        return servico.salvar(objeto);
    }
}
