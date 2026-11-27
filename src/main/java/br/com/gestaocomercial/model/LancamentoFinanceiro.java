package br.com.gestaocomercial.model;

import br.com.gestaocomercial.util.Formatos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Receita ou despesa registrada no caixa.
 * <p>
 * Lançamentos gerados automaticamente pela entrega de um pedido guardam o número
 * do pedido e não podem ser excluídos manualmente (regra do sistema original).
 * </p>
 */
public class LancamentoFinanceiro extends EntidadeBase implements Validavel {

    /**
     * Cria um lançamento com a data de hoje.
     */
    public LancamentoFinanceiro() {
    }

    private TipoLancamento tipo;
    private String categoria;
    private String descricao;
    private BigDecimal valor;
    private LocalDate data = LocalDate.now();
    private Long pedidoId;

    @Override
    public List<String> validar() {
        List<String> erros = new ArrayList<>();
        if (tipo == null) {
            erros.add("Tipo: escolha receita ou despesa.");
        }
        if (Formatos.vazio(categoria) || categoria.length() < 2) {
            erros.add("Categoria: informe ao menos 2 caracteres.");
        }
        if (Formatos.vazio(descricao) || descricao.length() < 3) {
            erros.add("Descrição: informe ao menos 3 caracteres.");
        }
        if (valor == null || valor.signum() <= 0) {
            erros.add("Valor: deve ser maior que zero.");
        } else if (!br.com.gestaocomercial.util.Validacoes.centavosValidos(valor)) {
            erros.add("Valor: use no máximo 2 casas decimais.");
        }
        if (data == null) {
            erros.add("Data: obrigatória.");
        }
        return erros;
    }

    /**
     * Retorna {@code true} se foi gerado pela entrega de um pedido.
     *
     * @return {@code true} se foi gerado pela entrega de um pedido
     */
    public boolean isGeradoPorVenda() {
        return pedidoId != null;
    }

    /**
     * Retorna receita ou despesa.
     *
     * @return receita ou despesa
     */
    public TipoLancamento getTipo() { return tipo; }
    /**
     * Define receita ou despesa.
     *
     * @param tipo receita ou despesa
     */
    public void setTipo(TipoLancamento tipo) { this.tipo = tipo; }
    /**
     * Retorna categoria, ex.: Aluguel, Vendas.
     *
     * @return categoria, ex.: Aluguel, Vendas
     */
    public String getCategoria() { return categoria; }
    /**
     * Define categoria.
     *
     * @param categoria categoria
     */
    public void setCategoria(String categoria) { this.categoria = Formatos.limpar(categoria); }
    /**
     * Retorna descrição.
     *
     * @return descrição
     */
    public String getDescricao() { return descricao; }
    /**
     * Define descrição.
     *
     * @param descricao descrição
     */
    public void setDescricao(String descricao) { this.descricao = Formatos.limpar(descricao); }
    /**
     * Retorna valor (sempre positivo; o tipo define o sentido).
     *
     * @return valor (sempre positivo; o tipo define o sentido)
     */
    public BigDecimal getValor() { return valor; }
    /**
     * Define valor.
     *
     * @param valor valor
     */
    public void setValor(BigDecimal valor) { this.valor = valor; }
    /**
     * Retorna data de competência.
     *
     * @return data de competência
     */
    public LocalDate getData() { return data; }
    /**
     * Define data de competência.
     *
     * @param data data de competência
     */
    public void setData(LocalDate data) { this.data = data; }
    /**
     * Retorna pedido que gerou o lançamento, ou {@code null}.
     *
     * @return pedido que gerou o lançamento, ou {@code null}
     */
    public Long getPedidoId() { return pedidoId; }
    /**
     * Define pedido de origem.
     *
     * @param pedidoId pedido de origem
     */
    public void setPedidoId(Long pedidoId) { this.pedidoId = pedidoId; }
}
