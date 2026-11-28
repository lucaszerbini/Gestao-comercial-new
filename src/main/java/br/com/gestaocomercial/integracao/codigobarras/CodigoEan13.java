package br.com.gestaocomercial.integracao.codigobarras;

import br.com.gestaocomercial.exception.ValidacaoException;

/**
 * Código EAN-13 (GS1).
 * <p>
 * Estrutura: guarda inicial (101), 6 dígitos à esquerda codificados em L ou G conforme o
 * primeiro dígito, guarda central (01010), 6 dígitos à direita em R e guarda final (101).
 * O 13º dígito é o verificador (pesos 1 e 3 alternados, módulo 10), regra que o sistema
 * original já calculava corretamente.
 * </p>
 */
public final class CodigoEan13 extends CodigoBarras {

    private static final String[] L = {"0001101", "0011001", "0010011", "0111101", "0100011",
            "0110001", "0101111", "0111011", "0110111", "0001011"};
    private static final String[] PARIDADE = {"LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG",
            "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL"};

    /**
     * Cria uma nova instância.
     *
     * @param digitos 12 dígitos (o verificador é calculado) ou 13 (o verificador é conferido)
     * @throws ValidacaoException se não forem 12/13 dígitos ou o verificador estiver errado
     */
    public CodigoEan13(String digitos) {
        super(normalizar(digitos));
    }

    private static String normalizar(String d) {
        if (d == null || !d.matches("\\d{12,13}")) {
            throw new ValidacaoException("EAN-13: informe 12 ou 13 dígitos numéricos.");
        }
        if (d.length() == 12) {
            return d + calcularDigito(d);
        }
        if (!valido(d)) {
            throw new ValidacaoException("EAN-13: dígito verificador inválido (o correto seria "
                    + calcularDigito(d.substring(0, 12)) + ").");
        }
        return d;
    }

    /**
     * Retorna dígito verificador (0 a 9).
     *
     * @param doze os 12 primeiros dígitos
     * @return dígito verificador (0 a 9)
     */
    public static int calcularDigito(String doze) {
        int soma = 0;
        for (int i = 0; i < 12; i++) {
            soma += (doze.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return (10 - soma % 10) % 10;
    }

    /**
     * Retorna {@code true} se for um EAN-13 com verificador correto.
     *
     * @param codigo texto qualquer
     * @return {@code true} se for um EAN-13 com verificador correto
     */
    public static boolean valido(String codigo) {
        return codigo != null && codigo.matches("\\d{13}")
                && calcularDigito(codigo.substring(0, 12)) == codigo.charAt(12) - '0';
    }

    /**
     * Gera um EAN-13 de circulação restrita (prefixo 2): adequado para produtos sem
     * código de fábrica, sem risco de coincidir com o código de um produto industrializado.
     *
     * @param sequencial número sequencial (até 11 dígitos)
     * @return código de 13 dígitos
     */
    public static String paraUsoInterno(long sequencial) {
        String doze = "2" + String.format("%011d", sequencial);
        return doze + calcularDigito(doze);
    }

    @Override
    public String getFormato() {
        return "EAN-13";
    }

    @Override
    public boolean[] codificar() {
        String d = getConteudo();
        boolean[] m = new boolean[95];
        int p = escreverBits(m, 0, "101");
        String paridade = PARIDADE[d.charAt(0) - '0'];
        for (int i = 1; i <= 6; i++) {
            String l = L[d.charAt(i) - '0'];
            p = escreverBits(m, p, paridade.charAt(i - 1) == 'L' ? l : inverter(espelhar(l)));
        }
        p = escreverBits(m, p, "01010");
        for (int i = 7; i <= 12; i++) {
            p = escreverBits(m, p, inverter(L[d.charAt(i) - '0']));
        }
        escreverBits(m, p, "101");
        return m;
    }

    /** Código R = complemento de L; código G = R espelhado. */
    private static String inverter(String bits) {
        StringBuilder sb = new StringBuilder();
        for (char ch : bits.toCharArray()) {
            sb.append(ch == '1' ? '0' : '1');
        }
        return sb.toString();
    }

    private static String espelhar(String bits) {
        return new StringBuilder(bits).reverse().toString();
    }
}
