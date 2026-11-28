package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.dao.MovimentacaoDao;
import br.com.gestaocomercial.dao.ProdutoDao;
import br.com.gestaocomercial.exception.RegistroNaoEncontradoException;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.integracao.codigobarras.CodigoEan13;
import br.com.gestaocomercial.model.MovimentacaoEstoque;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.model.TipoMovimentacao;
import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Regras de negócio de produtos e estoque.
 */
public class ProdutoService extends ServicoBase {

    private final ProdutoDao produtoDao = new ProdutoDao();
    private final MovimentacaoDao movimentacaoDao = new MovimentacaoDao();

    /**
     * Cria o serviço usando a fábrica de conexões informada.
     *
     * @param conexoes fábrica de conexões
     */
    public ProdutoService(ConexaoFactory conexoes) {
        super(conexoes);
    }

    /**
     * Retorna produtos encontrados.
     *
     * @param busca           nome, código ou categoria
     * @param incluirInativos incluir inativados
     * @return produtos encontrados
     */
    public List<Produto> listar(String busca, boolean incluirInativos) {
        return consultar(c -> produtoDao.listar(c, busca, incluirInativos));
    }

    /**
     * Retorna produtos ativos com estoque no mínimo ou abaixo.
     *
     * @return produtos ativos com estoque no mínimo ou abaixo
     */
    public List<Produto> listarEstoqueBaixo() {
        return consultar(produtoDao::listarEstoqueBaixo);
    }

    /**
     * Retorna categorias já cadastradas.
     *
     * @return categorias já cadastradas
     */
    public List<String> listarCategorias() {
        return consultar(produtoDao::listarCategorias);
    }

    /**
     * Retorna produto.
     *
     * @param id produto
     * @return produto
     * @throws RegistroNaoEncontradoException se não existir
     */
    public Produto buscar(long id) {
        return consultar(c -> buscarAtivo(c, id));
    }

    /**
     * Busca pelo código de barras: usado com leitor USB, que "digita" o código e tecla Enter.
     *
     * @param codigo código de barras
     * @return produto ativo, se encontrado
     */
    public Optional<Produto> buscarPorCodigoBarras(String codigo) {
        if (Formatos.vazio(codigo)) {
            return Optional.empty();
        }
        return consultar(c -> produtoDao.buscarPorCodigoBarras(c, codigo.trim()));
    }

    /**
     * Valida e grava o produto. No cadastro novo, um estoque inicial maior que zero
     * gera a movimentação "Cadastro inicial"; na edição o estoque não muda
     * (use {@link #movimentar}).
     *
     * @param p produto
     * @return produto gravado
     */
    public Produto salvar(Produto p) {
        p.validarOuLancar();
        return emTransacao(c -> {
            if (produtoDao.codigoEmUso(c, p.getCodigoBarras(), p.getId())) {
                throw new RegraNegocioException("Já existe um produto com o código de barras " + p.getCodigoBarras() + ".");
            }
            if (p.isNovo()) {
                produtoDao.inserir(c, p);
                if (p.getEstoqueAtual().signum() > 0) {
                    movimentacaoDao.inserir(c, new MovimentacaoEstoque(p.getId(), TipoMovimentacao.ENTRADA,
                            p.getEstoqueAtual(), "Cadastro inicial", null));
                }
                return p;
            }
            if (!produtoDao.atualizar(c, p)) {
                throw new RegistroNaoEncontradoException("Produto", p.getId());
            }
            return buscarAtivo(c, p.getId());
        });
    }

    /**
     * Inativa o registro, preservando o histórico.
     *
     * @param id produto a inativar
     */
    public void inativar(long id) {
        emTransacao(c -> {
            if (!produtoDao.inativar(c, id)) {
                throw new RegistroNaoEncontradoException("Produto", id);
            }
            return null;
        });
    }

    /**
     * Movimenta o estoque e registra o histórico na mesma transação.
     * A saída usa baixa condicional no banco, então nunca deixa o estoque negativo,
     * mesmo com outro computador vendendo o mesmo produto ao mesmo tempo.
     *
     * @param produtoId  produto
     * @param tipo       entrada, saída ou ajuste
     * @param quantidade quantidade (no ajuste, o novo estoque)
     * @param motivo     justificativa
     * @return produto com o estoque atualizado
     */
    public Produto movimentar(long produtoId, TipoMovimentacao tipo, BigDecimal quantidade, String motivo) {
        MovimentacaoEstoque mov = new MovimentacaoEstoque(produtoId, tipo, quantidade, motivo, null);
        mov.validarOuLancar();
        return emTransacao(c -> {
            Produto produto = buscarAtivo(c, produtoId);
            if (!produto.getUnidade().isFracionavel() && quantidade.stripTrailingZeros().scale() > 0) {
                throw new RegraNegocioException("A unidade " + produto.getUnidade().getCodigo()
                        + " não aceita quantidade fracionada.");
            }
            switch (tipo) {
                case ENTRADA -> produtoDao.somarEstoque(c, produtoId, quantidade);
                case SAIDA -> {
                    if (!produtoDao.baixarEstoque(c, produtoId, quantidade)) {
                        throw new RegraNegocioException("Estoque insuficiente para \"" + produto.getNome()
                                + "\". Disponível: " + Formatos.quantidade(produto.getEstoqueAtual()));
                    }
                }
                case AJUSTE -> produtoDao.definirEstoque(c, produtoId, quantidade);
            }
            movimentacaoDao.inserir(c, mov);
            return buscarAtivo(c, produtoId);
        });
    }

    /**
     * Retorna últimas 100 movimentações.
     *
     * @param produtoId produto
     * @return últimas 100 movimentações
     */
    public List<MovimentacaoEstoque> historico(long produtoId) {
        return consultar(c -> movimentacaoDao.listarPorProduto(c, produtoId, 100));
    }

    /**
     * Sugere um EAN-13 de uso interno (prefixo 2, reservado pelo GS1 para circulação
     * restrita), evitando colidir com códigos de produtos industrializados reais.
     *
     * @return código de 13 dígitos com dígito verificador
     */
    public String sugerirCodigoInterno() {
        return consultar(c -> {
            long sequencial = produtoDao.proximoSequencial(c);
            String codigo = CodigoEan13.paraUsoInterno(sequencial);
            while (produtoDao.codigoEmUso(c, codigo, null)) {
                codigo = CodigoEan13.paraUsoInterno(++sequencial);
            }
            return codigo;
        });
    }

    private Produto buscarAtivo(Connection c, long id) throws SQLException {
        return produtoDao.buscarPorId(c, id).filter(Produto::isAtivo)
                .orElseThrow(() -> new RegistroNaoEncontradoException("Produto", id));
    }
}
