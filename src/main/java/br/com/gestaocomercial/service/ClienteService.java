package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.dao.ClienteDao;
import br.com.gestaocomercial.dao.PedidoDao;
import br.com.gestaocomercial.exception.RegistroNaoEncontradoException;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.model.Relatorios.HistoricoCliente;
import br.com.gestaocomercial.model.StatusPedido;

import java.math.BigDecimal;
import java.util.List;

/**
 * Regras de negócio de clientes.
 */
public class ClienteService extends ServicoBase {

    private final ClienteDao clienteDao = new ClienteDao();
    private final PedidoDao pedidoDao = new PedidoDao();

    /**
     * Cria o serviço usando a fábrica de conexões informada.
     *
     * @param conexoes fábrica de conexões
     */
    public ClienteService(ConexaoFactory conexoes) {
        super(conexoes);
    }

    /**
     * Retorna clientes encontrados.
     *
     * @param busca           nome, telefone ou documento
     * @param incluirInativos incluir inativados
     * @return clientes encontrados
     */
    public List<Cliente> listar(String busca, boolean incluirInativos) {
        return consultar(c -> clienteDao.listar(c, busca, incluirInativos));
    }

    /**
     * Retorna cliente.
     *
     * @param id cliente
     * @return cliente
     * @throws RegistroNaoEncontradoException se não existir
     */
    public Cliente buscar(long id) {
        return consultar(c -> clienteDao.buscarPorId(c, id))
                .orElseThrow(() -> new RegistroNaoEncontradoException("Cliente", id));
    }

    /**
     * Valida e grava (insere se novo, atualiza se existente).
     *
     * @param cliente dados do cliente
     * @return cliente gravado
     */
    public Cliente salvar(Cliente cliente) {
        cliente.validarOuLancar();
        return emTransacao(c -> {
            if (cliente.isNovo()) {
                return clienteDao.inserir(c, cliente);
            }
            if (!clienteDao.atualizar(c, cliente)) {
                throw new RegistroNaoEncontradoException("Cliente", cliente.getId());
            }
            return cliente;
        });
    }

    /**
     * Inativa o cliente (os pedidos antigos continuam apontando para ele).
     *
     * @param id cliente
     */
    public void inativar(long id) {
        emTransacao(c -> {
            if (!clienteDao.inativar(c, id)) {
                throw new RegistroNaoEncontradoException("Cliente", id);
            }
            return null;
        });
    }

    /**
     * Histórico de compras: pedidos do cliente e total gasto (somente pedidos entregues).
     *
     * @param id cliente
     * @return histórico
     */
    public HistoricoCliente historico(long id) {
        return consultar(c -> {
            Cliente cliente = clienteDao.buscarPorId(c, id)
                    .orElseThrow(() -> new RegistroNaoEncontradoException("Cliente", id));
            List<Pedido> pedidos = pedidoDao.listar(c, new PedidoDao.Filtro(null, id, null, null, 1000));
            BigDecimal total = pedidos.stream()
                    .filter(p -> p.getStatus() == StatusPedido.ENTREGUE)
                    .map(Pedido::getTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new HistoricoCliente(cliente, pedidos, total);
        });
    }
}
