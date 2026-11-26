package br.com.gestaocomercial;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.config.ConfiguracaoBanco;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.Tema;
import br.com.gestaocomercial.view.telas.TelaLogin;

import javax.swing.SwingUtilities;
import java.util.Locale;

/**
 * Ponto de entrada do sistema Gestão Comercial.
 * <p>
 * Sequência de inicialização: aplica o tema, lê o {@code db.properties}, testa a conexão
 * com o servidor MySQL da rede, cria os serviços e abre a janela principal. Se a
 * configuração ou o servidor falharem, mostra a causa e encerra.
 * </p>
 *
 * @author Lucas Nelson Nascimento Zerbini
 */
public final class App {

    private App() {
    }

    /**
     * Inicia o sistema.
     *
     * @param args não utilizados
     */
    public static void main(String[] args) {
        Locale.setDefault(Locale.of("pt", "BR"));
        SwingUtilities.invokeLater(() -> {
            Tema.aplicar();
            try {
                ConexaoFactory conexoes = new ConexaoFactory(ConfiguracaoBanco.carregar());
                conexoes.testar();
                new TelaLogin(Servicos.criar(conexoes), conexoes).setVisible(true);
            } catch (RuntimeException e) {
                Mensagens.erro(null, e);
                System.exit(1);
            }
        });
    }
}
