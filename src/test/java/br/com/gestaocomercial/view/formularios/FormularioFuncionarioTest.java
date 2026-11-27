package br.com.gestaocomercial.view.formularios;

import br.com.gestaocomercial.model.Funcionario;
import br.com.gestaocomercial.service.FuncionarioService;
import br.com.gestaocomercial.view.componentes.CampoMoeda;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JTextField;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Botão Salvar de ponta a ponta, sem abrir janela: com campo inválido, as mensagens aparecem
 * embaixo de cada campo e nada é enviado ao serviço.
 */
class FormularioFuncionarioTest {

    /** Serviço que só registra se foi chamado (não acessa banco). */
    private static final class ServicoEspiao extends FuncionarioService {
        final AtomicBoolean chamado = new AtomicBoolean();

        ServicoEspiao() {
            super(null, null);
        }

        @Override
        public Funcionario salvar(Funcionario f) {
            chamado.set(true);
            return f;
        }
    }

    private static <T> T campo(Object form, String nome, Class<T> tipo) throws ReflectiveOperationException {
        var f = form.getClass().getDeclaredField(nome);
        f.setAccessible(true);
        return tipo.cast(f.get(form));
    }

    @Test
    void camposInvalidosMostramErroAoLadoENaoEnviam() throws Exception {
        ServicoEspiao servico = new ServicoEspiao();
        FormularioFuncionario form = new FormularioFuncionario(servico, null);
        campo(form, "nome", JTextField.class).setText(" ");
        campo(form, "cpf", JTextField.class).setText("11111111111");
        campo(form, "cargo", JTextField.class).setText("Atendente");
        campo(form, "admissao", JTextField.class).setText("31022026");

        form.salvar(new JButton());

        assertFalse(servico.chamado.get(), "não pode enviar com campo inválido");
        assertEquals("Informe ao menos 2 caracteres.", form.form.erroDoCampo("Nome"));
        assertEquals("Inválido (confira os dígitos).", form.form.erroDoCampo("CPF"));
        assertEquals("Deve ser maior que zero.", form.form.erroDoCampo("Salário base"));
        assertEquals("Data inexistente (31/02/2026).", form.form.erroDoCampo("Data de admissão"));
        assertNull(form.form.erroDoCampo("Cargo"));
        JComponent cpf = campo(form, "cpf", JTextField.class);
        assertEquals("error", cpf.getClientProperty("JComponent.outline"), "borda de erro no campo");
    }

    @Test
    void dataFuturaEIncompleta() throws Exception {
        ServicoEspiao servico = new ServicoEspiao();
        FormularioFuncionario form = new FormularioFuncionario(servico, null);
        campo(form, "nome", JTextField.class).setText("Ana Costa");
        campo(form, "cpf", JTextField.class).setText("12345678909");
        campo(form, "cargo", JTextField.class).setText("Atendente");
        campo(form, "salario", CampoMoeda.class).setValor(new BigDecimal("2500"));

        campo(form, "admissao", JTextField.class).setText("1211");
        form.salvar(new JButton());
        assertEquals("Data incompleta, use dd/mm/aaaa.", form.form.erroDoCampo("Data de admissão"));

        LocalDate amanha = LocalDate.now().plusDays(1);
        campo(form, "admissao", JTextField.class).setText(br.com.gestaocomercial.util.Formatos.data(amanha));
        form.salvar(new JButton());
        assertEquals("Não pode estar no futuro.", form.form.erroDoCampo("Data de admissão"));
        assertFalse(servico.chamado.get());
    }

    @Test
    void tudoValidoLimpaErrosEEnviaComValorNumerico() throws Exception {
        ServicoEspiao servico = new ServicoEspiao();
        FormularioFuncionario form = new FormularioFuncionario(servico, null);
        form.salvar(new JButton()); // primeiro sem nada: erros aparecem
        assertTrue(form.form.temErros());

        campo(form, "nome", JTextField.class).setText("Ana Costa");
        campo(form, "cpf", JTextField.class).setText("12345678909");
        campo(form, "cargo", JTextField.class).setText("Atendente");
        CampoMoeda salario = campo(form, "salario", CampoMoeda.class);
        for (char ch : "250000".toCharArray()) {
            salario.getDocument().insertString(salario.getDocument().getLength(), String.valueOf(ch), null);
        }
        campo(form, "admissao", JTextField.class).setText("01032024");
        Funcionario coletado = form.coletar();
        assertEquals(new BigDecimal("2500.00"), coletado.getSalarioBase());
        assertEquals("123.456.789-09", coletado.getCpf());
        assertEquals(LocalDate.of(2024, 3, 1), coletado.getDataAdmissao());

        form.salvar(new JButton());
        assertFalse(form.form.temErros(), "erros anteriores somem");
        // o envio roda em segundo plano (SwingWorker); espera até 5 s
        for (int i = 0; i < 50 && !servico.chamado.get(); i++) {
            Thread.sleep(100);
        }
        assertTrue(servico.chamado.get(), "com tudo válido, envia ao serviço");
    }
}
