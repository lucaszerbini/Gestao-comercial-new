package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.model.Relatorios.HistoricoCliente;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Coluna.Formato;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Dialogos;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.ModeloTabela;
import br.com.gestaocomercial.view.componentes.Tabela;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;
import br.com.gestaocomercial.view.formularios.FormularioCliente;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

/**
 * Listagem e cadastro de clientes, com histórico de pedidos.
 *
 * @serial exclude
 */
public class TelaClientes extends TelaCrudBase<Cliente> {

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     */
    public TelaClientes(Servicos servicos) {
        super(servicos, "Clientes", "Cadastro de clientes pessoa física e jurídica");
        tabela.setCorDaLinha(c -> c.isAtivo() ? null : Tema.TEXTO_2);
    }

    @Override
    protected List<Coluna<Cliente>> colunas() {
        return List.of(
                Coluna.de("Nº", Formato.NUMERO, Cliente::getId, 50),
                Coluna.texto("Nome", Cliente::getNome),
                Coluna.de("Telefone", Formato.TEXTO, Cliente::getTelefone, 120),
                Coluna.de("CPF/CNPJ", Formato.TEXTO, Cliente::getDocumento, 150),
                Coluna.texto("Cidade", c -> c.getEndereco().getCidade() + "/" + c.getEndereco().getEstado()),
                Coluna.de("Pedidos", Formato.NUMERO, c -> (long) c.getTotalPedidos(), 70),
                Coluna.de("Situação", Formato.TEXTO, c -> c.isAtivo() ? "Ativo" : "Inativo", 80));
    }

    @Override
    protected List<Cliente> carregar(String texto, boolean incluirInativos) {
        return servicos.clientes().listar(texto, incluirInativos);
    }

    @Override
    protected void novo() {
        new FormularioCliente(servicos.clientes(), null).exibir(this, "Novo cliente").ifPresent(c -> {
            Mensagens.sucesso(this, "Cliente cadastrado: " + c.getNome());
            atualizar();
        });
    }

    @Override
    protected void editar(Cliente item) {
        if (!item.isAtivo()) {
            Mensagens.aviso(this, "Cliente inativo não pode ser editado.");
            return;
        }
        new FormularioCliente(servicos.clientes(), item).exibir(this, "Editar cliente #" + item.getId())
                .ifPresent(c -> atualizar());
    }

    @Override
    protected void excluir(Cliente item) {
        if (Mensagens.confirmar(this, "Inativar o cliente " + item.getNome() + "?\nO histórico de pedidos é preservado.")) {
            Tarefa.executar(this, () -> {
                servicos.clientes().inativar(item.getId());
                return null;
            }, r -> atualizar());
        }
    }

    @Override
    protected void botoesExtras(JPanel painel) {
        JButton historico = Componentes.botao("Histórico");
        historico.addActionListener(e -> comSelecionado(this::mostrarHistorico));
        painel.add(historico);
    }

    private void mostrarHistorico(Cliente item) {
        Tarefa.executar(this, () -> servicos.clientes().historico(item.getId()), this::exibirHistorico);
    }

    private void exibirHistorico(HistoricoCliente h) {
        ModeloTabela<Pedido> modelo = new ModeloTabela<>(List.of(
                Coluna.de("Nº", Formato.NUMERO, Pedido::getId, 60),
                Coluna.de("Data", Formato.DATA_HORA, Pedido::getCriadoEm, 130),
                Coluna.de("Status", Formato.TEXTO, p -> p.getStatus().getDescricao(), 100),
                Coluna.de("Total", Formato.MOEDA, Pedido::getTotal, 110)));
        modelo.setDados(h.pedidos());
        JPanel painel = new JPanel(new BorderLayout(0, 10));
        painel.add(Componentes.rotulo(h.cliente().getNome() + " — total gasto (pedidos entregues): "
                + Formatos.moeda(h.totalGasto()), 14, Tema.TEXTO, true), BorderLayout.NORTH);
        var rolagem = Componentes.rolagem(new Tabela<>(modelo));
        rolagem.setPreferredSize(new Dimension(520, 300));
        painel.add(rolagem, BorderLayout.CENTER);
        Dialogos.mostrar(this, "Histórico de pedidos", painel);
    }
}
