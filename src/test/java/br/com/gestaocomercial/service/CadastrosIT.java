package br.com.gestaocomercial.service;

import br.com.gestaocomercial.dao.ProdutoDao;
import br.com.gestaocomercial.exception.RegistroNaoEncontradoException;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.ConfiguracaoEntrega;
import br.com.gestaocomercial.model.Funcionario;
import br.com.gestaocomercial.model.LancamentoFinanceiro;
import br.com.gestaocomercial.model.MovimentacaoEstoque;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.TipoLancamento;
import br.com.gestaocomercial.model.TipoMovimentacao;
import br.com.gestaocomercial.model.UnidadeMedida;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CRUD de cada cadastro contra o MySQL real (banco de teste). */
class CadastrosIT {

    private Servicos s;

    @BeforeEach
    void preparar() {
        s = Servicos.criar(BancoDeTeste.conexoes());
        BancoDeTeste.limpar();
    }

    @Test
    void clienteCrudCompleto() {
        Cliente novo = s.clientes().salvar(Exemplos.cliente("José da Conceição", "52998224725"));
        assertNotNull(novo.getId());

        Cliente lido = s.clientes().buscar(novo.getId());
        assertEquals("José da Conceição", lido.getNome());
        assertEquals("529.982.247-25", lido.getDocumento());
        assertEquals("13330-000", lido.getEndereco().getCep());
        assertTrue(lido.isAtivo());
        assertNotNull(lido.getCriadoEm());

        assertEquals(1, s.clientes().listar("Concei", false).size());
        assertEquals(1, s.clientes().listar("529.982", false).size());
        assertEquals(0, s.clientes().listar("inexistente", false).size());

        lido.setNome("José da Conceição Filho");
        lido.getEndereco().setLatitude(new BigDecimal("-23.090000"));
        lido.getEndereco().setLongitude(new BigDecimal("-47.218000"));
        s.clientes().salvar(lido);
        Cliente editado = s.clientes().buscar(novo.getId());
        assertEquals("José da Conceição Filho", editado.getNome());
        assertEquals(0, new BigDecimal("-23.09").compareTo(editado.getEndereco().getLatitude()));

        s.clientes().inativar(novo.getId());
        assertEquals(0, s.clientes().listar("", false).size());
        assertEquals(1, s.clientes().listar("", true).size());
        assertThrows(RegistroNaoEncontradoException.class, () -> s.clientes().inativar(novo.getId()));
        assertThrows(RegistroNaoEncontradoException.class, () -> s.clientes().salvar(editado));
    }

    @Test
    void produtoCrudEstoqueEHistorico() {
        Produto p = s.produtos().salvar(Exemplos.produto("Café 500 g", "7891000100103", "15.90", "10"));
        assertNotNull(p.getId());
        assertEquals(1, s.produtos().historico(p.getId()).size(), "estoque inicial vira movimentação");

        assertEquals(p.getId(), s.produtos().buscarPorCodigoBarras(" 7891000100103 ").orElseThrow().getId());
        assertEquals(List.of("Testes"), s.produtos().listarCategorias());
        assertEquals(1, s.produtos().listar("Café", false).size());

        p.setPrecoVenda(new BigDecimal("16.50"));
        p.setEstoqueAtual(new BigDecimal("999"));
        s.produtos().salvar(p);
        Produto editado = s.produtos().buscar(p.getId());
        assertEquals(0, new BigDecimal("16.50").compareTo(editado.getPrecoVenda()));
        assertEquals(0, BigDecimal.TEN.compareTo(editado.getEstoqueAtual()), "edição não altera o estoque");

        assertEquals(0, new BigDecimal("15").compareTo(
                s.produtos().movimentar(p.getId(), TipoMovimentacao.ENTRADA, new BigDecimal("5"), "Compra").getEstoqueAtual()));
        assertEquals(0, new BigDecimal("12").compareTo(
                s.produtos().movimentar(p.getId(), TipoMovimentacao.SAIDA, new BigDecimal("3"), "Perda").getEstoqueAtual()));
        assertEquals(0, BigDecimal.ONE.compareTo(
                s.produtos().movimentar(p.getId(), TipoMovimentacao.AJUSTE, BigDecimal.ONE, "Inventário").getEstoqueAtual()));
        assertThrows(RegraNegocioException.class,
                () -> s.produtos().movimentar(p.getId(), TipoMovimentacao.SAIDA, new BigDecimal("2"), "Perda"));
        assertThrows(RegraNegocioException.class,
                () -> s.produtos().movimentar(p.getId(), TipoMovimentacao.ENTRADA, new BigDecimal("0.5"), "Compra"));

        List<MovimentacaoEstoque> hist = s.produtos().historico(p.getId());
        assertEquals(4, hist.size(), "saída recusada não grava movimentação");
        assertEquals(TipoMovimentacao.AJUSTE, hist.get(0).getTipo());
        assertEquals("Café 500 g", hist.get(0).getProdutoNome());

        assertEquals(1, s.produtos().listarEstoqueBaixo().size());

        s.produtos().inativar(p.getId());
        assertTrue(s.produtos().buscarPorCodigoBarras("7891000100103").isEmpty());
        assertThrows(RegistroNaoEncontradoException.class, () -> s.produtos().buscar(p.getId()));
        assertEquals(1, s.produtos().listar("", true).size());
    }

    @Test
    void produtoFracionadoEmKg() {
        Produto queijo = Exemplos.produto("Queijo", "2000000000046", "44.90", "2.500");
        queijo.setUnidade(UnidadeMedida.KG);
        queijo = s.produtos().salvar(queijo);
        Produto depois = s.produtos().movimentar(queijo.getId(), TipoMovimentacao.SAIDA, new BigDecimal("0.750"), "Venda balcão");
        assertEquals(0, new BigDecimal("1.750").compareTo(depois.getEstoqueAtual()));
    }

    @Test
    void codigoDeBarrasDuplicado() throws SQLException {
        s.produtos().salvar(Exemplos.produto("Arroz", "7891000000001", "27.90", "5"));
        RegraNegocioException e = assertThrows(RegraNegocioException.class,
                () -> s.produtos().salvar(Exemplos.produto("Outro", "7891000000001", "5.00", "1")));
        assertTrue(e.getMessage().contains("código de barras"));

        // Mesmo produto inativado continua reservando o código
        Produto p2 = s.produtos().salvar(Exemplos.produto("Feijão", "7891000000002", "8.99", "0"));
        s.produtos().inativar(p2.getId());
        assertThrows(RegraNegocioException.class,
                () -> s.produtos().salvar(Exemplos.produto("Feijão novo", "7891000000002", "8.99", "0")));

        // Se a checagem do serviço for burlada (dois PCs ao mesmo tempo), a UNIQUE do banco segura
        // e a mensagem é traduzida
        ProdutoService servico = s.produtos();
        RegraNegocioException doBanco = assertThrows(RegraNegocioException.class, () -> servico.emTransacao(c -> {
            new ProdutoDao().inserir(c, Exemplos.produto("Duplicado", "7891000000001", "1.00", "0"));
            return null;
        }));
        assertEquals("Já existe um produto com esse código de barras.", doBanco.getMessage());
        assertEquals(2, BancoDeTeste.numero("SELECT COUNT(*) FROM produtos"));
    }

    @Test
    void sugestaoDeCodigoInternoNaoRepete() {
        String c1 = s.produtos().sugerirCodigoInterno();
        assertEquals(13, c1.length());
        s.produtos().salvar(Exemplos.produto("Interno", c1, "3.00", "0"));
        assertFalse(c1.equals(s.produtos().sugerirCodigoInterno()));
    }

    @Test
    void funcionarioCrudDemissaoECpfDuplicado() {
        Funcionario f = s.funcionarios().salvar(Exemplos.funcionario("Ana Costa", "12345678909"));
        Funcionario lido = s.funcionarios().buscar(f.getId());
        assertEquals("123.456.789-09", lido.getCpf());
        assertEquals(LocalDate.of(2024, 3, 1), lido.getDataAdmissao());

        lido.setCargo("Gerente");
        s.funcionarios().salvar(lido);
        assertEquals("Gerente", s.funcionarios().buscar(f.getId()).getCargo());
        assertEquals(1, s.funcionarios().listar("Gerente", false).size());

        RegraNegocioException dup = assertThrows(RegraNegocioException.class,
                () -> s.funcionarios().salvar(Exemplos.funcionario("Outra Pessoa", "123.456.789-09")));
        assertTrue(dup.getMessage().contains("CPF"));

        assertNotNull(s.funcionarios().calcularSalario(f.getId(), java.time.YearMonth.of(2026, 1),
                BigDecimal.ZERO, BigDecimal.ZERO));

        assertThrows(RegraNegocioException.class,
                () -> s.funcionarios().demitir(f.getId(), LocalDate.of(2020, 1, 1)));
        s.funcionarios().demitir(f.getId(), LocalDate.of(2026, 10, 31));
        Funcionario demitido = s.funcionarios().buscar(f.getId());
        assertFalse(demitido.isAtivo());
        assertEquals(LocalDate.of(2026, 10, 31), demitido.getDataDemissao());
        assertThrows(RegraNegocioException.class, () -> s.funcionarios().demitir(f.getId(), LocalDate.of(2026, 11, 1)));
        assertEquals(0, s.funcionarios().listar("", false).size());
        assertEquals(1, s.funcionarios().listar("", true).size());

        // CPF de demitido continua único
        assertThrows(RegraNegocioException.class,
                () -> s.funcionarios().salvar(Exemplos.funcionario("Recontratada", "12345678909")));
    }

    @Test
    void cpfDuplicadoBarradoPeloBanco() {
        s.funcionarios().salvar(Exemplos.funcionario("Ana Costa", "12345678909"));
        FuncionarioService servico = s.funcionarios();
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () -> servico.emTransacao(c -> {
            new br.com.gestaocomercial.dao.FuncionarioDao().inserir(c, Exemplos.funcionario("Burla", "12345678909"));
            return null;
        }));
        assertEquals("Já existe um funcionário com esse CPF.", e.getMessage());
    }

    @Test
    void lancamentoManualCrudETotais() {
        LocalDate hoje = LocalDate.now();
        LancamentoFinanceiro l = new LancamentoFinanceiro();
        l.setTipo(TipoLancamento.DESPESA);
        l.setCategoria("Aluguel");
        l.setDescricao("Aluguel do mês");
        l.setValor(new BigDecimal("2500.00"));
        l.setData(hoje);
        l.setPedidoId(999L); // o serviço deve ignorar: lançamento manual nunca aponta para pedido
        l = s.financeiro().salvar(l);
        assertNotNull(l.getId());
        assertEquals(0, BancoDeTeste.numero("SELECT COUNT(*) FROM lancamentos_financeiros WHERE pedido_id IS NOT NULL"));

        LancamentoFinanceiro r = new LancamentoFinanceiro();
        r.setTipo(TipoLancamento.RECEITA);
        r.setCategoria("Serviços");
        r.setDescricao("Conserto");
        r.setValor(new BigDecimal("300.00"));
        r.setData(hoje);
        s.financeiro().salvar(r);

        l.setValor(new BigDecimal("2400.00"));
        s.financeiro().salvar(l);

        var resumo = s.financeiro().resumo(hoje.withDayOfMonth(1), hoje);
        assertEquals(0, new BigDecimal("300.00").compareTo(resumo.totalReceitas()));
        assertEquals(0, new BigDecimal("2400.00").compareTo(resumo.totalDespesas()));
        assertEquals(2, s.financeiro().porCategoria(hoje, hoje).size());
        assertEquals(1, s.financeiro().diario(hoje, hoje).size());
        assertEquals(1, s.financeiro().listar(hoje, hoje, TipoLancamento.RECEITA, null).size());
        assertEquals(1, s.financeiro().listar(hoje, hoje, null, "alug").size());
        assertEquals(2, s.financeiro().listar(hoje, hoje, null, "").size());

        s.financeiro().excluir(l.getId());
        assertEquals(1, s.financeiro().listar(hoje, hoje, null, null).size());
        long idExcluido = l.getId();
        assertThrows(RegistroNaoEncontradoException.class, () -> s.financeiro().excluir(idExcluido));
    }

    @Test
    void configuracaoDeEntregaETaxa() {
        ConfiguracaoEntrega vazia = s.entrega().carregarConfiguracao();
        assertFalse(vazia.isLocalizacaoDefinida());

        ConfiguracaoEntrega cfg = new ConfiguracaoEntrega();
        cfg.setCepLoja("13334100");
        cfg.setLatitudeLoja(new BigDecimal("-23.088000"));
        cfg.setLongitudeLoja(new BigDecimal("-47.218000"));
        cfg.setTaxaBase(new BigDecimal("5.00"));
        cfg.setValorPorKm(new BigDecimal("1.50"));
        s.entrega().salvarConfiguracao(cfg);
        ConfiguracaoEntrega lida = s.entrega().carregarConfiguracao();
        assertTrue(lida.isLocalizacaoDefinida());
        assertEquals("13334-100", lida.getCepLoja());

        Cliente sem = s.clientes().salvar(Exemplos.cliente("Sem Coordenadas", null));
        assertThrows(RegraNegocioException.class, () -> s.entrega().calcularTaxa(sem));

        Cliente com = Exemplos.cliente("Com Coordenadas", null);
        com.getEndereco().setLatitude(new BigDecimal("-23.088000"));
        com.getEndereco().setLongitude(new BigDecimal("-47.218000"));
        com = s.clientes().salvar(com);
        EntregaService.Cotacao cot = s.entrega().calcularTaxa(s.clientes().buscar(com.getId()));
        assertEquals(0, BigDecimal.ZERO.compareTo(cot.distanciaKm()));
        assertEquals(0, new BigDecimal("5.00").compareTo(cot.taxa()));
    }

    @Test
    void conexaoFuncionaComUsuarioDaAplicacao() throws SQLException {
        BancoDeTeste.conexoes().testar();
        try (Connection c = BancoDeTeste.conexoes().abrir()) {
            assertTrue(c.isValid(2));
        }
    }
}
