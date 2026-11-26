package br.com.gestaocomercial.util;

import br.com.gestaocomercial.exception.ValidacaoException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Conversões entre o texto digitado na interface e os tipos do sistema
 * (valores monetários, quantidades e datas), no padrão brasileiro.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class Formatos {

    /** Localidade usada em toda a interface. */
    public static final Locale BRASIL = Locale.of("pt", "BR");

    private static final DateTimeFormatter DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Formatos() {
    }

    /**
     * Arredonda para centavos (2 casas, meio para cima).
     *
     * @param valor valor a arredondar; {@code null} vira zero
     * @return valor com escala 2
     */
    public static BigDecimal centavos(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Retorna texto no formato {@code R$ 1.234,56}.
     *
     * @param valor valor monetário
     * @return texto no formato {@code R$ 1.234,56}
     */
    public static String moeda(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(BRASIL).format(centavos(valor));
    }

    /**
     * Retorna texto com 2 casas no padrão brasileiro, sem símbolo, ex.: {@code 1234,50}.
     *
     * @param valor número qualquer
     * @return texto com 2 casas no padrão brasileiro, sem símbolo, ex.: {@code 1234,50}
     */
    public static String numero(BigDecimal valor) {
        if (valor == null) {
            return "";
        }
        return centavos(valor).toPlainString().replace('.', ',');
    }

    /**
     * Retorna texto sem zeros desnecessários, ex.: {@code 2} ou {@code 1,5}.
     *
     * @param valor quantidade (pode ser fracionada, ex.: kg)
     * @return texto sem zeros desnecessários, ex.: {@code 2} ou {@code 1,5}
     */
    public static String quantidade(BigDecimal valor) {
        if (valor == null) {
            return "";
        }
        NumberFormat f = NumberFormat.getNumberInstance(BRASIL);
        f.setMaximumFractionDigits(3);
        return f.format(valor);
    }

    /**
     * Converte texto digitado em número. Aceita {@code 1234.56}, {@code 1234,56}
     * e {@code 1.234,56}; ignora o prefixo {@code R$}.
     *
     * @param texto texto digitado
     * @param campo nome do campo, usado na mensagem de erro
     * @return número; {@code null} se o texto estiver vazio
     * @throws ValidacaoException se o texto não for um número
     */
    public static BigDecimal decimal(String texto, String campo) {
        if (vazio(texto)) {
            return null;
        }
        String t = texto.replace("R$", "").replace(" ", "").trim();
        if (t.contains(",")) {
            t = t.replace(".", "").replace(",", ".");
        }
        try {
            return new BigDecimal(t);
        } catch (NumberFormatException e) {
            throw new ValidacaoException(campo + ": valor numérico inválido (" + texto + ")");
        }
    }

    /**
     * Converte texto em inteiro.
     *
     * @param texto texto digitado
     * @param campo nome do campo, usado na mensagem de erro
     * @return inteiro; {@code null} se vazio
     * @throws ValidacaoException se não for inteiro
     */
    public static Integer inteiro(String texto, String campo) {
        if (vazio(texto)) {
            return null;
        }
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new ValidacaoException(campo + ": número inteiro inválido (" + texto + ")");
        }
    }

    /**
     * Converte texto {@code dd/MM/aaaa} em data.
     *
     * @param texto texto digitado
     * @param campo nome do campo, usado na mensagem de erro
     * @return data; {@code null} se vazio
     * @throws ValidacaoException se a data for inválida
     */
    public static LocalDate data(String texto, String campo) {
        if (vazio(texto)) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim(), DATA);
        } catch (DateTimeParseException e) {
            throw new ValidacaoException(campo + ": data inválida, use dd/mm/aaaa (" + texto + ")");
        }
    }

    /**
     * Retorna texto {@code dd/MM/aaaa}, ou vazio se {@code null}.
     *
     * @param data data
     * @return texto {@code dd/MM/aaaa}, ou vazio se {@code null}
     */
    public static String data(LocalDate data) {
        return data == null ? "" : DATA.format(data);
    }

    /**
     * Retorna texto {@code dd/MM/aaaa HH:mm}, ou vazio se {@code null}.
     *
     * @param dataHora data e hora
     * @return texto {@code dd/MM/aaaa HH:mm}, ou vazio se {@code null}
     */
    public static String dataHora(LocalDateTime dataHora) {
        return dataHora == null ? "" : DATA_HORA.format(dataHora);
    }

    /**
     * Retorna {@code true} se for nulo ou só espaços.
     *
     * @param texto texto qualquer
     * @return {@code true} se for nulo ou só espaços
     */
    public static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }

    /**
     * Retorna texto sem espaços nas pontas, ou {@code null} se vazio.
     *
     * @param texto texto qualquer
     * @return texto sem espaços nas pontas, ou {@code null} se vazio
     */
    public static String limpar(String texto) {
        return vazio(texto) ? null : texto.trim();
    }
}
