-- =====================================================================
-- SOMENTE PARA DESENVOLVIMENTO: banco usado pelos testes de integração
-- (classes *IT.java, executadas com "mvn verify").
--
-- Os testes apagam e recriam as tabelas deste banco a partir de
-- sql/01_schema.sql a cada execução; por isso ele é separado do banco
-- gestao_comercial, que guarda os dados reais.
--
-- Executar uma vez, depois do 02:
--   mysql -u root -p < sql/04_banco_testes.sql
-- Não é necessário no computador servidor da loja.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS gestao_comercial_teste
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- O usuário da aplicação pode criar e apagar tabelas apenas neste banco de testes.
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, ALTER, INDEX, REFERENCES
    ON gestao_comercial_teste.* TO 'gestao_app'@'localhost';

FLUSH PRIVILEGES;
