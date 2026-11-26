package br.com.gestaocomercial.util;

import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.Endereco;
import br.com.gestaocomercial.model.LancamentoFinanceiro;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.TipoLancamento;
import br.com.gestaocomercial.model.UnidadeMedida;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras de validação dos campos (as mesmas usadas pela tela e pelo serviço). */
class ValidacaoDeCamposTest {

    @Test
    void cpfExigeOnzeDigitosEVerificadores() {
        assertTrue(Validacoes.cpfValido("529.982.247-25"));
        assertTrue(Validacoes.cpfValido("52998224725"));
        assertFalse(Validacoes.cpfValido("529.982.247-26"), "dígito verificador errado");
        assertFalse(Validacoes.cpfValido("111.111.111-11"), "sequência repetida");
        assertFalse(Validacoes.cpfValido("529.982.247-2"), "10 dígitos");
    }

    @Test
    void cnpjExigeQuatorzeDigitosEVerificadores() {
        assertTrue(Validacoes.cnpjValido("11.222.333/0001-81"));
        assertFalse(Validacoes.cnpjValido("11.222.333/0001-80"));
        assertFalse(Validacoes.cnpjValido("00.000.000/0000-00"));
        assertFalse(Validacoes.cnpjValido("11.222.333/0001"));
    }

    @Test
    void telefoneExigeDddEOnzeDigitos() {
        assertTrue(Validacoes.telefoneValido("(19) 99999-0001"));
        assertTrue(Validacoes.telefoneValido("11987654321"));
        assertTrue(Validacoes.telefoneValido("(99) 91234-5678"));
        assertFalse(Validacoes.telefoneValido("(19) 3333-4444"), "10 dígitos (fixo) não é aceito");
        assertFalse(Validacoes.telefoneValido("(10) 99999-0001"), "DDD abaixo de 11");
        assertFalse(Validacoes.telefoneValido("(01) 99999-0001"));
        assertFalse(Validacoes.telefoneValido("(19) 99999-00012"), "12 dígitos");
        assertFalse(Validacoes.telefoneValido("   "));
    }

    @Test
    void cepEEmail() {
        assertTrue(Validacoes.cepValido("13334-100"));
        assertTrue(Validacoes.cepValido("13334100"));
        assertFalse(Validacoes.cepValido("1333-100"));
        assertTrue(Validacoes.emailValido("maria@exemplo.com.br"));
        assertFalse(Validacoes.emailValido("maria@"));
        assertFalse(Validacoes.emailValido("maria exemplo.com"));
    }

    @Test
    void datasInexistentesSaoRecusadas() {
        assertEquals(LocalDate.of(2026, 11, 12), Formatos.data("12/11/2026", "Data"));
        assertEquals(LocalDate.of(2028, 2, 29), Formatos.data("29/02/2028", "Data"), "ano bissexto");
        assertThrows(ValidacaoException.class, () -> Formatos.data("31/02/2026", "Data"));
        assertThrows(ValidacaoException.class, () -> Formatos.data("29/02/2025", "Data"));
        assertThrows(ValidacaoException.class, () -> Formatos.data("10/13/2026", "Data"));
        assertThrows(ValidacaoException.class, () -> Formatos.data("00/01/2026", "Data"));
    }

    @Test
    void valoresEmReaisComNoMaximoDuasCasas() {
        assertTrue(Validacoes.centavosValidos(new BigDecimal("12.50")));
        assertTrue(Validacoes.centavosValidos(new BigDecimal("12.500")), "zero à direita não conta");
        assertFalse(Validacoes.centavosValidos(new BigDecimal("12.505")));

        Produto p = new Produto();
        p.setNome("Café");
        p.setCodigoBarras("7891000100103");
        p.setPrecoCusto(BigDecimal.ONE);
        p.setPrecoVenda(new BigDecimal("15.999"));
        p.setEstoqueAtual(BigDecimal.ZERO);
        p.setEstoqueMinimo(BigDecimal.ZERO);
        p.setUnidade(UnidadeMedida.UN);
        assertEquals(java.util.List.of("Preço de venda: use no máximo 2 casas decimais."), p.validar());

        LancamentoFinanceiro l = new LancamentoFinanceiro();
        l.setTipo(TipoLancamento.DESPESA);
        l.setCategoria("Aluguel");
        l.setDescricao("Aluguel do mês");
        l.setValor(new BigDecimal("0.001"));
        l.setData(LocalDate.now());
        assertTrue(l.validar().contains("Valor: use no máximo 2 casas decimais."));
    }

    @Test
    void camposObrigatoriosNaoAceitamSoEspacos() {
        Endereco e = new Endereco();
        e.setLogradouro("   ");
        e.setNumero(" ");
        e.setBairro("Centro");
        e.setCidade("Indaiatuba");
        e.setEstado("SP");
        e.setCep("13334100");
        Cliente c = new Cliente();
        c.setNome("  ");
        c.setTelefone("(19) 99999-0001");
        c.setEndereco(e);
        var erros = c.validar();
        assertTrue(erros.contains("Nome: informe ao menos 2 caracteres."), erros.toString());
        assertTrue(erros.stream().anyMatch(m -> m.startsWith("Logradouro:")), erros.toString());
        assertTrue(erros.stream().anyMatch(m -> m.startsWith("Número:")), erros.toString());
    }
}
