-- =====================================================================
-- Gestão Comercial — schema MySQL 8 (InnoDB, utf8mb4)
-- Executar UMA vez no computador servidor, com um usuário administrador:
--   mysql -u root -p < sql/01_schema.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS gestao_comercial
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE gestao_comercial;

-- ---------------------------------------------------------------------
-- Clientes (soft-delete pela coluna ativo)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS clientes (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    nome           VARCHAR(120) NOT NULL,
    telefone       VARCHAR(20)  NOT NULL,
    email          VARCHAR(120) NULL,
    documento      VARCHAR(18)  NULL COMMENT 'CPF ou CNPJ formatado',
    logradouro     VARCHAR(150) NOT NULL,
    numero         VARCHAR(10)  NOT NULL,
    complemento    VARCHAR(60)  NULL,
    bairro         VARCHAR(80)  NOT NULL,
    cidade         VARCHAR(80)  NOT NULL,
    estado         CHAR(2)      NOT NULL,
    cep            CHAR(9)      NOT NULL,
    latitude       DECIMAL(9,6) NULL COMMENT 'para taxa de entrega por distância',
    longitude      DECIMAL(9,6) NULL,
    total_pedidos  INT          NOT NULL DEFAULT 0,
    ativo          TINYINT(1)   NOT NULL DEFAULT 1,
    criado_em      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_clientes_nome (nome),
    CONSTRAINT ck_clientes_total CHECK (total_pedidos >= 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Produtos
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS produtos (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    nome            VARCHAR(120)  NOT NULL,
    descricao       VARCHAR(500)  NULL,
    codigo_barras   VARCHAR(20)   NOT NULL,
    preco_custo     DECIMAL(12,2) NOT NULL DEFAULT 0,
    preco_venda     DECIMAL(12,2) NOT NULL,
    estoque_atual   DECIMAL(12,3) NOT NULL DEFAULT 0,
    estoque_minimo  DECIMAL(12,3) NOT NULL DEFAULT 0,
    unidade         VARCHAR(3)    NOT NULL DEFAULT 'un',
    categoria       VARCHAR(60)   NULL,
    ativo           TINYINT(1)    NOT NULL DEFAULT 1,
    criado_em       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_produtos_codigo UNIQUE (codigo_barras),
    INDEX idx_produtos_nome (nome),
    CONSTRAINT ck_produtos_unidade CHECK (unidade IN ('un','kg','g','l','ml','cx','pc')),
    CONSTRAINT ck_produtos_precos  CHECK (preco_custo >= 0 AND preco_venda > 0),
    CONSTRAINT ck_produtos_estoque CHECK (estoque_atual >= 0 AND estoque_minimo >= 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Pedidos e itens
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pedidos (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    cliente_id     BIGINT        NULL COMMENT 'NULL = venda de balcão',
    status         VARCHAR(12)   NOT NULL DEFAULT 'aberto',
    subtotal       DECIMAL(12,2) NOT NULL DEFAULT 0,
    desconto       DECIMAL(12,2) NOT NULL DEFAULT 0,
    taxa_entrega   DECIMAL(12,2) NOT NULL DEFAULT 0,
    distancia_km   DECIMAL(8,2)  NULL,
    total          DECIMAL(12,2) NOT NULL DEFAULT 0,
    observacoes    VARCHAR(500)  NULL,
    criado_em      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_pedidos_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id),
    INDEX idx_pedidos_status (status),
    INDEX idx_pedidos_criado (criado_em),
    CONSTRAINT ck_pedidos_status CHECK (status IN ('aberto','confirmado','em_preparo','pronto','entregue','cancelado')),
    CONSTRAINT ck_pedidos_valores CHECK (desconto >= 0 AND taxa_entrega >= 0 AND total >= 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS itens_pedido (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    pedido_id       BIGINT        NOT NULL,
    produto_id      BIGINT        NOT NULL,
    quantidade      DECIMAL(12,3) NOT NULL,
    preco_unitario  DECIMAL(12,2) NOT NULL COMMENT 'preço no momento da venda',
    subtotal        DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_itens_pedido  FOREIGN KEY (pedido_id)  REFERENCES pedidos (id) ON DELETE CASCADE,
    CONSTRAINT fk_itens_produto FOREIGN KEY (produto_id) REFERENCES produtos (id),
    CONSTRAINT ck_itens_quantidade CHECK (quantidade > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Movimentações de estoque (rastreabilidade)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS movimentacoes_estoque (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    produto_id  BIGINT        NOT NULL,
    tipo        VARCHAR(10)   NOT NULL,
    quantidade  DECIMAL(12,3) NOT NULL,
    motivo      VARCHAR(200)  NOT NULL,
    pedido_id   BIGINT        NULL COMMENT 'pedido que originou a movimentação',
    criado_em   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_mov_produto FOREIGN KEY (produto_id) REFERENCES produtos (id),
    CONSTRAINT fk_mov_pedido  FOREIGN KEY (pedido_id)  REFERENCES pedidos (id),
    INDEX idx_mov_produto (produto_id, criado_em),
    CONSTRAINT ck_mov_tipo CHECK (tipo IN ('entrada','saida','ajuste'))
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Financeiro
-- pedido_id é UNIQUE: impede gerar duas receitas para o mesmo pedido,
-- mesmo que dois computadores marquem "entregue" ao mesmo tempo.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS lancamentos_financeiros (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    tipo             VARCHAR(7)    NOT NULL,
    categoria        VARCHAR(60)   NOT NULL,
    descricao        VARCHAR(200)  NOT NULL,
    valor            DECIMAL(12,2) NOT NULL,
    data_lancamento  DATE          NOT NULL,
    pedido_id        BIGINT        NULL,
    criado_em        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_lanc_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id),
    CONSTRAINT uk_lanc_pedido UNIQUE (pedido_id),
    INDEX idx_lanc_data (data_lancamento),
    CONSTRAINT ck_lanc_tipo  CHECK (tipo IN ('receita','despesa')),
    CONSTRAINT ck_lanc_valor CHECK (valor > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Funcionários
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS funcionarios (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    nome           VARCHAR(120)  NOT NULL,
    cpf            CHAR(14)      NOT NULL,
    cargo          VARCHAR(60)   NOT NULL,
    salario_base   DECIMAL(12,2) NOT NULL,
    dependentes    INT           NOT NULL DEFAULT 0,
    data_admissao  DATE          NOT NULL,
    data_demissao  DATE          NULL,
    ativo          TINYINT(1)    NOT NULL DEFAULT 1,
    criado_em      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_funcionarios_cpf UNIQUE (cpf),
    CONSTRAINT ck_func_salario CHECK (salario_base > 0),
    CONSTRAINT ck_func_dependentes CHECK (dependentes >= 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Usuários do sistema (controle de acesso por perfil)
-- A senha é guardada apenas como hash PBKDF2 (iteracoes:salt:hash), nunca em texto puro.
-- senha_provisoria = 1 obriga a troca da senha no próximo acesso.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS usuarios (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    nome              VARCHAR(120) NOT NULL,
    login             VARCHAR(40)  NOT NULL,
    senha_hash        VARCHAR(200) NOT NULL,
    perfil            VARCHAR(10)  NOT NULL,
    senha_provisoria  TINYINT(1)   NOT NULL DEFAULT 1,
    ativo             TINYINT(1)   NOT NULL DEFAULT 1,
    criado_em         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_login UNIQUE (login),
    CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('ADMIN','USUARIO'))
) ENGINE = InnoDB;

-- Administrador inicial. Nome (login): Administrador  /  senha: admin123
-- O login é a chave de acesso derivada do nome (minúsculas); o usuário entra digitando o nome.
-- A senha é provisória: o sistema obriga a trocá-la no primeiro acesso.
-- Para gerar um novo hash: java -cp target/classes br.com.gestaocomercial.util.SenhaHash <senha>
INSERT IGNORE INTO usuarios (nome, login, senha_hash, perfil, senha_provisoria) VALUES
    ('Administrador', 'administrador', '120000:k7ruVZh4gpgXGVojtYcjVA==:n8coi0LTuHr92ksJJZ/MHRnux/AOjaGwBXG+F3eVhnc=', 'ADMIN', 1);

-- ---------------------------------------------------------------------
-- Parâmetros de entrega (tabela de uma linha só, compartilhada pela rede)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS configuracao_entrega (
    id              TINYINT       NOT NULL DEFAULT 1,
    cep_loja        CHAR(9)       NULL COMMENT 'coordenadas da loja obtidas por este CEP',
    latitude_loja   DECIMAL(9,6)  NULL,
    longitude_loja  DECIMAL(9,6)  NULL,
    taxa_base       DECIMAL(12,2) NOT NULL DEFAULT 0,
    valor_por_km    DECIMAL(12,2) NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT ck_config_unica CHECK (id = 1)
) ENGINE = InnoDB;

INSERT IGNORE INTO configuracao_entrega (id) VALUES (1);
