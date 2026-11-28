package br.com.gestaocomercial.model;

import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.util.Validacoes;

import java.util.ArrayList;
import java.util.List;

/**
 * Cliente pessoa física ou jurídica.
 * <p>
 * O documento é opcional, mas, se informado, precisa ser um CPF ou CNPJ válido.
 * {@code totalPedidos} é mantido pelo sistema ao criar e cancelar pedidos.
 * </p>
 */
public class Cliente extends EntidadeCadastro implements Validavel {

    /**
     * Cria um cliente vazio, com endereço em branco.
     */
    public Cliente() {
    }

    private String nome;
    private String telefone;
    private String email;
    private String documento;
    private Endereco endereco = new Endereco();
    private int totalPedidos;

    @Override
    public List<String> validar() {
        List<String> erros = new ArrayList<>();
        if (Formatos.vazio(nome) || nome.trim().length() < 2) {
            erros.add("Nome: informe ao menos 2 caracteres.");
        }
        if (!Validacoes.telefoneValido(telefone)) {
            erros.add("Telefone: informe DDD (11 a 99) + 9 dígitos, ex.: (19) 99999-0001.");
        }
        if (!Formatos.vazio(email) && !Validacoes.emailValido(email)) {
            erros.add("E-mail: formato inválido.");
        }
        if (!Formatos.vazio(documento) && !Validacoes.cpfOuCnpjValido(documento)) {
            erros.add("CPF/CNPJ: documento inválido (confira os dígitos).");
        }
        if (endereco == null) {
            erros.add("Endereço: obrigatório.");
        } else {
            erros.addAll(endereco.validar());
        }
        return erros;
    }

    /**
     * Retorna {@code true} se o documento for um CNPJ.
     *
     * @return {@code true} se o documento for um CNPJ
     */
    public boolean isPessoaJuridica() {
        return Validacoes.digitos(documento).length() == 14;
    }

    @Override
    public String getDescricaoResumida() {
        return nome + (telefone != null ? " — " + telefone : "");
    }

    /**
     * Retorna nome ou razão social.
     *
     * @return nome ou razão social
     */
    public String getNome() { return nome; }
    /**
     * Define nome ou razão social.
     *
     * @param nome nome ou razão social
     */
    public void setNome(String nome) { this.nome = Formatos.limpar(nome); }
    /**
     * Retorna telefone com DDD.
     *
     * @return telefone com DDD
     */
    public String getTelefone() { return telefone; }
    /**
     * Define telefone com DDD.
     *
     * @param telefone telefone com DDD
     */
    public void setTelefone(String telefone) { this.telefone = Formatos.limpar(telefone); }
    /**
     * Retorna e-mail (opcional).
     *
     * @return e-mail (opcional)
     */
    public String getEmail() { return email; }
    /**
     * Define e-mail (opcional).
     *
     * @param email e-mail (opcional)
     */
    public void setEmail(String email) { this.email = Formatos.limpar(email); }
    /**
     * Retorna cPF ou CNPJ formatado (opcional).
     *
     * @return CPF ou CNPJ formatado (opcional)
     */
    public String getDocumento() { return documento; }
    /**
     * Define cPF ou CNPJ, com ou sem pontuação.
     *
     * @param documento CPF ou CNPJ, com ou sem pontuação
     */
    public void setDocumento(String documento) {
        this.documento = Formatos.vazio(documento) ? null : Validacoes.formatarDocumento(documento.trim());
    }
    /**
     * Retorna endereço de entrega.
     *
     * @return endereço de entrega
     */
    public Endereco getEndereco() { return endereco; }
    /**
     * Define endereço de entrega.
     *
     * @param endereco endereço de entrega
     */
    public void setEndereco(Endereco endereco) { this.endereco = endereco; }
    /**
     * Retorna quantidade de pedidos não cancelados.
     *
     * @return quantidade de pedidos não cancelados
     */
    public int getTotalPedidos() { return totalPedidos; }
    /**
     * Define quantidade de pedidos (preenchido pelo DAO).
     *
     * @param totalPedidos quantidade de pedidos (preenchido pelo DAO)
     */
    public void setTotalPedidos(int totalPedidos) { this.totalPedidos = totalPedidos; }
}
