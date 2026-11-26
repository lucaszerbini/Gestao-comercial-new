# Arquitetura do sistema

## 1. Visão geral

Aplicação desktop em **Java 21 + Swing**, com banco **MySQL 8** centralizado e acesso por **JDBC**.
Arquitetura em **camadas**, em que cada camada só conhece a camada imediatamente abaixo:

```mermaid
flowchart TB
    subgraph Cliente["Computador cliente (cada PC da rede)"]
        V["view<br/>Telas e formulários Swing"]
        S["service<br/>Regras de negócio e transações"]
        D["dao<br/>SQL via JDBC"]
        M["model<br/>Entidades, enums, validação"]
        I["integracao<br/>Código de barras, impressão, ViaCEP"]
        C["config<br/>db.properties, conexões"]
        V --> S
        S --> D
        S --> I
        V -. usa .-> M
        S -. usa .-> M
        D -. usa .-> M
        D --> C
    end
    D ==>|TCP 3306, rede local| DB[("MySQL 8<br/>gestao_comercial")]
```

| Camada | Pacote | Responsabilidade | Não pode |
|---|---|---|---|
| Apresentação | `view` | Mostrar dados, ler campos, converter texto em tipos, exibir mensagens | Abrir conexão ou escrever SQL |
| Negócio | `service` | Regras, validações, controle de transação, tradução de erros de banco | Conhecer componentes Swing |
| Persistência | `dao` | Comandos SQL e conversão linha ↔ objeto | Decidir regras de negócio ou transações |
| Domínio | `model` | Estado das entidades e as suas próprias regras de consistência | Acessar banco ou interface |
| Infraestrutura | `config`, `integracao`, `util`, `exception` | Conexão, serviços externos, utilitários, hierarquia de erros | — |

### Por que não há pacote `controller`

No Swing, o papel de controlador do padrão MVC é feito pelos *listeners* das telas (o que acontece
ao clicar em um botão). Criar classes `XxxController` que apenas repassassem a chamada da tela para
o serviço seria duplicação de código. A separação exigida (tela ≠ regra ≠ banco) é garantida pelas
três camadas acima: nenhuma tela acessa o banco, e nenhum serviço conhece Swing.

## 2. Implantação na rede local

```mermaid
flowchart LR
    A["PC 1<br/>gestao-comercial.jar<br/>db.properties"] -- JDBC --> SRV
    B["PC 2<br/>gestao-comercial.jar<br/>db.properties"] -- JDBC --> SRV
    N["PC n"] -- JDBC --> SRV
    SRV[("Servidor<br/>MySQL 8 · porta 3306<br/>usuário gestao_app")]
```

Detalhes de instalação, segurança e integridade com acesso simultâneo: [REDE_LOCAL.md](REDE_LOCAL.md).

## 3. Modelo de domínio e conceitos de POO

```mermaid
classDiagram
    direction LR
    class Validavel {
        <<interface>>
        +validar() List~String~
        +validarOuLancar()
    }
    class EntidadeBase {
        <<abstract>>
        -Long id
        -LocalDateTime criadoEm
        +isNovo() boolean
    }
    class EntidadeCadastro {
        <<abstract>>
        -boolean ativo
        +getDescricaoResumida()* String
    }
    EntidadeBase <|-- EntidadeCadastro
    EntidadeCadastro <|-- Cliente
    EntidadeCadastro <|-- Produto
    EntidadeCadastro <|-- Funcionario
    EntidadeBase <|-- Pedido
    EntidadeBase <|-- LancamentoFinanceiro
    EntidadeBase <|-- MovimentacaoEstoque
    Validavel <|.. Cliente
    Validavel <|.. Produto
    Validavel <|.. Funcionario
    Validavel <|.. Pedido
    Validavel <|.. Endereco
    Cliente *-- Endereco
    Pedido *-- "1..*" ItemPedido
    Pedido --> StatusPedido
    Pedido ..> Cliente : clienteId
    ItemPedido ..> Produto : produtoId
    Produto --> UnidadeMedida
    MovimentacaoEstoque --> TipoMovimentacao
    class StatusPedido {
        <<enum>>
        +proximosPermitidos() Set
        +podeMudarPara(StatusPedido) boolean
    }
    class TipoMovimentacao {
        <<enum>>
        +aplicar(atual, qtd)* BigDecimal
    }
```

```mermaid
classDiagram
    direction LR
    class Dao~T~ {
        <<interface>>
        +inserir(Connection, T) T
        +atualizar(Connection, T) boolean
        +buscarPorId(Connection, long) Optional~T~
    }
    class DaoCadastro~T~ {
        <<interface>>
        +listar(Connection, String, boolean) List~T~
        +inativar(Connection, long) boolean
    }
    Dao <|-- DaoCadastro
    DaoCadastro <|.. ClienteDao
    DaoCadastro <|.. ProdutoDao
    DaoCadastro <|.. FuncionarioDao
    Dao <|.. PedidoDao
    Dao <|.. LancamentoDao

    class ServicoBase {
        <<abstract>>
        #consultar(OperacaoJdbc) R
        #emTransacao(OperacaoJdbc) R
        #traduzir(SQLException) SistemaException
    }
    ServicoBase <|-- ClienteService
    ServicoBase <|-- ProdutoService
    ServicoBase <|-- PedidoService
    ServicoBase <|-- FinanceiroService
    ServicoBase <|-- FuncionarioService
    ServicoBase <|-- EntregaService
    ServicoBase <|-- PainelService

    class CalculoTributo {
        <<interface>>
        +calcular(BaseTributavel) ResultadoTributo
    }
    CalculoTributo <|.. CalculoInss
    CalculoTributo <|.. CalculoIrrf
    CalculadoraFolha --> CalculoTributo : inss, irrf

    class CodigoBarras {
        <<abstract>>
        +codificar()* boolean[]
        +renderizar(int, int) BufferedImage
    }
    CodigoBarras <|-- CodigoEan13
    CodigoBarras <|-- CodigoCode128
```

```mermaid
classDiagram
    direction LR
    class TelaBase {
        <<abstract>>
        +atualizar()*
    }
    class TelaCrudBase~T~ {
        <<abstract>>
        #colunas()* List
        #carregar(String, boolean)* List~T~
        #novo()*
        #editar(T)*
    }
    TelaBase <|-- TelaCrudBase
    TelaBase <|-- TelaPainel
    TelaBase <|-- TelaFerramentas
    TelaCrudBase <|-- TelaClientes
    TelaCrudBase <|-- TelaProdutos
    TelaCrudBase <|-- TelaPedidos
    TelaCrudBase <|-- TelaFinanceiro
    TelaCrudBase <|-- TelaFuncionarios
    class FormularioBase~T~ {
        <<abstract>>
        #coletar()* T
        #gravar(T)* T
        +exibir(Component, String) Optional~T~
    }
    FormularioBase <|-- FormularioCliente
    FormularioBase <|-- FormularioProduto
    FormularioBase <|-- FormularioPedido
    FormularioBase <|-- FormularioFuncionario
    FormularioBase <|-- FormularioLancamento
    FormularioBase <|-- FormularioMovimentacao
```

### Onde cada conceito aparece (para a apresentação)

| Conceito | Onde | Por que é natural ali |
|---|---|---|
| **Encapsulamento** | `Pedido` | A lista de itens só muda por `adicionarItem`/`removerItem`; `getItens()` devolve lista somente leitura; subtotal e total são sempre calculados, nunca atribuídos de fora. |
| **Herança** | `EntidadeBase → EntidadeCadastro → Cliente/Produto/Funcionario` | `id`, datas e o soft-delete (`ativo`) são comuns a todos os cadastros. |
| **Herança (método-modelo)** | `ServicoBase`, `TelaCrudBase`, `FormularioBase`, `CodigoBarras` | O fluxo comum (transação; busca + tabela + botões; janela + salvar/cancelar; desenho das barras) fica na superclasse, e cada subclasse implementa só o que muda. |
| **Abstração** | Classes abstratas acima; `getDescricaoResumida()`, `codificar()` | A superclasse define o que precisa existir sem saber como cada subclasse faz. |
| **Interfaces** | `Validavel`, `Dao<T>`, `DaoCadastro<T>`, `CalculoTributo` | Contratos usados por quem não precisa conhecer a implementação. |
| **Polimorfismo** | `CalculoTributo` (INSS × IRRF); `TipoMovimentacao.aplicar` (cada constante com sua regra); `CodigoBarras.codificar` (EAN-13 × Code 128) | Algoritmos diferentes atrás da mesma chamada, sem `if/switch` sobre o tipo. |
| **Composição** | `Cliente` tem `Endereco`; `Pedido` tem `ItemPedido` | A parte não existe sem o todo. |
| **Generics** | `Dao<T>`, `ModeloTabela<T>`, `Tabela<T>`, `TelaCrudBase<T>` | Uma única implementação de tabela e de listagem atende todas as telas. |
| **Tratamento de exceções** | `SistemaException` e subclasses; `ServicoBase.traduzir` | Erros de banco viram mensagens compreensíveis; a interface trata tudo em `Mensagens.erro`. |

## 4. Exemplo de fluxo: criação de um pedido

```mermaid
sequenceDiagram
    actor U as Usuário
    participant F as FormularioPedido
    participant S as PedidoService
    participant PD as ProdutoDao
    participant PE as PedidoDao
    participant MV as MovimentacaoDao
    participant DB as MySQL
    U->>F: lê código de barras / escolhe produtos
    F->>F: Pedido.adicionarItem() e recalcula total
    U->>F: Registrar pedido
    F->>S: criar(pedido) (em segundo plano)
    S->>S: pedido.validarOuLancar()
    S->>DB: BEGIN
    loop cada item
        S->>PD: buscarPorId (preço atual)
        S->>PD: baixarEstoque (UPDATE condicional)
        alt sem estoque
            S->>DB: ROLLBACK
            S-->>F: RegraNegocioException
        end
    end
    S->>PE: inserir pedido + itens
    S->>MV: inserir movimentações de saída
    S->>DB: COMMIT
    S-->>F: pedido gravado
    F-->>U: Pedido registrado com número
```

## 5. Banco de dados

Tabelas: `clientes`, `produtos`, `pedidos`, `itens_pedido`, `movimentacoes_estoque`,
`lancamentos_financeiros`, `funcionarios`, `configuracao_entrega` (linha única).
Script completo, com chaves estrangeiras, `CHECK`s e `UNIQUE`s: [`sql/01_schema.sql`](../sql/01_schema.sql).

```mermaid
erDiagram
    CLIENTES ||--o{ PEDIDOS : faz
    PEDIDOS ||--|{ ITENS_PEDIDO : contem
    PRODUTOS ||--o{ ITENS_PEDIDO : vendido_em
    PRODUTOS ||--o{ MOVIMENTACOES_ESTOQUE : movimenta
    PEDIDOS ||--o{ MOVIMENTACOES_ESTOQUE : origina
    PEDIDOS ||--o| LANCAMENTOS_FINANCEIROS : gera_receita
```

## 6. Decisões técnicas

| Decisão | Motivo |
|---|---|
| Swing em vez de JavaFX | Vem no JDK; JavaFX exige runtime separado desde o Java 11. |
| FlatLaf carregado pelo nome | Tema claro moderno (o original era escuro; o grupo optou pelo claro na verificação), com as cores de significado do frontend original; se a biblioteca faltar, o sistema funciona com o tema padrão. |
| MySQL em vez do SQLite original | SQLite compartilhado por pasta de rede corrompe dados com acesso simultâneo. |
| JDBC puro, sem ORM | Requisito da disciplina; o SQL fica visível e explicável. |
| DAOs recebem a `Connection` | O serviço controla a transação e pode juntar operações de vários DAOs. |
| Conexão por operação, sem pool | Número de máquinas de uma rede local de comércio não justifica pool. |
| Operações de banco em `SwingWorker` (`Tarefa`) | O servidor está na rede; a janela não congela durante consultas. |
| `BigDecimal` para dinheiro | O original usava ponto flutuante (erros de arredondamento). |
| Gráficos com Java2D | Dois gráficos de barras simples não justificam uma biblioteca externa. |
| Códigos de barras implementados no projeto | O original desenhava barras decorativas; aqui a codificação segue os padrões e o EAN-13 foi validado por decodificador. |

## 7. Documentação das classes (Javadoc)

```
mvn javadoc:javadoc
```
O resultado fica em `target/reports/apidocs/index.html` (em versões antigas do plugin, `target/site/apidocs`). Uma cópia já gerada acompanha o projeto em [`docs/javadoc/index.html`](javadoc/index.html). Todas as classes e métodos públicos e protegidos
estão documentados; a geração passa sem avisos com `-Xdoclint:all`.
