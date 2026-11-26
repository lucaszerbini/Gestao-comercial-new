package br.com.gestaocomercial.view.componentes;

import br.com.gestaocomercial.exception.SistemaException;

import javax.swing.JOptionPane;
import java.awt.Component;

/**
 * Janelas de mensagem padronizadas. É aqui que as exceções do sistema chegam ao usuário:
 * erros previstos ({@link SistemaException}) mostram a sua mensagem; erros inesperados
 * mostram um texto genérico e o detalhe técnico.
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class Mensagens {

    private Mensagens() {
    }

    /**
     * Mostra uma mensagem de sucesso.
     *
     * @param pai      componente de referência
     * @param mensagem texto de sucesso
     */
    public static void sucesso(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Concluído", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Mostra um aviso.
     *
     * @param pai      componente de referência
     * @param mensagem aviso
     */
    public static void aviso(Component pai, String mensagem) {
        JOptionPane.showMessageDialog(pai, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Mostra um erro ao usuário, com a mensagem adequada ao tipo de exceção.
     *
     * @param pai  componente de referência
     * @param erro exceção capturada
     */
    public static void erro(Component pai, Throwable erro) {
        Throwable causa = erro;
        while (causa.getCause() != null && !(causa instanceof SistemaException)) {
            causa = causa.getCause();
        }
        if (causa instanceof SistemaException se) {
            int tipo = se instanceof br.com.gestaocomercial.exception.PersistenciaException
                    ? JOptionPane.ERROR_MESSAGE : JOptionPane.WARNING_MESSAGE;
            JOptionPane.showMessageDialog(pai, se.getMessage(), se.getTitulo(), tipo);
        } else {
            erro.printStackTrace();
            JOptionPane.showMessageDialog(pai, "Ocorreu um erro inesperado.\nDetalhe técnico: " + causa,
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Retorna {@code true} se o usuário confirmou.
     *
     * @param pai      componente de referência
     * @param mensagem pergunta
     * @return {@code true} se o usuário confirmou
     */
    public static boolean confirmar(Component pai, String mensagem) {
        return JOptionPane.showConfirmDialog(pai, mensagem, "Confirmar", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
