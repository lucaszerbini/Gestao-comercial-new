package br.com.gestaocomercial.view.componentes;

import br.com.gestaocomercial.util.Formatos;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.Color;
import java.awt.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Function;

/**
 * Tabela padrão do sistema: ordenável por coluna, seleção de uma linha e células
 * formatadas conforme o {@link Coluna.Formato}.
 *
 * @param <T> tipo de objeto das linhas
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public class Tabela<T> extends JTable {

    private final ModeloTabela<T> modelo;
    private Function<T, Color> corDaLinha = t -> null;

    /**
     * Cria uma nova instância.
     *
     * @param modelo modelo com as colunas
     */
    public Tabela(ModeloTabela<T> modelo) {
        super(modelo);
        this.modelo = modelo;
        setRowSorter(new TableRowSorter<>(modelo));
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setRowHeight(30);
        setFillsViewportHeight(true);
        setShowVerticalLines(false);
        getTableHeader().setReorderingAllowed(false);
        setDefaultRenderer(Object.class, new Renderizador());
        setDefaultRenderer(BigDecimal.class, new Renderizador());
        setDefaultRenderer(Long.class, new Renderizador());
        for (int i = 0; i < modelo.getColumnCount(); i++) {
            int largura = modelo.getColuna(i).largura();
            if (largura > 0) {
                getColumnModel().getColumn(i).setPreferredWidth(largura);
                getColumnModel().getColumn(i).setMaxWidth(largura * 2);
            }
        }
    }

    /**
     * Retorna modelo da tabela.
     *
     * @return modelo da tabela
     */
    public ModeloTabela<T> getModelo() {
        return modelo;
    }

    /**
     * Retorna objeto da linha selecionada, considerando a ordenação.
     *
     * @return objeto da linha selecionada, considerando a ordenação
     */
    public Optional<T> getSelecionado() {
        int linha = getSelectedRow();
        return linha < 0 ? Optional.empty() : Optional.of(modelo.getLinha(convertRowIndexToModel(linha)));
    }

    /**
     * Define uma cor de texto por linha (ex.: âmbar para estoque baixo).
     *
     * @param corDaLinha função que devolve a cor, ou {@code null} para a cor padrão
     */
    public void setCorDaLinha(Function<T, Color> corDaLinha) {
        this.corDaLinha = corDaLinha;
    }

    private class Renderizador extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionado,
                                                       boolean foco, int linha, int coluna) {
            Coluna.Formato formato = modelo.getColuna(convertColumnIndexToModel(coluna)).formato();
            JLabel l = (JLabel) super.getTableCellRendererComponent(tabela, formatar(valor, formato),
                    selecionado, false, linha, coluna);
            l.setHorizontalAlignment(switch (formato) {
                case MOEDA, QUANTIDADE, NUMERO -> SwingConstants.RIGHT;
                case DATA, DATA_HORA -> SwingConstants.CENTER;
                default -> SwingConstants.LEFT;
            });
            l.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 8, 0, 8));
            Color cor = corDaLinha.apply(modelo.getLinha(convertRowIndexToModel(linha)));
            l.setForeground(cor != null ? cor : Tema.TEXTO);
            l.setBackground(selecionado ? Tema.FUNDO_4 : Tema.FUNDO_2);
            return l;
        }

        private Object formatar(Object valor, Coluna.Formato formato) {
            if (valor == null) {
                return "";
            }
            return switch (formato) {
                case MOEDA -> Formatos.moeda((BigDecimal) valor);
                case QUANTIDADE -> Formatos.quantidade((BigDecimal) valor);
                case DATA -> Formatos.data((LocalDate) valor);
                case DATA_HORA -> Formatos.dataHora((LocalDateTime) valor);
                default -> valor;
            };
        }
    }
}
