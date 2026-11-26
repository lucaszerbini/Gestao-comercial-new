package br.com.gestaocomercial.view.componentes;

import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Executa uma operação de banco fora da thread da interface (com {@link SwingWorker}).
 * <p>
 * Como o banco fica em outro computador da rede, uma consulta pode levar alguns instantes;
 * rodando em segundo plano, a janela não "congela". O resultado volta para a thread
 * da interface, e qualquer erro é exibido por {@link Mensagens#erro}.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class Tarefa {

    private Tarefa() {
    }

    /**
     * Executa o trabalho em segundo plano e entrega o resultado à interface.
     *
     * @param pai        componente que recebe o cursor de espera e as mensagens
     * @param trabalho   operação demorada (chama serviços)
     * @param aoConcluir o que fazer com o resultado, já na thread da interface
     * @param <R>        tipo do resultado
     */
    public static <R> void executar(Component pai, Supplier<R> trabalho, Consumer<R> aoConcluir) {
        if (pai != null) {
            pai.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<R, Void>() {
            @Override
            protected R doInBackground() {
                return trabalho.get();
            }

            @Override
            protected void done() {
                if (pai != null) {
                    pai.setCursor(Cursor.getDefaultCursor());
                }
                try {
                    aoConcluir.accept(get());
                } catch (ExecutionException e) {
                    Mensagens.erro(pai, e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (RuntimeException e) {
                    Mensagens.erro(pai, e);
                }
            }
        }.execute();
    }
}
