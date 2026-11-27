package br.com.gestaocomercial.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Geração e conferência de hashes de senha com PBKDF2 (HMAC-SHA256) e salt aleatório.
 * <p>
 * Usa apenas o JDK ({@code javax.crypto}), sem dependências externas. O hash guardado tem o
 * formato {@code iteracoes:saltBase64:hashBase64}, de modo que o salt e o custo ficam junto do
 * próprio valor e a conferência não precisa de nenhuma tabela à parte. A comparação é feita em
 * tempo constante ({@link MessageDigest#isEqual}) para não vazar informação pelo tempo de resposta.
 * </p>
 *  
 * @author Silvia Yukie Moriyama
 */
public final class SenhaHash {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACOES = 120_000;
    private static final int BYTES_SALT = 16;
    private static final int BITS_CHAVE = 256;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private SenhaHash() {
    }

    /**
     * Gera o hash de uma senha, com salt aleatório novo.
     *
     * @param senha senha em texto puro
     * @return valor no formato {@code iteracoes:saltBase64:hashBase64}, pronto para gravar no banco
     */
    public static String gerar(String senha) {
        byte[] salt = new byte[BYTES_SALT];
        ALEATORIO.nextBytes(salt);
        byte[] hash = calcular(senha, salt, ITERACOES);
        return ITERACOES + ":" + base64(salt) + ":" + base64(hash);
    }

    /**
     * Confere se uma senha corresponde ao hash guardado.
     *
     * @param senha      senha em texto puro digitada pelo usuário
     * @param armazenado valor gerado por {@link #gerar(String)} e guardado no banco
     * @return {@code true} se a senha confere; {@code false} se não confere ou se o valor é inválido
     */
    public static boolean verificar(String senha, String armazenado) {
        if (senha == null || armazenado == null) {
            return false;
        }
        String[] partes = armazenado.split(":");
        if (partes.length != 3) {
            return false;
        }
        try {
            int iteracoes = Integer.parseInt(partes[0]);
            byte[] salt = debase64(partes[1]);
            byte[] esperado = debase64(partes[2]);
            byte[] obtido = calcular(senha, salt, iteracoes);
            return MessageDigest.isEqual(esperado, obtido);
        } catch (RuntimeException valorInvalido) {
            return false;
        }
    }

    private static byte[] calcular(String senha, byte[] salt, int iteracoes) {
        try {
            PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), salt, iteracoes, BITS_CHAVE);
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Falha ao calcular o hash da senha.", e);
        }
    }

    private static String base64(byte[] dados) {
        return Base64.getEncoder().encodeToString(dados);
    }

    private static byte[] debase64(String texto) {
        return Base64.getDecoder().decode(texto);
    }

    /**
     * Utilitário de linha de comando para gerar o hash usado ao semear o banco de dados.
     * <p>
     * Uso: {@code java -cp target/classes br.com.gestaocomercial.util.SenhaHash <senha>}.
     * Copie a linha impressa para o {@code INSERT} do usuário administrador em {@code sql/01_schema.sql}.
     * </p>
     *
     * @param args {@code args[0]} = senha a transformar (padrão {@code admin123})
     */
    public static void main(String[] args) {
        String senha = args.length > 0 ? args[0] : "admin123";
        System.out.println(gerar(senha));
    }
}
