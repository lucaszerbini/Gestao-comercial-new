package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.dao.PedidoDao;
import br.com.gestaocomercial.integracao.impressao.CupomPedido;
import br.com.gestaocomercial.integracao.impressao.ImpressaoTexto;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.StatusPedido;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Coluna.Formato;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Dialogos;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;
import br.com.gestaocomercial.view.formularios.FormularioPedido;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.Font;
import java.awt.print.PrinterException;
import java.util.List;
import java.util.Locale;

/**
 * Pedidos: lançamento, acompanhamento do status e cupom.
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class TelaPedidos extends TelaCrudBase<Pedido> {

    private static final String TODOS = "Todos os status";
    private JComboBox<Object> filtroStatus;

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     */
    public TelaPedidos(Servicos servicos) {
        super(servicos, "Pedidos", "Vendas, entregas e acompanhamento de status");
    }

    // Status logo após o cliente e sem cor por status (pedido do grupo na verificação de 12/11/2026).
    @Override
    protected List<Coluna<Pedido>> colunas() {
        return List.of(
                Coluna.de("Nº", Formato.NUMERO, Pedido::getId, 60),
                Coluna.de("Data", Formato.DATA_HORA, Pedido::getCriadoEm, 130),
                Coluna.texto("Cliente", p -> p.getClienteNome() == null ? "Balcão" : p.getClienteNome()),
                Coluna.de("Status", Formato.TEXTO, p -> p.getStatus().getDescricao(), 100),
                Coluna.de("Itens", Formato.NUMERO, p -> (long) p.getItens().size(), 60),
                Coluna.de("Total", Formato.MOEDA, Pedido::getTotal, 110));
    }

    @Override
    protected boolean permiteInativos() {
        return false;
    }

    @Override
    protected void filtrosExtras(JPanel painel) {
        filtroStatus = new JComboBox<>();
        filtroStatus.addItem(TODOS);
        for (StatusPedido s : StatusPedido.values()) {
            filtroStatus.addItem(s);
        }
        filtroStatus.addActionListener(e -> atualizar());
        painel.add(filtroStatus);
    }

    @Override
    protected List<Pedido> carregar(String texto, boolean incluirInativos) {
        StatusPedido status = filtroStatus.getSelectedItem() instanceof StatusPedido s ? s : null;
        List<Pedido> pedidos = servicos.pedidos().listar(new PedidoDao.Filtro(status, null, null, null, 300));
        if (texto == null || texto.isBlank()) {
            return pedidos;
        }
        String t = texto.trim().toLowerCase(Locale.ROOT);
        return pedidos.stream().filter(p -> String.valueOf(p.getId()).equals(t)
                || (p.getClienteNome() != null && p.getClienteNome().toLowerCase(Locale.ROOT).contains(t))).toList();
    }

    @Override
    protected String rotuloNovo() {
        return "Novo pedido";
    }

    @Override
    protected String rotuloEditar() {
        return "Ver cupom";
    }

    @Override
    protected String rotuloExcluir() {
        return "Cancelar pedido";
    }

    @Override
    protected void novo() {
        record Listas(List<Cliente> clientes, List<Produto> produtos) {
        }
        Tarefa.executar(this,
                () -> new Listas(servicos.clientes().listar("", false), servicos.produtos().listar("", false)),
                listas -> {
                    if (listas.produtos().isEmpty()) {
                        Mensagens.aviso(this, "Cadastre ao menos um produto antes de lançar pedidos.");
                        return;
                    }
                    new FormularioPedido(servicos, listas.clientes(), listas.produtos())
                            .exibir(this, "Novo pedido").ifPresent(p -> {
                                Mensagens.sucesso(this, "Pedido #" + p.getId() + " registrado.");
                                atualizar();
                            });
                });
    }

    @Override
    protected void editar(Pedido item) {
        List<String> linhas = new CupomPedido("Gestão Comercial").gerar(item);
        JTextArea texto = new JTextArea(String.join("\n", linhas));
        texto.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        texto.setEditable(false);
        texto.setBorder(Tema.margem(12));
        JScrollPane rolagem = Componentes.rolagem(texto);
        JButton imprimir = Componentes.botaoPrimario("Imprimir");
        imprimir.addActionListener(e -> {
            try {
                if (new ImpressaoTexto(linhas).imprimir("Pedido " + item.getId())) {
                    Mensagens.sucesso(this, "Cupom enviado para a impressora.");
                }
            } catch (PrinterException ex) {
                Mensagens.aviso(this, "Não foi possível imprimir: " + ex.getMessage());
            }
        });
        Dialogos.mostrar(this, "Pedido #" + item.getId(), rolagem, imprimir);
    }

    @Override
    protected void excluir(Pedido item) {
        if (item.getStatus().isFinal()) {
            Mensagens.aviso(this, "O pedido já está " + item.getStatus().getDescricao().toLowerCase() + ".");
            return;
        }
        if (Mensagens.confirmar(this, "Cancelar o pedido #" + item.getId() + "?\nO estoque dos itens será devolvido.")) {
            mudarStatus(item, StatusPedido.CANCELADO);
        }
    }

    @Override
    protected void botoesExtras(JPanel painel) {
        JButton avancar = Componentes.botao("Avançar status");
        avancar.addActionListener(e -> comSelecionado(this::avancar));
        painel.add(avancar);
    }

    private void avancar(Pedido item) {
        StatusPedido proximo = item.getStatus().proximosPermitidos().stream()
                .filter(s -> s != StatusPedido.CANCELADO).findFirst().orElse(null);
        if (proximo == null) {
            Mensagens.aviso(this, "O pedido já está " + item.getStatus().getDescricao().toLowerCase() + ".");
            return;
        }
        String extra = proximo == StatusPedido.ENTREGUE ? "\nA receita será lançada no financeiro." : "";
        if (Mensagens.confirmar(this, "Mudar o pedido #" + item.getId() + " para \"" + proximo + "\"?" + extra)) {
            mudarStatus(item, proximo);
        }
    }

    private void mudarStatus(Pedido item, StatusPedido status) {
        Tarefa.executar(this, () -> servicos.pedidos().mudarStatus(item.getId(), status), p -> atualizar());
    }
}
