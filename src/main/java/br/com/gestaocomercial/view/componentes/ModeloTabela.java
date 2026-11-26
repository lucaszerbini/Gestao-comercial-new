package br.com.gestaocomercial.view.componentes;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Modelo de tabela genérico: uma linha por objeto, colunas definidas por {@link Coluna}.
 * Uma única classe atende todas as listagens do sistema (clientes, produtos, pedidos...).
 *
 * @param <T> tipo de objeto exibido
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class ModeloTabela<T> extends AbstractTableModel {

    private final List<Coluna<T>> colunas;
    private List<T> linhas = new ArrayList<>();

    /**
     * Cria uma nova instância.
     *
     * @param colunas definição das colunas
     */
    public ModeloTabela(List<Coluna<T>> colunas) {
        this.colunas = List.copyOf(colunas);
    }

    /**
     * Substitui as linhas da tabela.
     *
     * @param dados novas linhas
     */
    public void setDados(List<T> dados) {
        this.linhas = new ArrayList<>(dados);
        fireTableDataChanged();
    }

    /**
     * Retorna objeto da linha.
     *
     * @param linha índice no modelo
     * @return objeto da linha
     */
    public T getLinha(int linha) {
        return linhas.get(linha);
    }

    /**
     * Retorna todas as linhas.
     *
     * @return todas as linhas
     */
    public List<T> getLinhas() {
        return List.copyOf(linhas);
    }

    /**
     * Retorna definição da coluna.
     *
     * @param indice índice da coluna
     * @return definição da coluna
     */
    public Coluna<T> getColuna(int indice) {
        return colunas.get(indice);
    }

    @Override
    public int getRowCount() {
        return linhas.size();
    }

    @Override
    public int getColumnCount() {
        return colunas.size();
    }

    @Override
    public String getColumnName(int coluna) {
        return colunas.get(coluna).titulo();
    }

    @Override
    public Class<?> getColumnClass(int coluna) {
        return switch (colunas.get(coluna).formato()) {
            case MOEDA, QUANTIDADE -> java.math.BigDecimal.class;
            case NUMERO -> Long.class;
            default -> Object.class;
        };
    }

    @Override
    public Object getValueAt(int linha, int coluna) {
        return colunas.get(coluna).valor().apply(linhas.get(linha));
    }
}
