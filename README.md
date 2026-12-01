Grupo D
# Gestão Comercial — versão Java

Sistema desktop de gestão para pequenos comércios: **clientes, produtos e estoque, pedidos com
entrega, financeiro, funcionários e controle de acesso por usuário**. Funciona em rede local
(cliente-servidor): um computador guarda o banco MySQL e os demais acessam os mesmos dados.

Reimplementação em **Java 21 + Swing + MySQL (JDBC)** do projeto original em TypeScript
([lucaszerbini/GESTAO-COMERCIAL](https://github.com/lucaszerbini/GESTAO-COMERCIAL)), para a
disciplina de **Programação Orientada a Objetos** — Prof. Sérgio Furgeri — ADS, Fatec Indaiatuba.

---

## Tecnologias

| | |
|---|---|
| Linguagem | Java 21 |
| Interface | Swing (tema escuro FlatLaf) |
| Banco de dados | MySQL 8 via JDBC |
| Build / dependências | Maven 3.9+ |
| Testes | JUnit 5 |

---

## Módulos

| Módulo | Funcionalidades |
|---|---|
| **Login / Usuários** | Acesso por login e senha (hash PBKDF2, nunca em texto puro); perfis **ADMIN** e **USUÁRIO**; troca de senha obrigatória no primeiro acesso |
| **Painel** | Receitas, despesas e saldo do mês; alerta de estoque baixo; gráfico do fluxo de caixa diário; pedidos por status; últimos pedidos |
| **Pedidos** | Lançamento com leitor de código de barras; desconto; taxa de entrega digitada ou calculada pela distância (Haversine); fluxo de status; estorno de estoque no cancelamento; receita automática na entrega; cupom com impressão |
| **Clientes** | Cadastro PF/PJ com validação de CPF/CNPJ; endereço e localização para entrega pelo CEP (ViaCEP e AwesomeAPI); histórico e total gasto |
| **Produtos** | Catálogo; código EAN-13 interno; movimentação de estoque (entrada, saída, ajuste) com histórico; alerta de estoque baixo |
| **Financeiro** | Lançamentos por período; totais e saldo; resumo por categoria; proteção dos lançamentos de venda |
| **Funcionários** | Cadastro; demissão; salário líquido e férias (INSS 2026 e IRRF 2026 com o redutor da Lei 15.270/2025) |
| **Ferramentas** | Etiquetas EAN-13 e Code 128 (gerar, salvar PNG, imprimir); parâmetros da entrega; teste de conexão com o servidor |

---

## Como executar

**Pré-requisitos:** Java 21, Maven 3.9+ e MySQL 8 (no computador que será o servidor).

### 1. Banco de dados (uma vez, no servidor)

```bash
mysql -u root -p < sql/01_schema.sql                          # cria o banco e as tabelas
mysql -u root -p < sql/02_usuario_aplicacao.sql               # edite a senha e a faixa de IP antes
mysql -u root -p gestao_comercial < sql/03_dados_exemplo.sql  # opcional: dados para demonstração
```

### 2. Configuração de conexão (em cada computador)

```bash
cp config/db.properties.exemplo db.properties                 # edite o IP do servidor e a senha
```

> O `db.properties` contém a senha e **não é versionado** (está no `.gitignore`). Use sempre o
> `config/db.properties.exemplo` como modelo.

### 3. Executar

```bash
mvn exec:java
```

Ou gerar o `.jar` para distribuir aos computadores da rede:

```bash
mvn package
java -jar target/gestao-comercial-2.0.0-jar-with-dependencies.jar
```

### Primeiro acesso

Usuário inicial criado pelo schema — **login:** `Administrador`  **senha:** `admin123`
(provisória; o sistema obriga a troca no primeiro login).

Instalação em rede, firewall e solução de problemas: [docs/REDE_LOCAL.md](docs/REDE_LOCAL.md).

---

## Testes

```bash
mvn test        # testes unitários (não precisam de banco)
mvn verify      # inclui os testes de integração (*IT) contra o MySQL do db.properties
```

Testes JUnit 5 cobrindo as regras de negócio: INSS e IRRF 2026, salário e férias, totais e
validações de pedido, transições de status, movimentação de estoque, EAN-13 e Code 128,
Haversine e taxa de entrega, CPF/CNPJ, hash de senha, conversões e leitura do ViaCEP.

---

## Documentação

| Documento | Conteúdo |
|---|---|
| [docs/ARQUITETURA.md](docs/ARQUITETURA.md) | Arquitetura em camadas e aplicação dos conceitos de POO (diagramas Mermaid) |
| [docs/REDE_LOCAL.md](docs/REDE_LOCAL.md) | Instalação em rede local, firewall e problemas comuns |
| [docs/MIGRACAO.md](docs/MIGRACAO.md) | O que foi preservado, corrigido, substituído e removido em relação ao projeto original |

O **Javadoc** é gerado (não versionado) com:

```bash
mvn javadoc:javadoc    # saída em target/reports/apidocs/index.html
```

---

## Estrutura

```
gestao-comercial/
├── pom.xml
├── config/db.properties.exemplo      modelo de conexão (copie para db.properties)
├── sql/                              01_schema · 02_usuario_aplicacao · 03_dados_exemplo · 04_banco_testes
├── docs/                             ARQUITETURA · REDE_LOCAL · MIGRACAO
└── src/
    ├── main/java/br/com/gestaocomercial/
    │   ├── App.java                  ponto de entrada
    │   ├── config/                   leitura do db.properties e conexões JDBC
    │   ├── exception/                hierarquia de exceções do sistema
    │   ├── model/                    entidades, enums e validação
    │   ├── dao/                      SQL (JDBC) por tabela
    │   ├── service/                  regras de negócio e transações
    │   │   └── calculo/              INSS, IRRF, folha e Haversine
    │   ├── integracao/               códigos de barras, impressão, ViaCEP
    │   ├── util/                     formatação, validação e hash de senha
    │   └── view/                     componentes, telas e formulários Swing
    └── test/java/                    testes JUnit 5
```

Arquitetura em camadas: **view → service → dao**.

---

## Integrantes do grupo

| Nome | RA |
|---|---|
| Arthur Favaretto Rinaldi De Araújo | 1050482523029 |
| João Victor Bravos dos Santos | 1050482523038 |
| Lucas Nelson Nascimento Zerbini | 1050482523041 |
| Sidnei Rogério Caus | 1050482513047 |
| *(a preencher)* | |

---
*Projeto acadêmico — ADS, Fatec Indaiatuba.*
