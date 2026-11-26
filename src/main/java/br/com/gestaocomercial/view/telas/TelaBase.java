package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.BoxLayout;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/**
 * Base das telas exibidas na área principal da janela.
 * Define o cabeçalho padrão (título e subtítulo) e o contrato {@link #atualizar()},
 * chamado sempre que o usuário navega até a tela, para trazer os dados mais recentes
 * do servidor (que podem ter sido alterados por outro computador da rede).
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public abstract class TelaBase extends JPanel {

    /** Serviços do sistema. */
    protected final Servicos servicos;

    /** Área à direita do título, onde as telas colocam os botões de ação. */
    protected final JPanel acoesCabecalho = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

    /**
     * Monta a tela.
     *
     * @param servicos  serviços do sistema
     * @param titulo    título da tela
     * @param subtitulo descrição curta
     */
    protected TelaBase(Servicos servicos, String titulo, String subtitulo) {
        super(new BorderLayout(0, 16));
        this.servicos = servicos;
        setBackground(Tema.FUNDO);
        setBorder(Tema.margem(24));
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(Componentes.rotulo(titulo, 22, Tema.TEXTO, true));
        textos.add(Componentes.rotulo(subtitulo, 13, Tema.TEXTO_2, false));
        acoesCabecalho.setOpaque(false);
        JPanel cabecalho = new JPanel(new BorderLayout(16, 0));
        cabecalho.setOpaque(false);
        cabecalho.add(textos, BorderLayout.WEST);
        cabecalho.add(acoesCabecalho, BorderLayout.EAST);
        add(cabecalho, BorderLayout.NORTH);
    }

    /** Recarrega os dados da tela a partir do servidor. */
    public abstract void atualizar();
}
