package br.com.gestaocomercial.integracao.codigobarras;

import br.com.gestaocomercial.exception.ValidacaoException;

/**
 * Código Code 128.
 * <p>
 * Usa o conjunto C (pares de dígitos, mais compacto) quando o conteúdo é só de dígitos
 * em quantidade par; caso contrário usa o conjunto B (ASCII 32 a 126).
 * O símbolo de verificação é a soma ponderada dos valores módulo 103.
 * </p>
 */
public final class CodigoCode128 extends CodigoBarras {

    /** Larguras barra/espaço dos 107 símbolos (0–102 dados, 103–105 início A/B/C, 106 parada). */
    private static final String[] PADROES = {
        "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312", "132212", "221213",
        "221312", "231212", "112232", "122132", "122231", "113222", "123122", "123221", "223211", "221132",
        "221231", "213212", "223112", "312131", "311222", "321122", "321221", "312212", "322112", "322211",
        "212123", "212321", "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
        "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121", "313121", "211331",
        "231131", "213113", "213311", "213131", "311123", "311321", "331121", "312113", "312311", "332111",
        "314111", "221411", "431111", "111224", "111422", "121124", "121421", "141122", "141221", "112214",
        "112412", "122114", "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
        "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112", "421211", "212141",
        "214121", "412121", "111143", "111341", "131141", "114113", "114311", "411113", "411311", "113141",
        "114131", "311141", "411131", "211412", "211214", "211232", "2331112"
    };
    private static final int INICIO_B = 104;
    private static final int INICIO_C = 105;
    private static final int PARADA = 106;

    /**
     * Cria uma nova instância.
     *
     * @param conteudo texto ASCII imprimível (até 80 caracteres)
     * @throws ValidacaoException se houver caracteres fora do ASCII imprimível
     */
    public CodigoCode128(String conteudo) {
        super(validar(conteudo));
    }

    private static String validar(String c) {
        if (c.length() > 80) {
            throw new ValidacaoException("Code 128: no máximo 80 caracteres.");
        }
        for (char ch : c.toCharArray()) {
            if (ch < 32 || ch > 126) {
                throw new ValidacaoException("Code 128: use apenas letras sem acento, números e símbolos comuns.");
            }
        }
        return c;
    }

    @Override
    public String getFormato() {
        return "Code 128";
    }

    /**
     * Retorna valores dos símbolos: início, dados, verificação e parada.
     *
     * @return valores dos símbolos: início, dados, verificação e parada
     */
    int[] simbolos() {
        String c = getConteudo();
        boolean conjuntoC = c.matches("(\\d\\d)+");
        int quantidadeDados = conjuntoC ? c.length() / 2 : c.length();
        int[] s = new int[quantidadeDados + 3];
        s[0] = conjuntoC ? INICIO_C : INICIO_B;
        for (int i = 0; i < quantidadeDados; i++) {
            s[i + 1] = conjuntoC ? Integer.parseInt(c.substring(2 * i, 2 * i + 2)) : c.charAt(i) - 32;
        }
        int soma = s[0];
        for (int i = 1; i <= quantidadeDados; i++) {
            soma += s[i] * i;
        }
        s[quantidadeDados + 1] = soma % 103;
        s[quantidadeDados + 2] = PARADA;
        return s;
    }

    @Override
    public boolean[] codificar() {
        int[] s = simbolos();
        boolean[] m = new boolean[(s.length - 1) * 11 + 13];
        int p = 0;
        for (int simbolo : s) {
            p = escreverLarguras(m, p, PADROES[simbolo]);
        }
        return m;
    }
}
