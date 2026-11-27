package br.com.gestaocomercial.model;

import br.com.gestaocomercial.util.Formatos;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Usuário que acessa o sistema, com login, senha (guardada apenas como hash) e {@link Perfil}.
 * <p>
 * A entidade nunca guarda a senha em texto puro: o campo {@code senhaHash} recebe o valor já
 * processado por {@link br.com.gestaocomercial.util.SenhaHash}. Um usuário recém-criado nasce
 * com {@code senhaProvisoria = true}, obrigando a troca da senha no primeiro acesso.
 * </p>
 *
 * @author Silvia Yukie Moriyama
 */
public class Usuario extends EntidadeCadastro implements Validavel {

    /** Tamanho mínimo exigido para a senha. */
    public static final int TAMANHO_MINIMO_SENHA = 6;

    /**
     * Tamanho máximo do nome. Limitado a 40 porque o nome também é a chave de acesso,
     * gravada na coluna {@code login VARCHAR(40)} e protegida pela restrição de unicidade.
     */
    public static final int TAMANHO_MAXIMO_NOME = 40;

    private String nome;
    private String login;
    private String senhaHash;
    private Perfil perfil = Perfil.USUARIO;
    private boolean senhaProvisoria;

    /**
     * Cria um usuário vazio, com perfil {@link Perfil#USUARIO}.
     */
    public Usuario() {
    }

    @Override
    public List<String> validar() {
        List<String> erros = new ArrayList<>();
        String n = nome == null ? "" : nome.trim();
        if (n.length() < 2) {
            erros.add("Nome: informe ao menos 2 caracteres.");
        } else if (chaveAcesso(nome).length() > TAMANHO_MAXIMO_NOME) {
            erros.add("Nome: use no máximo " + TAMANHO_MAXIMO_NOME + " caracteres.");
        }
        if (perfil == null) {
            erros.add("Perfil: selecione o perfil de acesso.");
        }
        return erros;
    }

    /**
     * Converte um nome em chave de acesso usada na autenticação: minúsculas, sem espaços
     * nas pontas e com espaços internos normalizados. É o mesmo tratamento aplicado ao nome
     * digitado no login e ao nome gravado, para que a comparação sempre confira.
     *
     * @param nome nome do usuário
     * @return chave de acesso, ou {@code null} se o nome for vazio
     */
    public static String chaveAcesso(String nome) {
        if (nome == null) {
            return null;
        }
        String chave = nome.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return chave.isEmpty() ? null : chave;
    }

    /**
     * Confere uma senha em texto puro contra a política mínima do sistema.
     *
     * @param senha senha digitada
     * @return lista de problemas; vazia se a senha for aceitável
     */
    public static List<String> problemasSenha(String senha) {
        List<String> erros = new ArrayList<>();
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            erros.add("Senha: informe ao menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        return erros;
    }

    @Override
    public String getDescricaoResumida() {
        return nome;
    }

    /**
     * Retorna {@code true} se o perfil for {@link Perfil#ADMIN}.
     *
     * @return {@code true} se o perfil for administrador
     */
    public boolean isAdmin() {
        return perfil == Perfil.ADMIN;
    }

    /**
     * Retorna nome completo do usuário.
     *
     * @return nome completo do usuário
     */
    public String getNome() {
        return nome;
    }

    /**
     * Define nome completo do usuário.
     *
     * @param nome nome completo do usuário
     */
    public void setNome(String nome) {
        this.nome = Formatos.limpar(nome);
        this.login = chaveAcesso(this.nome);
    }

    /**
     * Retorna login usado na autenticação.
     *
     * @return login usado na autenticação
     */
    public String getLogin() {
        return login;
    }

    /**
     * Define o login (chave de acesso). Normalizado por {@link #chaveAcesso(String)}, a mesma
     * regra usada ao derivar o login do nome, para que a comparação na autenticação sempre confira.
     *
     * @param login login usado na autenticação
     */
    public void setLogin(String login) {
        this.login = chaveAcesso(login);
    }

    /**
     * Retorna hash da senha (nunca a senha em texto puro).
     *
     * @return hash da senha
     */
    public String getSenhaHash() {
        return senhaHash;
    }

    /**
     * Define o hash da senha, já processado por {@link br.com.gestaocomercial.util.SenhaHash}.
     *
     * @param senhaHash hash da senha
     */
    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    /**
     * Retorna perfil de acesso.
     *
     * @return perfil de acesso
     */
    public Perfil getPerfil() {
        return perfil;
    }

    /**
     * Define perfil de acesso.
     *
     * @param perfil perfil de acesso
     */
    public void setPerfil(Perfil perfil) {
        this.perfil = perfil;
    }

    /**
     * Retorna {@code true} se a senha é provisória e precisa ser trocada no próximo acesso.
     *
     * @return {@code true} se a senha é provisória
     */
    public boolean isSenhaProvisoria() {
        return senhaProvisoria;
    }

    /**
     * Define se a senha é provisória (troca obrigatória no próximo acesso).
     *
     * @param senhaProvisoria {@code true} para exigir troca no próximo acesso
     */
    public void setSenhaProvisoria(boolean senhaProvisoria) {
        this.senhaProvisoria = senhaProvisoria;
    }
}
