# Instalação em rede local

O sistema funciona em **cliente-servidor**: um computador da rede guarda o banco MySQL e
todos os outros rodam o programa Java, conectando nesse banco pelo IP. Todos veem e alteram
os mesmos dados ao mesmo tempo.

```
 [Computador 1 — cliente]  ─┐
 [Computador 2 — cliente]  ─┼──  rede local (TCP 3306)  ──  [Servidor — MySQL 8]
 [Servidor também pode ser cliente] ─┘
```

## 1. Preparar o servidor (uma vez)

1. Instale o **MySQL Server 8** (no Windows, pelo MySQL Installer). Anote a senha do `root`.
2. Descubra o IP do servidor: no Windows, `ipconfig` (campo "Endereço IPv4"); no Linux, `ip a`.
   Ex.: `192.168.1.10`. Se possível, fixe esse IP no roteador (reserva DHCP), senão ele pode mudar.
3. Libere conexões externas no MySQL. No arquivo de configuração (`my.ini` no Windows,
   `/etc/mysql/mysql.conf.d/mysqld.cnf` no Linux), confira:
   ```
   bind-address = 0.0.0.0
   ```
   e reinicie o serviço do MySQL.
4. Libere a porta **3306** no firewall **somente para a rede local**. No Windows (PowerShell como administrador):
   ```
   New-NetFirewallRule -DisplayName "MySQL rede local" -Direction Inbound -Protocol TCP -LocalPort 3306 -RemoteAddress LocalSubnet -Action Allow
   ```
5. Crie o banco e o usuário da aplicação (na pasta do projeto):
   ```
   mysql -u root -p < sql/01_schema.sql
   ```
   Edite `sql/02_usuario_aplicacao.sql`: troque a senha e ajuste a faixa `192.168.1.%` para a da sua rede. Depois:
   ```
   mysql -u root -p < sql/02_usuario_aplicacao.sql
   ```
6. (Opcional, para apresentação) `mysql -u root -p gestao_comercial < sql/03_dados_exemplo.sql`.

## 2. Preparar cada computador cliente

1. Instale o **Java 21** (JRE ou JDK).
2. Copie para uma pasta do computador:
   - `gestao-comercial-2.0.0-jar-with-dependencies.jar` (gerado por `mvn package`, em `target/`);
   - `db.properties`, feito a partir de `config/db.properties.exemplo`:
     ```
     db.host=192.168.1.10
     db.porta=3306
     db.banco=gestao_comercial
     db.usuario=gestao_app
     db.senha=a senha definida no passo 5
     ```
3. Execute na própria pasta: `java -jar gestao-comercial-2.0.0-jar-with-dependencies.jar`
   (ou duplo clique no `.jar`, se o Windows estiver associado ao Java; nesse caso o `db.properties`
   precisa estar na mesma pasta).

Para conferir: menu **Ferramentas → Servidor (rede local) → Testar conexão**.

## 3. Demonstração em aula

Abra o sistema em dois computadores. Cadastre um produto em um; clique em **Produtos** no outro:
o produto aparece (cada tela recarrega do servidor ao ser aberta). Para mostrar a integridade,
deixe um produto com estoque 1 e tente vender ao mesmo tempo nos dois: só um pedido é aceito.

## 4. Como a integridade é garantida com vários computadores

| Situação | Proteção |
|---|---|
| Dois pedidos vendendo a última unidade | Baixa condicional atômica: `UPDATE ... SET estoque_atual = estoque_atual - ? WHERE ... estoque_atual >= ?`. Se não alterar a linha, a transação inteira é desfeita. |
| Falha no meio de um pedido (rede caiu) | Transação JDBC: pedido, itens, baixa de estoque e movimentações são gravados juntos ou nenhum é. |
| Dois computadores cancelando/entregando o mesmo pedido | `SELECT ... FOR UPDATE` trava a linha do pedido durante a mudança de status. |
| Receita duplicada do mesmo pedido | `UNIQUE (pedido_id)` em `lancamentos_financeiros`. |
| Código de barras ou CPF cadastrado ao mesmo tempo em dois PCs | Restrições `UNIQUE` no banco, traduzidas em mensagem amigável. |
| Estoque negativo por qualquer caminho | `CHECK (estoque_atual >= 0)` no banco. |

## 5. Segurança e limitações (assumidas e documentadas)

- O usuário `gestao_app` só lê e grava dados (SELECT/INSERT/UPDATE/DELETE): não cria nem apaga tabelas.
  Ele só é aceito a partir da faixa de IP da rede local.
- A senha do banco fica em texto no `db.properties` de cada cliente. É a limitação conhecida do modelo
  cliente-servidor de duas camadas; resolvê-la exigiria um servidor de aplicação intermediário
  (API) que guardasse a credencial, o que foge ao escopo do trabalho.
- `allowPublicKeyRetrieval=true` na URL JDBC é necessário para o login padrão do MySQL 8 sem SSL;
  aceitável dentro de uma rede local confiável, não na internet.
- Não há login de usuários no sistema (não fazia parte do original nem dos requisitos).

## 6. Problemas comuns

| Mensagem | Causa provável |
|---|---|
| "db.properties não encontrado" | O arquivo não está na pasta de onde o programa foi aberto. |
| "Communications link failure" | IP errado, MySQL parado, `bind-address` em 127.0.0.1 ou firewall bloqueando a 3306. |
| "Access denied for user 'gestao_app'@'192.168.x.y'" | Senha errada ou a faixa de IP do script 02 não corresponde à rede. |
| "Public Key Retrieval is not allowed" | URL alterada manualmente; a padrão já inclui o parâmetro. |
