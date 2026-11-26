-- =====================================================================
-- Usuário que o sistema usa para conectar (nunca use root nos clientes).
-- Só pode ler e gravar dados: não cria nem apaga tabelas.
--
-- 1) Troque TROQUE_ESTA_SENHA por uma senha forte.
-- 2) Ajuste 192.168.0.% para a faixa da SUA rede (veja o IP do servidor).
-- 3) Execute:  mysql -u root -p < sql/02_usuario_aplicacao.sql
-- =====================================================================

-- Acesso a partir dos computadores da rede local
CREATE USER IF NOT EXISTS 'gestao_app'@'192.168.0.%' IDENTIFIED BY 'TROQUE_ESTA_SENHA';
GRANT SELECT, INSERT, UPDATE, DELETE ON gestao_comercial.* TO 'gestao_app'@'192.168.0.%';

-- Acesso a partir do próprio servidor
CREATE USER IF NOT EXISTS 'gestao_app'@'localhost' IDENTIFIED BY 'TROQUE_ESTA_SENHA';
GRANT SELECT, INSERT, UPDATE, DELETE ON gestao_comercial.* TO 'gestao_app'@'localhost';

FLUSH PRIVILEGES;
