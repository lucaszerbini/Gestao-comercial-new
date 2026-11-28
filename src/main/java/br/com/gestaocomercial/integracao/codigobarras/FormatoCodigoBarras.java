package br.com.gestaocomercial.integracao.codigobarras;

/**
 * Formatos de código de barras suportados.
 * <p>
 * EAN-8 e CODE39, oferecidos na tela antiga, foram removidos: o sistema original
 * desenhava as mesmas barras decorativas para qualquer formato. Ficaram os dois
 * formatos implementados de verdade.
 * </p>
 */
public enum FormatoCodigoBarras {
    /** EAN-13: 13 dígitos, padrão do varejo. */
    EAN13("EAN-13 (produtos)"),
    /** Code 128: texto livre (ASCII), usado em etiquetas internas. */
    CODE128("Code 128 (texto livre)");

    private final String descricao;

    FormatoCodigoBarras(String descricao) {
        this.descricao = descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
