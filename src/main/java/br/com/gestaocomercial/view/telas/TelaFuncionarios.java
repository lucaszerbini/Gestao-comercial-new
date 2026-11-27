package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.model.Funcionario;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.util.Validacoes;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Coluna.Formato;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Dialogos;
import br.com.gestaocomercial.view.componentes.Mascara;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.PainelFormulario;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;
import br.com.gestaocomercial.view.formularios.FormularioFuncionario;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.time.LocalDate;
import java.util.List;
import java.util.function.BiFunction;

/**
 * Funcionários: cadastro, demissão e cálculos de salário e férias.
 *
 * @serial exclude
 */
public class TelaFuncionarios extends TelaCrudBase<Funcionario> {

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     */
    public TelaFuncionarios(Servicos servicos) {
        super(servicos, "Funcionários", "Cadastro e folha (INSS e IRRF 2026)");
        tabela.setCorDaLinha(f -> f.isAtivo() ? null : Tema.TEXTO_2);
    }

    @Override
    protected List<Coluna<Funcionario>> colunas() {
        return List.of(
                Coluna.texto("Nome", Funcionario::getNome),
                Coluna.de("CPF", Formato.TEXTO, Funcionario::getCpf, 130),
                Coluna.de("Cargo", Formato.TEXTO, Funcionario::getCargo, 140),
                Coluna.de("Salário base", Formato.MOEDA, Funcionario::getSalarioBase, 110),
                Coluna.de("Dep.", Formato.NUMERO, f -> (long) f.getDependentes(), 50),
                Coluna.de("Admissão", Formato.DATA, Funcionario::getDataAdmissao, 100),
                Coluna.de("Situação", Formato.TEXTO, f -> f.isAtivo() ? "Ativo"
                        : "Demitido em " + Formatos.data(f.getDataDemissao()), 150));
    }

    @Override
    protected List<Funcionario> carregar(String texto, boolean incluirInativos) {
        return servicos.funcionarios().listar(texto, incluirInativos);
    }

    @Override
    protected String rotuloExcluir() {
        return "Registrar demissão";
    }

    @Override
    protected void novo() {
        new FormularioFuncionario(servicos.funcionarios(), null).exibir(this, "Novo funcionário")
                .ifPresent(f -> atualizar());
    }

    @Override
    protected void editar(Funcionario item) {
        if (!item.isAtivo()) {
            Mensagens.aviso(this, "Funcionário demitido não pode ser editado.");
            return;
        }
        new FormularioFuncionario(servicos.funcionarios(), item).exibir(this, "Editar funcionário")
                .ifPresent(f -> atualizar());
    }

    @Override
    protected void excluir(Funcionario item) {
        if (!item.isAtivo()) {
            Mensagens.aviso(this, item.getNome() + " já está demitido(a).");
            return;
        }
        JTextField campoData = Componentes.campo(Mascara.DATA);
        campoData.setText(Formatos.data(LocalDate.now()));
        PainelFormulario painel = new PainelFormulario();
        painel.adicionar("Data da demissão *", campoData);
        while (true) {
            int opcao = JOptionPane.showConfirmDialog(this, painel, "Registrar demissão de " + item.getNome(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (opcao != JOptionPane.OK_OPTION) {
                return;
            }
            painel.limparErros();
            String erro = erroDaDemissao(campoData.getText(), item.getDataAdmissao());
            if (erro == null) {
                LocalDate data = Formatos.data(campoData.getText(), "Data da demissão");
                Tarefa.executar(this, () -> {
                    servicos.funcionarios().demitir(item.getId(), data);
                    return null;
                }, r -> atualizar());
                return;
            }
            painel.mostrarErros(List.of(erro)); // reabre a janela com a mensagem ao lado do campo
        }
    }

    /* Mesmas regras do serviço (FuncionarioService.demitir), conferidas antes de enviar. */
    private static String erroDaDemissao(String texto, LocalDate admissao) {
        if (Formatos.vazio(texto)) {
            return "Data da demissão: obrigatória.";
        }
        if (Validacoes.digitos(texto).length() < 8) {
            return "Data da demissão: data incompleta, use dd/mm/aaaa.";
        }
        LocalDate data;
        try {
            data = Formatos.data(texto, "Data da demissão");
        } catch (RuntimeException e) {
            return "Data da demissão: data inexistente (" + texto.trim() + ").";
        }
        if (admissao != null && data.isBefore(admissao)) {
            return "Data da demissão: não pode ser anterior à admissão (" + Formatos.data(admissao) + ").";
        }
        return null;
    }

    @Override
    protected void botoesExtras(JPanel painel) {
        painel.add(botaoCalculo("Calcular férias", "Férias", PainelCalculoFolha::ferias));
        painel.add(botaoCalculo("Calcular salário", "Salário líquido", PainelCalculoFolha::salario));
    }

    private JButton botaoCalculo(String rotulo, String titulo,
                                 BiFunction<br.com.gestaocomercial.service.FuncionarioService, Funcionario, PainelCalculoFolha> fabrica) {
        JButton b = Componentes.botao(rotulo);
        b.addActionListener(e -> comSelecionado(f -> {
            if (!f.isAtivo()) {
                Mensagens.aviso(this, "Funcionário demitido.");
                return;
            }
            Dialogos.mostrar(this, titulo + " — " + f.getNome(), fabrica.apply(servicos.funcionarios(), f));
        }));
        return b;
    }
}
