package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.view.componentes.Coluna;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.ModeloTabela;
import br.com.gestaocomercial.view.componentes.Tabela;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Tela de listagem com busca, tabela e ações de cadastro (novo, editar, excluir/inativar).
 * <p>
 * Toda a mecânica comum (barra de busca, carga em segundo plano, seleção, duplo clique,
 * contagem de registros) está aqui; cada tela concreta define apenas as colunas, como
 * carregar os dados e o que cada ação faz. Ganchos opcionais permitem filtros, botões
 * e rodapé próprios.
 * </p>
 *
 * @param <T> tipo de objeto listado
 *
 * @serial exclude
 * @author Lucas Nelson Nascimento Zerbini
 */
public abstract class TelaCrudBase<T> extends TelaBase {

    /** Tabela da listagem. */
    protected final Tabela<T> tabela;
    private final JTextField busca = Componentes.campo(18, "Buscar...");
    private final JCheckBox inativos = new JCheckBox("Mostrar inativos");
    private final JLabel contagem = Componentes.rotulo(" ", 12, Tema.TEXTO_2, false);

    /**
     * Monta a tela.
     *
     * @param servicos  serviços
     * @param titulo    título
     * @param subtitulo subtítulo
     */
    protected TelaCrudBase(Servicos servicos, String titulo, String subtitulo) {
        super(servicos, titulo, subtitulo);
        tabela = new Tabela<>(new ModeloTabela<>(colunas()));

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.setOpaque(false);
        filtros.add(busca);
        JButton buscar = Componentes.botao("Buscar");
        buscar.addActionListener(e -> atualizar());
        busca.addActionListener(e -> atualizar());
        filtros.add(buscar);
        if (permiteInativos()) {
            inativos.setOpaque(false);
            inativos.addActionListener(e -> atualizar());
            filtros.add(inativos);
        }
        filtrosExtras(filtros);

        JPanel acoes = acoesCabecalho;
        botoesExtras(acoes);
        if (rotuloExcluir() != null) {
            JButton excluir = Componentes.botaoPerigo(rotuloExcluir());
            excluir.addActionListener(e -> comSelecionado(this::excluir));
            acoes.add(excluir);
        }
        if (rotuloEditar() != null) {
            JButton editar = Componentes.botao(rotuloEditar());
            editar.addActionListener(e -> comSelecionado(this::editar));
            acoes.add(editar);
        }
        JButton novo = Componentes.botaoPrimario(rotuloNovo());
        novo.addActionListener(e -> novo());
        acoes.add(novo);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.add(filtros, BorderLayout.WEST);

        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && rotuloEditar() != null) {
                    comSelecionado(TelaCrudBase.this::editar);
                }
            }
        });

        JPanel centro = new JPanel(new BorderLayout(0, 10));
        centro.setOpaque(false);
        centro.add(barra, BorderLayout.NORTH);
        centro.add(Componentes.rolagem(tabela), BorderLayout.CENTER);
        JPanel sul = new JPanel(new BorderLayout());
        sul.setOpaque(false);
        sul.add(contagem, BorderLayout.WEST);
        JComponent rodape = rodape();
        if (rodape != null) {
            sul.add(rodape, BorderLayout.CENTER);
        }
        centro.add(sul, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
    }

    /**
     * Retorna definição das colunas da tabela.
     *
     * @return definição das colunas da tabela
     */
    protected abstract List<Coluna<T>> colunas();

    /**
     * Busca os dados no serviço. Executado fora da thread da interface.
     *
     * @param texto           texto digitado na busca
     * @param incluirInativos estado do filtro de inativos
     * @return linhas a exibir
     */
    protected abstract List<T> carregar(String texto, boolean incluirInativos);

    /** Ação do botão "Novo". */
    protected abstract void novo();

    /**
     * Ação do botão "Editar" e do duplo clique.
     *
     * @param item linha selecionada
     */
    protected abstract void editar(T item);

    /**
     * Ação do botão de exclusão/inativação (só aparece se {@link #rotuloExcluir()} não for nulo).
     *
     * @param item linha selecionada
     */
    protected void excluir(T item) {
    }

    /**
     * Retorna texto do botão de exclusão, ou {@code null} para não exibir.
     *
     * @return texto do botão de exclusão, ou {@code null} para não exibir
     */
    protected String rotuloExcluir() {
        return "Inativar";
    }

    /**
     * Retorna texto do botão de edição, ou {@code null} para não exibir.
     *
     * @return texto do botão de edição, ou {@code null} para não exibir
     */
    protected String rotuloEditar() {
        return "Editar";
    }

    /**
     * Retorna texto do botão de novo registro.
     *
     * @return texto do botão de novo registro
     */
    protected String rotuloNovo() {
        return "Novo";
    }

    /**
     * Retorna {@code true} para exibir o filtro "Mostrar inativos".
     *
     * @return {@code true} para exibir o filtro "Mostrar inativos"
     */
    protected boolean permiteInativos() {
        return true;
    }

    /**
     * Gancho para filtros adicionais na barra superior.
     *
     * @param painel painel de filtros
     */
    protected void filtrosExtras(JPanel painel) {
    }

    /**
     * Gancho para botões adicionais (à esquerda dos botões padrão).
     *
     * @param painel painel de ações
     */
    protected void botoesExtras(JPanel painel) {
    }

    /**
     * Retorna componente exibido abaixo da tabela, ou {@code null}.
     *
     * @return componente exibido abaixo da tabela, ou {@code null}
     */
    protected JComponent rodape() {
        return null;
    }

    /**
     * Chamado depois que os dados foram carregados (ex.: atualizar totais do rodapé).
     *
     * @param dados linhas carregadas
     */
    protected void aoCarregar(List<T> dados) {
    }

    @Override
    public void atualizar() {
        String texto = busca.getText();
        boolean comInativos = inativos.isSelected();
        Tarefa.executar(this, () -> carregar(texto, comInativos), dados -> {
            tabela.getModelo().setDados(dados);
            contagem.setText(dados.size() + (dados.size() == 1 ? " registro" : " registros"));
            aoCarregar(dados);
        });
    }

    /**
     * Executa a ação com a linha selecionada, ou avisa se nenhuma estiver selecionada.
     *
     * @param acao ação
     */
    protected void comSelecionado(Consumer<T> acao) {
        tabela.getSelecionado().ifPresentOrElse(acao,
                () -> Mensagens.aviso(this, "Selecione um registro na lista."));
    }
}
