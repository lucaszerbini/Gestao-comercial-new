package br.com.gestaocomercial.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Superclasse de tudo o que é gravado no banco com identificador próprio.
 * <p>
 * Centraliza o {@code id} gerado pelo banco e a data de criação, e define
 * igualdade por identidade de registro: dois objetos com o mesmo {@code id}
 * representam a mesma linha da tabela.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public abstract class EntidadeBase {

    /**
     * Construtor usado pelas subclasses.
     */
    protected EntidadeBase() {
    }

    private Long id;
    private LocalDateTime criadoEm;

    /**
     * Retorna identificador no banco, ou {@code null} se ainda não foi gravado.
     *
     * @return identificador no banco, ou {@code null} se ainda não foi gravado
     */
    public Long getId() {
        return id;
    }

    /**
     * Define identificador gerado pelo banco.
     *
     * @param id identificador gerado pelo banco
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Retorna data e hora de criação do registro.
     *
     * @return data e hora de criação do registro
     */
    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define data e hora de criação.
     *
     * @param criadoEm data e hora de criação
     */
    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    /**
     * Retorna {@code true} se o objeto ainda não foi gravado no banco.
     *
     * @return {@code true} se o objeto ainda não foi gravado no banco
     */
    public boolean isNovo() {
        return id == null;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (outro == null || getClass() != outro.getClass() || id == null) {
            return false;
        }
        return id.equals(((EntidadeBase) outro).id);
    }

    @Override
    public int hashCode() {
        return id == null ? System.identityHashCode(this) : Objects.hash(getClass(), id);
    }
}
