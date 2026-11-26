package br.com.gestaocomercial.model;

import java.time.LocalDateTime;

/**
 * Entidade de cadastro (cliente, produto, funcionário).
 * <p>
 * Cadastros nunca são apagados fisicamente: são <em>inativados</em> (soft-delete),
 * preservando o histórico de pedidos e movimentações que apontam para eles.
 * Essa regra vem do sistema original.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public abstract class EntidadeCadastro extends EntidadeBase {

    /**
     * Construtor usado pelas subclasses; o cadastro nasce ativo.
     */
    protected EntidadeCadastro() {
    }

    private boolean ativo = true;
    private LocalDateTime atualizadoEm;

    /**
     * Retorna {@code false} se o registro foi inativado.
     *
     * @return {@code false} se o registro foi inativado
     */
    public boolean isAtivo() {
        return ativo;
    }

    /**
     * Define situação do cadastro.
     *
     * @param ativo situação do cadastro
     */
    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    /**
     * Retorna data da última alteração.
     *
     * @return data da última alteração
     */
    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * Define data da última alteração.
     *
     * @param atualizadoEm data da última alteração
     */
    public void setAtualizadoEm(LocalDateTime atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    /**
     * Texto curto que identifica o registro em listas e mensagens.
     *
     * @return descrição para exibição
     */
    public abstract String getDescricaoResumida();

    @Override
    public String toString() {
        return getDescricaoResumida();
    }
}
