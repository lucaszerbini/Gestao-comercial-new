# Do sistema original (TypeScript) para a versão Java

O projeto original (`lucaszerbini/GESTAO-COMERCIAL`: TypeScript, Node.js, Express, SQLite, Zod)
foi usado como referência funcional. Esta tabela mostra o destino de cada funcionalidade —
nenhuma foi descartada sem registro.

## Preservado

| Funcionalidade original | Na versão Java |
|---|---|
| Clientes PF/PJ com endereço, busca por nome/telefone/documento, soft-delete | `Cliente`, `Endereco`, `ClienteService`, `TelaClientes` |
| Histórico de pedidos e total gasto (somente entregues) | `ClienteService.historico`, botão "Histórico" |
| Produtos com código único, preço de custo/venda, unidades, categoria, estoque mínimo | `Produto`, `UnidadeMedida`, `TelaProdutos` |
| Movimentações entrada/saída/ajuste com rastreio e "Cadastro inicial" | `TipoMovimentacao`, `MovimentacaoEstoque`, `ProdutoService.movimentar` |
| Alerta de estoque baixo (atual ≤ mínimo) | `Produto.isEstoqueBaixo`, linha em âmbar, filtro, indicador no painel |
| Busca de produto por código de barras | `ProdutoService.buscarPorCodigoBarras` (campo de leitor no pedido) |
| EAN-13 com dígito verificador | `CodigoEan13` |
| Pedido com vários itens, validação de estoque somando itens repetidos | `Pedido.adicionarItem` (soma na mesma linha) + baixa atômica |
| Fluxo aberto → confirmado → em preparo → pronto → entregue / cancelado | `StatusPedido` |
| Estorno do estoque ao cancelar; receita automática ao entregar | `PedidoService.mudarStatus` |
| Desconto no pedido | `Pedido.desconto` |
| Lançamentos de receita/despesa, fluxo de caixa, diário e por categoria | `FinanceiroService`, `TelaFinanceiro` |
| Lançamentos de venda protegidos contra exclusão | `FinanceiroService.excluir` e condição no SQL |
| Funcionários, demissão com data, soft-delete | `Funcionario`, `FuncionarioService.demitir` |
| Salário líquido com INSS progressivo e IRRF | `CalculoInss`, `CalculoIrrf`, `CalculadoraFolha` |
| Férias com 1/3 e abono pecuniário (venda de 10 dias) | `CalculadoraFolha.calcularFerias` |
| Busca de CEP pelo ViaCEP (frontend) | `ViaCepClient`, botão "Buscar CEP" |
| Dashboard: receitas, despesas, saldo, estoque baixo, fluxo do mês, pedidos por status, últimos pedidos | `TelaPainel` |
| Identidade visual (azul de destaque, verde/vermelho/âmbar; tema trocado de escuro para claro a pedido do grupo) | `Tema` |

## Corrigido durante a migração

| Problema no original | Correção |
|---|---|
| Transações não eram aplicadas com o driver `node:sqlite` (o código executava sem BEGIN/COMMIT) | Transações JDBC reais em `ServicoBase.emTransacao`, com rollback |
| Preço unitário do item vinha da requisição (cliente da API escolhia o preço) | Preço lido do cadastro do produto dentro da transação |
| Verificação e baixa de estoque separadas (corrida entre acessos simultâneos) | `UPDATE` condicional atômico + `CHECK (estoque_atual >= 0)` |
| Valores monetários em ponto flutuante (`REAL`) | `BigDecimal` e `DECIMAL(12,2)` |
| Tabelas de INSS e IRRF de 2024 | INSS 2026 (Portaria MPS/MF nº 13/2026) e IRRF 2026 com redutor da Lei 15.270/2025 e desconto simplificado |
| Dependentes no IRRF aceitos pela função, mas nunca informados | Campo `dependentes` no cadastro de funcionário |
| Férias calculadas sempre sobre o primeiro ano após a admissão | Período aquisitivo mais recente completo; exige 12 meses |
| CPF/CNPJ validados só pelo formato | Validação dos dígitos verificadores |
| Taxa de entrega citada no README, mas inexistente no banco e ignorada pela API | Coluna `taxa_entrega`, entra no total |
| Receita podia ser gerada duas vezes para o mesmo pedido | `UNIQUE (pedido_id)` |

## Substituído

| Original | Agora | Motivo |
|---|---|---|
| API REST + frontend web | Aplicação desktop Swing | Requisito de interface gráfica Java |
| SQLite (arquivo local) | MySQL 8 centralizado | Requisito de acesso pela rede local com vários computadores |
| Validação com Zod | Interface `Validavel` nas entidades | Mesmo papel, em POO |
| Swagger / OpenAPI | Javadoc + `ARQUITETURA.md` | Não há mais API HTTP |
| Testes Jest + Supertest | Testes JUnit 5 das regras de negócio | Mesma linguagem do sistema |
| SVG de código de barras | Imagem PNG com codificação real, salvar e imprimir | O SVG original era decorativo e não podia ser lido por leitores |
| Prefixo 789 no EAN-13 gerado | Prefixo 2 (uso interno, GS1) | O 789 é o prefixo de país do Brasil e colidiria com produtos industrializados reais |
| Impressão ESC/POS por TCP | Cupom na tela + impressão pela impressora do sistema operacional (inclusive PDF) | O grupo não terá impressora térmica para a apresentação |

## Adicionado

| Funcionalidade | Motivo |
|---|---|
| Taxa de entrega por distância (fórmula de Haversine) | Prevista no escopo do projeto; usa a localização da loja (configurável) e coordenadas opcionais do cliente |
| Configuração de entrega compartilhada no banco | Todos os computadores calculam com os mesmos parâmetros |
| Código EAN-13 interno sugerido no cadastro de produto | Produtos sem código de fábrica |
| Code 128 para etiquetas de texto livre | Substitui os formatos que eram apenas decorativos |
| Informação e teste da conexão com o servidor | Facilita a configuração da rede local |

## Removido

| Funcionalidade original | Motivo | Alternativa |
|---|---|---|
| Envio de produto para balança (TCP) | No original era simulado: o pacote era montado mas nunca enviado. O grupo não terá a balança, e o protocolo depende do fabricante. | Pode ser implementado com o manual do equipamento, como subclasse de um dispositivo TCP. |
| Formatos EAN-8 e CODE39 na tela de ferramentas | No original desenhavam as mesmas barras decorativas | EAN-13 e Code 128 reais |
| Paginação da API | Não se aplica à interface desktop | Listas limitadas no SQL e busca por texto |
