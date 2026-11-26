-- =====================================================================
-- OPCIONAL: dados de demonstração para a apresentação em aula.
-- Não execute em uma base com dados reais.
--   mysql -u root -p gestao_comercial < sql/03_dados_exemplo.sql
-- Os pedidos devem ser lançados pelo próprio sistema, para que o estoque,
-- as movimentações e o financeiro fiquem consistentes.
-- =====================================================================
USE gestao_comercial;

INSERT INTO clientes (nome, telefone, email, logradouro, numero, bairro, cidade, estado, cep) VALUES
('Maria Oliveira', '(19) 99999-0001', 'maria@exemplo.com', 'Rua das Flores', '120', 'Centro', 'Indaiatuba', 'SP', '13330-000'),
('João Santos',    '(19) 99999-0002', NULL,                'Avenida Brasil', '455', 'Jardim', 'Indaiatuba', 'SP', '13330-000');

INSERT INTO produtos (nome, codigo_barras, preco_custo, preco_venda, estoque_atual, estoque_minimo, unidade, categoria) VALUES
('Arroz tipo 1 5 kg',     '2000000000015', 18.00, 27.90, 40, 10, 'un', 'Alimentos'),
('Feijão carioca 1 kg',   '2000000000022',  5.50,  8.99, 60, 15, 'un', 'Alimentos'),
('Refrigerante 2 L',      '2000000000039',  6.20, 10.50, 48, 12, 'un', 'Bebidas'),
('Queijo muçarela (kg)',  '2000000000046', 28.00, 44.90,  6,  5, 'kg', 'Frios');

-- Registra o estoque inicial como movimentação, como o sistema faz no cadastro
INSERT INTO movimentacoes_estoque (produto_id, tipo, quantidade, motivo)
SELECT id, 'entrada', estoque_atual, 'Cadastro inicial' FROM produtos WHERE estoque_atual > 0;

INSERT INTO funcionarios (nome, cpf, cargo, salario_base, dependentes, data_admissao) VALUES
('Ana Costa',   '123.456.789-09', 'Atendente', 2500.00, 0, '2024-03-01'),
('Carlos Lima', '987.654.321-00', 'Gerente',   6500.00, 2, '2022-08-15');

INSERT INTO lancamentos_financeiros (tipo, categoria, descricao, valor, data_lancamento) VALUES
('despesa', 'Aluguel',      'Aluguel do mês',          2500.00, CURDATE()),
('despesa', 'Fornecedores', 'Compra de mercadorias',    850.00, CURDATE());
