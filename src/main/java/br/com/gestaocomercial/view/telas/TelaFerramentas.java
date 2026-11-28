package br.com.gestaocomercial.view.telas;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.config.ConfiguracaoBanco;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.integracao.cep.CoordenadasCep;
import br.com.gestaocomercial.integracao.codigobarras.CodigoBarras;
import br.com.gestaocomercial.integracao.codigobarras.FormatoCodigoBarras;
import br.com.gestaocomercial.integracao.impressao.ImpressaoImagem;
import br.com.gestaocomercial.model.ConfiguracaoEntrega;
import br.com.gestaocomercial.model.Produto;
import br.com.gestaocomercial.service.Servicos;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.util.Validacoes;
import br.com.gestaocomercial.view.componentes.CampoMoeda;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mascara;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.PainelFormulario;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Ferramentas: geração de etiquetas com código de barras, parâmetros da taxa de entrega
 * e informações da conexão com o servidor (útil ao configurar a rede local).
 *
 * @serial exclude
 */
public class TelaFerramentas extends TelaBase {

    private final ConexaoFactory conexoes;
    private final JComboBox<FormatoCodigoBarras> formato = new JComboBox<>(FormatoCodigoBarras.values());
    private final JTextField conteudo = Componentes.campo(18, "código ou texto");
    private final JComboBox<Produto> produtos = new JComboBox<>();
    private final JLabel previa = new JLabel("A etiqueta aparece aqui", SwingConstants.CENTER);
    private BufferedImage imagemAtual;

    private final CoordenadasCep coordenadasCep = new CoordenadasCep();
    private final JTextField cepLoja = Componentes.campo(Mascara.CEP);
    private final PainelFormulario painelEntrega = new PainelFormulario();
    private final JLabel localizacaoLoja = Componentes.rotulo(" ", 11, Tema.TEXTO_2, false);
    /** Configuração lida do banco: se o CEP não mudar, as coordenadas dela são mantidas. */
    private ConfiguracaoEntrega entregaAtual = new ConfiguracaoEntrega();
    private final CampoMoeda taxaBase = Componentes.campoMoeda();
    private final CampoMoeda valorKm = Componentes.campoMoeda();

    /**
     * Monta a tela.
     *
     * @param servicos serviços do sistema
     * @param conexoes fábrica de conexões (para exibir e testar o servidor)
     */
    public TelaFerramentas(Servicos servicos, ConexaoFactory conexoes) {
        super(servicos, "Ferramentas", "Etiquetas com código de barras, entrega e conexão com o servidor");
        this.conexoes = conexoes;
        JPanel colunas = new JPanel(new GridLayout(1, 2, 16, 0));
        colunas.setOpaque(false);
        colunas.add(cartao("Etiqueta com código de barras", montarCodigoBarras()));
        JPanel direita = new JPanel(new BorderLayout(0, 16));
        direita.setOpaque(false);
        direita.add(cartao("Taxa de entrega por distância", montarEntrega()), BorderLayout.NORTH);
        direita.add(cartao("Servidor (rede local)", montarConexao()), BorderLayout.CENTER);
        colunas.add(direita);
        add(colunas, BorderLayout.CENTER);
    }

    private JComponent cartao(String titulo, JComponent conteudoCartao) {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(Tema.FUNDO_2);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Tema.BORDA), Tema.margem(16)));
        p.add(Componentes.rotulo(titulo, 15, Tema.TEXTO, true), BorderLayout.NORTH);
        p.add(conteudoCartao, BorderLayout.CENTER);
        return p;
    }

    private JComponent montarCodigoBarras() {
        produtos.addItem(null);
        produtos.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> l, Object v, int i,
                                                                   boolean s, boolean f) {
                String t = v instanceof Produto p ? p.getNome() + " (" + p.getCodigoBarras() + ")" : "— escolher produto —";
                return super.getListCellRendererComponent(l, t, i, s, f);
            }
        });
        produtos.addActionListener(e -> {
            if (produtos.getSelectedItem() instanceof Produto p) {
                conteudo.setText(p.getCodigoBarras());
                formato.setSelectedItem(p.getCodigoBarras().matches("\\d{13}")
                        ? FormatoCodigoBarras.EAN13 : FormatoCodigoBarras.CODE128);
            }
        });
        PainelFormulario f = new PainelFormulario();
        f.adicionar("Produto", produtos);
        f.adicionarPar("Formato", formato, "Conteúdo", conteudo);

        JButton gerar = Componentes.botaoPrimario("Gerar");
        JButton salvar = Componentes.botao("Salvar PNG");
        JButton imprimir = Componentes.botao("Imprimir");
        gerar.addActionListener(e -> gerar());
        salvar.addActionListener(e -> salvarPng());
        imprimir.addActionListener(e -> imprimir());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(gerar);
        botoes.add(salvar);
        botoes.add(imprimir);

        previa.setForeground(Tema.TEXTO_2);
        previa.setPreferredSize(new Dimension(380, 200));
        previa.setBorder(BorderFactory.createDashedBorder(Tema.BORDA));

        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        JPanel topo = new JPanel(new BorderLayout(0, 8));
        topo.setOpaque(false);
        topo.add(f, BorderLayout.CENTER);
        topo.add(botoes, BorderLayout.SOUTH);
        p.add(topo, BorderLayout.NORTH);
        p.add(previa, BorderLayout.CENTER);
        p.add(Componentes.rotulo("<html>Leitores USB funcionam como teclado: no pedido, clique no campo"
                + " \"Código\" e leia a etiqueta.</html>", 11, Tema.TEXTO_2, false), BorderLayout.SOUTH);
        return p;
    }

    private void gerar() {
        try {
            CodigoBarras cb = CodigoBarras.criar((FormatoCodigoBarras) formato.getSelectedItem(), conteudo.getText());
            imagemAtual = cb.renderizar(3, 110);
            conteudo.setText(cb.getConteudo());
            previa.setText(null);
            previa.setIcon(new ImageIcon(imagemAtual));
        } catch (RuntimeException e) {
            Mensagens.erro(this, e);
        }
    }

    private void salvarPng() {
        if (imagemAtual == null) {
            Mensagens.aviso(this, "Gere a etiqueta primeiro.");
            return;
        }
        JFileChooser escolha = new JFileChooser();
        escolha.setSelectedFile(new File("etiqueta-" + Formatos.limpar(conteudo.getText()) + ".png"));
        escolha.setFileFilter(new FileNameExtensionFilter("Imagem PNG", "png"));
        if (escolha.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                ImageIO.write(imagemAtual, "png", escolha.getSelectedFile());
                Mensagens.sucesso(this, "Etiqueta salva em " + escolha.getSelectedFile().getAbsolutePath());
            } catch (IOException e) {
                Mensagens.aviso(this, "Não foi possível salvar: " + e.getMessage());
            }
        }
    }

    private void imprimir() {
        if (imagemAtual == null) {
            Mensagens.aviso(this, "Gere a etiqueta primeiro.");
            return;
        }
        try {
            new ImpressaoImagem(imagemAtual).imprimir("Etiqueta " + conteudo.getText());
        } catch (java.awt.print.PrinterException e) {
            Mensagens.aviso(this, "Não foi possível imprimir: " + e.getMessage());
        }
    }

    private JComponent montarEntrega() {
        PainelFormulario f = painelEntrega;
        f.adicionar("CEP da loja", cepLoja);
        f.adicionar("Localização", localizacaoLoja);
        f.adicionarPar("Taxa base (R$)", taxaBase, "Valor por km (R$)", valorKm);
        JButton salvar = Componentes.botaoPrimario("Salvar configuração");
        salvar.addActionListener(e -> salvarEntrega());
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.add(f, BorderLayout.NORTH);
        p.add(Componentes.rotulo("<html>Taxa = taxa base + valor por km × distância em linha reta (Haversine)."
                + " A localização da loja e a dos clientes vêm do CEP (precisão de quarteirão).</html>",
                11, Tema.TEXTO_2, false), BorderLayout.CENTER);
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        botoes.setOpaque(false);
        botoes.add(salvar);
        p.add(botoes, BorderLayout.SOUTH);
        return p;
    }

    private void salvarEntrega() {
        try {
            painelEntrega.limparErros();
            ConfiguracaoEntrega cfg = new ConfiguracaoEntrega();
            String cep = Validacoes.digitos(cepLoja.getText());
            cfg.setCepLoja(cep);
            cfg.setTaxaBase(taxaBase.getValor());
            cfg.setValorPorKm(valorKm.getValor());
            // Mesmas regras que o serviço aplicará; com erro, mostra ao lado do campo e não grava.
            List<String> erros = painelEntrega.mostrarErros(cfg.validar());
            if (painelEntrega.temErros() || !erros.isEmpty()) {
                if (!erros.isEmpty()) {
                    Mensagens.erro(this, new ValidacaoException(erros));
                }
                return;
            }
            boolean mesmoCep = entregaAtual.isLocalizacaoDefinida()
                    && cep.equals(Validacoes.digitos(entregaAtual.getCepLoja()));
            Tarefa.executar(this, () -> {
                if (mesmoCep) {
                    cfg.setLatitudeLoja(entregaAtual.getLatitudeLoja());
                    cfg.setLongitudeLoja(entregaAtual.getLongitudeLoja());
                } else if (!cep.isEmpty()) {
                    CoordenadasCep.Coordenadas c = coordenadasCep.buscar(cep).orElseThrow(() -> new RegraNegocioException(
                            "Não foi possível obter a localização do CEP " + cfg.getCepLoja() + ".\n"
                            + "Confira o CEP (use o CEP da rua, não o geral da cidade) e a conexão com a internet."));
                    cfg.setLatitudeLoja(c.latitude());
                    cfg.setLongitudeLoja(c.longitude());
                }
                servicos.entrega().salvarConfiguracao(cfg);
                return cfg;
            }, salva -> {
                entregaAtual = salva;
                mostrarLocalizacaoLoja();
                Mensagens.sucesso(this, "Configuração de entrega salva para todos os computadores.");
            });
        } catch (RuntimeException e) {
            Mensagens.erro(this, e);
        }
    }

    private void mostrarLocalizacaoLoja() {
        localizacaoLoja.setText(entregaAtual.isLocalizacaoDefinida()
                ? "Obtida pelo CEP (" + entregaAtual.getLatitudeLoja().toPlainString() + ", "
                        + entregaAtual.getLongitudeLoja().toPlainString() + ")."
                : "Não definida: informe o CEP da loja e salve.");
    }

    private JComponent montarConexao() {
        ConfiguracaoBanco cfg = conexoes.getConfiguracao();
        PainelFormulario f = new PainelFormulario();
        f.adicionar("Servidor", Componentes.rotulo(cfg.getHost() + ":" + cfg.getPorta(), 13, Tema.TEXTO, true));
        f.adicionar("Banco", Componentes.rotulo(cfg.getBanco(), 13, Tema.TEXTO, false));
        f.adicionar("Usuário", Componentes.rotulo(cfg.getUsuario(), 13, Tema.TEXTO, false));
        f.adicionar("Configuração", Componentes.rotulo("<html>" + cfg.getOrigem() + "</html>", 11, Tema.TEXTO_2, false));
        JButton testar = Componentes.botao("Testar conexão");
        testar.addActionListener(e -> Tarefa.executar(this, () -> {
            long inicio = System.nanoTime();
            conexoes.testar();
            return (System.nanoTime() - inicio) / 1_000_000;
        }, ms -> Mensagens.sucesso(this, "Servidor respondeu em " + ms + " ms.")));
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.add(f, BorderLayout.NORTH);
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        botoes.setOpaque(false);
        botoes.add(testar);
        p.add(botoes, BorderLayout.SOUTH);
        return p;
    }

    @Override
    public void atualizar() {
        record Dados(List<Produto> produtos, ConfiguracaoEntrega entrega) {
        }
        Tarefa.executar(this, () -> new Dados(servicos.produtos().listar("", false),
                servicos.entrega().carregarConfiguracao()), d -> {
            Object selecionado = produtos.getSelectedItem();
            produtos.removeAllItems();
            produtos.addItem(null);
            d.produtos().forEach(produtos::addItem);
            produtos.setSelectedItem(selecionado);
            ConfiguracaoEntrega c = d.entrega();
            entregaAtual = c;
            cepLoja.setText(c.getCepLoja());
            mostrarLocalizacaoLoja();
            taxaBase.setValor(c.getTaxaBase());
            valorKm.setValor(c.getValorPorKm());
        });
    }
}
