package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.model.Relatorios.Painel;
import br.com.gestaocomercial.model.Relatorios.PedidosPorStatus;
import br.com.gestaocomercial.model.Relatorios.TotalDiario;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.view.componentes.CartaoIndicador;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Coluna.Formato;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.GraficoBarras;
import br.com.gestaocomercial.view.componentes.ModeloTabela;
import br.com.gestaocomercial.view.componentes.Tabela;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Painel inicial, com os mesmos indicadores do dashboard do frontend original:
 * receitas, despesas e saldo do mês, estoque baixo, fluxo de caixa diário,
 * pedidos por status e últimos pedidos.
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class TelaPainel extends TelaBase {

    private final CartaoIndicador receitas = new CartaoIndicador("Receitas do mês", Tema.VERDE);
    private final CartaoIndicador despesas = new CartaoIndicador("Despesas do mês", Tema.VERMELHO);
    private final CartaoIndicador saldo = new CartaoIndicador("Saldo do mês", Tema.AZUL);
    private final CartaoIndicador estoque = new CartaoIndicador("Estoque baixo", Tema.AMBAR);
    private final GraficoBarras fluxo = new GraficoBarras("Fluxo de caixa — mês atual", true);
    private final GraficoBarras status = new GraficoBarras("Pedidos por status", false);
    private final ModeloTabela<Pedido> ultimos = new ModeloTabela<>(List.of(
            Coluna.de("Nº", Formato.NUMERO, Pedido::getId, 60),
            Coluna.texto("Cliente", p -> p.getClienteNome() == null ? "Balcão" : p.getClienteNome()),
            Coluna.de("Status", Formato.TEXTO, p -> p.getStatus().getDescricao(), 100),
            Coluna.de("Total", Formato.MOEDA, Pedido::getTotal, 110),
            Coluna.de("Data", Formato.DATA_HORA, Pedido::getCriadoEm, 130)));

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     */
    public TelaPainel(Servicos servicos) {
        super(servicos, "Painel", "Visão geral de " + YearMonth.now()
                .format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.of("pt", "BR"))));
        JPanel cartoes = new JPanel(new GridLayout(1, 4, 12, 0));
        cartoes.setOpaque(false);
        cartoes.add(receitas);
        cartoes.add(despesas);
        cartoes.add(saldo);
        cartoes.add(estoque);

        JPanel graficos = new JPanel(new GridLayout(1, 2, 12, 0));
        graficos.setOpaque(false);
        graficos.add(fluxo);
        graficos.add(status);

        Tabela<Pedido> tabela = new Tabela<>(ultimos);
        JScrollPane rolagem = Componentes.rolagem(tabela);
        rolagem.setPreferredSize(new Dimension(400, 200));
        JPanel lista = new JPanel(new BorderLayout(0, 8));
        lista.setOpaque(false);
        lista.add(Componentes.rotulo("Últimos pedidos", 14, Tema.TEXTO, true), BorderLayout.NORTH);
        lista.add(rolagem, BorderLayout.CENTER);

        JPanel corpo = new JPanel(new BorderLayout(0, 12));
        corpo.setOpaque(false);
        corpo.add(cartoes, BorderLayout.NORTH);
        corpo.add(graficos, BorderLayout.CENTER);
        corpo.add(lista, BorderLayout.SOUTH);
        add(corpo, BorderLayout.CENTER);
    }

    @Override
    public void atualizar() {
        Tarefa.executar(this, servicos.painel()::carregar, this::mostrar);
    }

    /**
     * Preenche a tela com os indicadores (público para permitir pré-visualização em testes).
     *
     * @param p dados do painel
     */
    public void mostrar(Painel p) {
        receitas.atualizar(Formatos.moeda(p.mes().totalReceitas()), "");
        despesas.atualizar(Formatos.moeda(p.mes().totalDespesas()), "");
        saldo.atualizar(Formatos.moeda(p.mes().saldo()), p.mes().saldo().signum() < 0 ? "negativo" : "");
        estoque.atualizar(String.valueOf(p.produtosEstoqueBaixo()),
                p.produtosEstoqueBaixo() == 1 ? "produto no mínimo" : "produtos no mínimo");

        DateTimeFormatter dia = DateTimeFormatter.ofPattern("dd/MM");
        fluxo.setDados(p.fluxoDiario().stream().map(t -> t.data().format(dia)).toList(), List.of(
                new GraficoBarras.Serie("Receitas", Tema.VERDE, p.fluxoDiario().stream().map(TotalDiario::receitas).toList()),
                new GraficoBarras.Serie("Despesas", Tema.VERMELHO, p.fluxoDiario().stream().map(TotalDiario::despesas).toList())));
        status.setDados(p.porStatus().stream().map(s -> s.status().getDescricao()).toList(), List.of(
                new GraficoBarras.Serie("Pedidos", Tema.AZUL, p.porStatus().stream()
                        .map(PedidosPorStatus::quantidade).map(BigDecimal::valueOf).toList())));
        ultimos.setDados(p.ultimosPedidos());
    }
}
