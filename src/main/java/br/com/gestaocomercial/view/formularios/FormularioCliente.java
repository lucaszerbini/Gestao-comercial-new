package br.com.gestaocomercial.view.formularios;

import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.integracao.cep.CoordenadasCep;
import br.com.gestaocomercial.integracao.cep.ViaCepClient;
import br.com.gestaocomercial.model.Cliente;
import br.com.gestaocomercial.model.Endereco;
import br.com.gestaocomercial.service.ClienteService;
import br.com.gestaocomercial.util.Formatos;
import br.com.gestaocomercial.util.Validacoes;
import br.com.gestaocomercial.view.componentes.Componentes;
import br.com.gestaocomercial.view.componentes.Mascara;
import br.com.gestaocomercial.view.componentes.Mensagens;
import br.com.gestaocomercial.view.componentes.Tarefa;
import br.com.gestaocomercial.view.componentes.Tema;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * Cadastro e edição de cliente, com preenchimento do endereço pelo CEP (ViaCEP).
 * A localização usada na taxa de entrega também vem do CEP ({@link CoordenadasCep}):
 * é obtida em "Buscar CEP" e, se o CEP mudar ou ainda não tiver sido consultado, ao salvar.
 *
 * @serial exclude
 */
public class FormularioCliente extends FormularioBase<Cliente> {

    private final ClienteService servico;
    private final Cliente cliente;
    private final ViaCepClient viaCep = new ViaCepClient();
    private final CoordenadasCep coordenadasCep = new CoordenadasCep();

    private final JTextField nome = Componentes.campo(28, null);
    private final JTextField telefone = Componentes.campo(Mascara.TELEFONE);
    private final JTextField email = Componentes.campo(20, "opcional");
    private final JTextField documento = Componentes.campo(Mascara.CPF_CNPJ);
    private final JTextField cep = Componentes.campo(Mascara.CEP);
    private final JTextField logradouro = Componentes.campo(28, null);
    private final JTextField numero = Componentes.campo(6, null);
    private final JTextField complemento = Componentes.campo(12, "opcional");
    private final JTextField bairro = Componentes.campo(16, null);
    private final JTextField cidade = Componentes.campo(16, null);
    private final JTextField uf = Componentes.campo(3, "SP");
    private final JLabel localizacao = Componentes.rotulo(" ", 12, Tema.TEXTO_2, false);

    /** Coordenadas obtidas pelo CEP e o CEP (só dígitos) a que pertencem. */
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String cepDasCoordenadas = "";

    /**
     * Monta o formulário com os campos preenchidos.
     *
     * @param servico   serviço de clientes
     * @param existente cliente a editar, ou {@code null} para novo
     */
    public FormularioCliente(ClienteService servico, Cliente existente) {
        this.servico = servico;
        this.cliente = existente != null ? existente : new Cliente();

        JButton buscarCep = Componentes.botao("Buscar CEP");
        buscarCep.addActionListener(e -> consultarCep());
        JPanel linhaCep = new JPanel(new BorderLayout(8, 0));
        linhaCep.setOpaque(false);
        linhaCep.add(cep, BorderLayout.CENTER);
        linhaCep.add(buscarCep, BorderLayout.EAST);

        form.adicionarSecao("Dados do cliente");
        form.adicionar("Nome *", nome);
        form.adicionarPar("Telefone *", telefone, "E-mail", email);
        form.adicionar("CPF/CNPJ", documento);
        form.adicionarSecao("Endereço de entrega");
        form.adicionar("CEP *", linhaCep);
        form.adicionar("Logradouro *", logradouro);
        form.adicionarPar("Número *", numero, "Complemento", complemento);
        form.adicionarPar("Bairro *", bairro, "Cidade *", cidade);
        form.adicionar("UF *", uf);
        form.adicionar("Localização", localizacao);
        cep.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { mostrarLocalizacao(); }
            @Override public void removeUpdate(DocumentEvent e) { mostrarLocalizacao(); }
            @Override public void changedUpdate(DocumentEvent e) { mostrarLocalizacao(); }
        });
        preencher();
    }

    private void preencher() {
        Endereco e = cliente.getEndereco();
        nome.setText(cliente.getNome());
        telefone.setText(cliente.getTelefone());
        email.setText(cliente.getEmail());
        documento.setText(cliente.getDocumento());
        cep.setText(e.getCep());
        logradouro.setText(e.getLogradouro());
        numero.setText(e.getNumero());
        complemento.setText(e.getComplemento());
        bairro.setText(e.getBairro());
        cidade.setText(e.getCidade());
        uf.setText(e.getEstado());
        definirCoordenadas(e.getLatitude(), e.getLongitude(), e.getCep());
    }

    private void definirCoordenadas(BigDecimal lat, BigDecimal lng, String doCep) {
        latitude = lat;
        longitude = lng;
        cepDasCoordenadas = lat == null ? "" : Validacoes.digitos(doCep);
        mostrarLocalizacao();
    }

    private boolean coordenadasValemParaOCep() {
        return latitude != null && cepDasCoordenadas.equals(Validacoes.digitos(cep.getText()));
    }

    private void mostrarLocalizacao() {
        if (coordenadasValemParaOCep()) {
            localizacao.setText("Obtida pelo CEP: a taxa de entrega pode ser calculada pela distância.");
        } else if (Validacoes.digitos(cep.getText()).length() == 8) {
            localizacao.setText("<html>Será buscada pelo CEP ao salvar. CEP geral de cidade não tem localização;"
                    + " nesse caso, digite a taxa no pedido.</html>");
        } else {
            localizacao.setText("Informe o CEP.");
        }
    }

    private void consultarCep() {
        String valor = cep.getText();
        record Consulta(Optional<Endereco> endereco, Optional<CoordenadasCep.Coordenadas> coordenadas) {
        }
        Tarefa.executar(this, () -> {
            Optional<Endereco> endereco = viaCep.buscar(valor);
            return new Consulta(endereco, endereco.isPresent() ? coordenadasCep.buscar(valor) : Optional.empty());
        }, resultado -> {
            if (resultado.endereco().isEmpty()) {
                Mensagens.aviso(this, "CEP não encontrado.");
                return;
            }
            Endereco e = resultado.endereco().get();
            cep.setText(e.getCep());
            logradouro.setText(e.getLogradouro());
            bairro.setText(e.getBairro());
            cidade.setText(e.getCidade());
            uf.setText(e.getEstado());
            if (Formatos.vazio(complemento.getText())) {
                complemento.setText(e.getComplemento());
            }
            resultado.coordenadas().ifPresentOrElse(
                    c -> definirCoordenadas(c.latitude(), c.longitude(), e.getCep()),
                    () -> {
                        definirCoordenadas(null, null, null);
                        localizacao.setText("<html>Este CEP não tem localização (CEP geral de cidade?)."
                                + " A taxa de entrega deste cliente será digitada no pedido.</html>");
                    });
            numero.requestFocusInWindow();
        });
    }

    @Override
    protected Cliente coletar() {
        cliente.setNome(nome.getText());
        cliente.setTelefone(telefone.getText());
        cliente.setEmail(email.getText());
        cliente.setDocumento(documento.getText());
        Endereco e = cliente.getEndereco();
        e.setCep(cep.getText());
        e.setLogradouro(logradouro.getText());
        e.setNumero(numero.getText());
        e.setComplemento(complemento.getText());
        e.setBairro(bairro.getText());
        e.setCidade(cidade.getText());
        e.setEstado(uf.getText());
        // Coordenadas de outro CEP não valem: gravar() busca as do CEP atual.
        boolean valem = coordenadasValemParaOCep();
        e.setLatitude(valem ? latitude : null);
        e.setLongitude(valem ? longitude : null);
        return cliente;
    }

    @Override
    protected Cliente gravar(Cliente objeto) {
        if (objeto == null) {
            throw new RegraNegocioException("Nada para gravar.");
        }
        Endereco e = objeto.getEndereco();
        if (e.getLatitude() == null) {
            // Roda em segundo plano (FormularioBase); sem internet, grava sem localização.
            coordenadasCep.buscar(e.getCep()).ifPresent(c -> {
                e.setLatitude(c.latitude());
                e.setLongitude(c.longitude());
            });
        }
        return servico.salvar(objeto);
    }
}
