package br.com.gestaocomercial.util;

import java.util.regex.Pattern;

/**
 * Validações de formato de dados brasileiros: CPF, CNPJ, CEP, UF, e-mail e telefone.
 * CPF e CNPJ são conferidos pelos dígitos verificadores, não só pelo formato.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class Validacoes {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern CEP = Pattern.compile("^\\d{5}-?\\d{3}$");
    private static final Pattern UF = Pattern.compile(
            "^(AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO)$");

    private Validacoes() {
    }

    /**
     * Retorna apenas os dígitos do texto.
     *
     * @param texto texto qualquer
     * @return apenas os dígitos do texto
     */
    public static String digitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }

    /**
     * Confere os dois dígitos verificadores do CPF.
     *
     * @param cpf com ou sem pontuação
     * @return {@code true} se válido
     */
    public static boolean cpfValido(String cpf) {
        String d = digitos(cpf);
        if (d.length() != 11 || d.chars().distinct().count() == 1) {
            return false;
        }
        return digitoCpf(d, 9) == d.charAt(9) - '0' && digitoCpf(d, 10) == d.charAt(10) - '0';
    }

    private static int digitoCpf(String d, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (d.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }

    /**
     * Confere os dois dígitos verificadores do CNPJ.
     *
     * @param cnpj com ou sem pontuação
     * @return {@code true} se válido
     */
    public static boolean cnpjValido(String cnpj) {
        String d = digitos(cnpj);
        if (d.length() != 14 || d.chars().distinct().count() == 1) {
            return false;
        }
        int[] pesos1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int[] pesos2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        return digitoCnpj(d, pesos1) == d.charAt(12) - '0' && digitoCnpj(d, pesos2) == d.charAt(13) - '0';
    }

    private static int digitoCnpj(String d, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (d.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    /**
     * Retorna {@code true} se for um CPF ou um CNPJ válido.
     *
     * @param documento CPF ou CNPJ
     * @return {@code true} se for um CPF ou um CNPJ válido
     */
    public static boolean cpfOuCnpjValido(String documento) {
        return cpfValido(documento) || cnpjValido(documento);
    }

    /**
     * Retorna {@code true} se o formato for válido.
     *
     * @param email endereço de e-mail
     * @return {@code true} se o formato for válido
     */
    public static boolean emailValido(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    /**
     * Retorna {@code true} se tiver 8 dígitos.
     *
     * @param cep CEP com ou sem hífen
     * @return {@code true} se tiver 8 dígitos
     */
    public static boolean cepValido(String cep) {
        return cep != null && CEP.matcher(cep.trim()).matches();
    }

    /**
     * Retorna {@code true} se for uma UF brasileira.
     *
     * @param uf sigla do estado
     * @return {@code true} se for uma UF brasileira
     */
    public static boolean ufValida(String uf) {
        return uf != null && UF.matcher(uf.trim().toUpperCase()).matches();
    }

    /**
     * Retorna {@code true} se tiver DDD de 11 a 99 seguido de 9 dígitos (11 dígitos no total),
     * como {@code (19) 99999-0001}. Regra definida pelo grupo em 12/11/2026.
     *
     * @param telefone telefone com DDD, com ou sem máscara
     * @return {@code true} se estiver no formato exigido
     */
    public static boolean telefoneValido(String telefone) {
        String d = digitos(telefone);
        return d.length() == 11 && Integer.parseInt(d.substring(0, 2)) >= 11;
    }

    /**
     * Retorna {@code true} se o valor em reais não tiver mais de 2 casas decimais (nada abaixo de R$ 0,01).
     *
     * @param valor valor; {@code null} é aceito (a obrigatoriedade é conferida à parte)
     * @return {@code true} se tiver no máximo 2 casas decimais
     */
    public static boolean centavosValidos(java.math.BigDecimal valor) {
        return valor == null || valor.stripTrailingZeros().scale() <= 2;
    }

    /**
     * Formata CPF ({@code 000.000.000-00}) ou CNPJ ({@code 00.000.000/0000-00}).
     *
     * @param documento só dígitos ou já formatado
     * @return documento formatado, ou o texto original se não tiver 11 ou 14 dígitos
     */
    public static String formatarDocumento(String documento) {
        String d = digitos(documento);
        if (d.length() == 11) {
            return d.replaceFirst("(\\d{3})(\\d{3})(\\d{3})(\\d{2})", "$1.$2.$3-$4");
        }
        if (d.length() == 14) {
            return d.replaceFirst("(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})", "$1.$2.$3/$4-$5");
        }
        return documento;
    }

    /**
     * Retorna cEP no formato {@code 00000-000}.
     *
     * @param cep CEP com ou sem hífen
     * @return CEP no formato {@code 00000-000}
     */
    public static String formatarCep(String cep) {
        String d = digitos(cep);
        return d.length() == 8 ? d.substring(0, 5) + "-" + d.substring(5) : cep;
    }
}
