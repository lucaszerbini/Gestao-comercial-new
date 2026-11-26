package br.com.gestaocomercial.service;

import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.Endereco;
import br.com.gestaocomercial.model.Funcionario;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.UnidadeMedida;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Objetos válidos usados pelos testes de integração. */
final class Exemplos {

    private Exemplos() {
    }

    static Cliente cliente(String nome, String documento) {
        Endereco e = new Endereco();
        e.setLogradouro("Rua das Flores");
        e.setNumero("120");
        e.setBairro("Centro");
        e.setCidade("Indaiatuba");
        e.setEstado("SP");
        e.setCep("13330000");
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setTelefone("(19) 99999-0001");
        c.setEmail("cliente@exemplo.com");
        c.setDocumento(documento);
        c.setEndereco(e);
        return c;
    }

    static Produto produto(String nome, String codigo, String preco, String estoque) {
        Produto p = new Produto();
        p.setNome(nome);
        p.setCodigoBarras(codigo);
        p.setPrecoCusto(new BigDecimal("1.00"));
        p.setPrecoVenda(new BigDecimal(preco));
        p.setEstoqueAtual(new BigDecimal(estoque));
        p.setEstoqueMinimo(BigDecimal.ONE);
        p.setUnidade(UnidadeMedida.UN);
        p.setCategoria("Testes");
        return p;
    }

    static Funcionario funcionario(String nome, String cpf) {
        Funcionario f = new Funcionario();
        f.setNome(nome);
        f.setCpf(cpf);
        f.setCargo("Atendente");
        f.setSalarioBase(new BigDecimal("2500.00"));
        f.setDependentes(1);
        f.setDataAdmissao(LocalDate.of(2024, 3, 1));
        return f;
    }
}
