package br.com.gestaocomercial.integracao.impressao;

import br.com.gestaocomercial.model.ItemPedido;
import br.com.gestaocomercial.model.Pedido;
import br.com.gestaocomercial.util.Formatos;

import java.util.ArrayList;
import java.util.List;

/**
 * Texto do cupom de um pedido, em colunas fixas (como em impressora de cupom).
 * <p>
 * Substitui o envio ESC/POS por TCP do sistema original: sem a impressora térmica
 * disponível, o cupom é exibido na tela e impresso pela impressora do sistema
 * operacional (inclusive "Imprimir para PDF").
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public class CupomPedido {

    /** Largura do cupom em caracteres. */
    public static final int COLUNAS = 42;

    private final String empresa;

    /**
     * Cria uma nova instância.
     *
     * @param empresa nome exibido no topo do cupom
     */
    public CupomPedido(String empresa) {
        this.empresa = empresa;
    }

    /**
     * Retorna linhas do cupom.
     *
     * @param p pedido com itens
     * @return linhas do cupom
     */
    public List<String> gerar(Pedido p) {
        List<String> linhas = new ArrayList<>();
        String separador = "-".repeat(COLUNAS);
        linhas.add(centralizar(empresa.toUpperCase()));
        linhas.add(centralizar("CUPOM DE PEDIDO — NÃO É DOCUMENTO FISCAL"));
        linhas.add(separador);
        linhas.add("Pedido #" + p.getId() + "   " + Formatos.dataHora(p.getCriadoEm()));
        linhas.add("Cliente: " + (p.getClienteNome() == null ? "Balcão" : p.getClienteNome()));
        linhas.add("Status: " + p.getStatus());
        linhas.add(separador);
        for (ItemPedido item : p.getItens()) {
            linhas.add(cortar(item.getProdutoNome(), COLUNAS));
            String qtd = "  " + Formatos.quantidade(item.getQuantidade()) + " " + item.getUnidade().getCodigo()
                    + " x " + Formatos.moeda(item.getPrecoUnitario());
            linhas.add(colunas(qtd, Formatos.moeda(item.getSubtotal())));
        }
        linhas.add(separador);
        linhas.add(colunas("Subtotal", Formatos.moeda(p.getSubtotal())));
        if (p.getDesconto().signum() > 0) {
            linhas.add(colunas("Desconto", "-" + Formatos.moeda(p.getDesconto())));
        }
        if (p.getTaxaEntrega().signum() > 0) {
            String rotulo = p.getDistanciaKm() == null ? "Entrega"
                    : "Entrega (" + Formatos.quantidade(p.getDistanciaKm()) + " km)";
            linhas.add(colunas(rotulo, Formatos.moeda(p.getTaxaEntrega())));
        }
        linhas.add(colunas("TOTAL", Formatos.moeda(p.getTotal())));
        if (p.getObservacoes() != null) {
            linhas.add(separador);
            linhas.add("Obs.: " + p.getObservacoes());
        }
        linhas.add(separador);
        return linhas;
    }

    private static String colunas(String esquerda, String direita) {
        int espacos = COLUNAS - esquerda.length() - direita.length();
        if (espacos < 1) {
            esquerda = cortar(esquerda, COLUNAS - direita.length() - 1);
            espacos = 1;
        }
        return esquerda + " ".repeat(espacos) + direita;
    }

    private static String centralizar(String texto) {
        String t = cortar(texto, COLUNAS);
        return " ".repeat((COLUNAS - t.length()) / 2) + t;
    }

    private static String cortar(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max);
    }
}
