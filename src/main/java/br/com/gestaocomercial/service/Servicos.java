package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.service.calculo.CalculadoraFolha;

/**
 * Agrupa todos os serviços do sistema, criados uma vez na inicialização
 * e entregues à interface gráfica.
 *
 * @param clientes     serviço de clientes
 * @param produtos     serviço de produtos e estoque
 * @param pedidos      serviço de pedidos
 * @param financeiro   serviço financeiro
 * @param funcionarios serviço de funcionários
 * @param entrega      serviço de entrega
 * @param painel       serviço do painel
 * @param autenticacao serviço de autenticação (login e troca de senha)
 * @param usuarios     serviço de gerenciamento de usuários
 * @author Lucas Nelson Nascimento Zerbini
 */
public record Servicos(ClienteService clientes, ProdutoService produtos, PedidoService pedidos,
                       FinanceiroService financeiro, FuncionarioService funcionarios,
                       EntregaService entrega, PainelService painel,
                       AutenticacaoService autenticacao, UsuarioService usuarios) {

    /**
     * Retorna todos os serviços, compartilhando a mesma fábrica.
     *
     * @param conexoes fábrica de conexões com o servidor
     * @return todos os serviços, compartilhando a mesma fábrica
     */
    public static Servicos criar(ConexaoFactory conexoes) {
        return new Servicos(
                new ClienteService(conexoes),
                new ProdutoService(conexoes),
                new PedidoService(conexoes),
                new FinanceiroService(conexoes),
                new FuncionarioService(conexoes, CalculadoraFolha.vigente()),
                new EntregaService(conexoes),
                new PainelService(conexoes),
                new AutenticacaoService(conexoes),
                new UsuarioService(conexoes));
    }
}
