package br.com.gestaocomercial.service;

import br.com.gestaocomercial.config.ConexaoFactory;
import br.com.gestaocomercial.dao.FuncionarioDao;
import br.com.gestaocomercial.exception.RegistroNaoEncontradoException;
import br.com.gestaocomercial.exception.RegraNegocioException;
import br.com.gestaocomercial.exception.ValidacaoException;
import br.com.gestaocomercial.model.Funcionario;
import br.com.gestaocomercial.service.calculo.CalculadoraFolha;
import br.com.gestaocomercial.service.calculo.CalculadoraFolha.CalculoFerias;
import br.com.gestaocomercial.service.calculo.CalculadoraFolha.CalculoSalario;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Regras de funcionários: cadastro, demissão e cálculos de folha.
 */
public class FuncionarioService extends ServicoBase {

    private final FuncionarioDao dao = new FuncionarioDao();
    private final CalculadoraFolha folha;

    /**
     * Cria o serviço usando a fábrica de conexões informada.
     *
     * @param conexoes fábrica de conexões
     * @param folha    calculadora com as tabelas vigentes
     */
    public FuncionarioService(ConexaoFactory conexoes, CalculadoraFolha folha) {
        super(conexoes);
        this.folha = folha;
    }

    /**
     * Retorna funcionários encontrados.
     *
     * @param busca           nome, cargo ou CPF
     * @param incluirInativos incluir demitidos
     * @return funcionários encontrados
     */
    public List<Funcionario> listar(String busca, boolean incluirInativos) {
        return consultar(c -> dao.listar(c, busca, incluirInativos));
    }

    /**
     * Retorna funcionário.
     *
     * @param id funcionário
     * @return funcionário
     */
    public Funcionario buscar(long id) {
        return consultar(c -> dao.buscarPorId(c, id))
                .orElseThrow(() -> new RegistroNaoEncontradoException("Funcionário", id));
    }

    /**
     * Retorna funcionário gravado.
     *
     * @param f funcionário (novo ou existente)
     * @return funcionário gravado
     */
    public Funcionario salvar(Funcionario f) {
        f.validarOuLancar();
        return emTransacao(c -> {
            if (dao.cpfEmUso(c, f.getCpf(), f.getId())) {
                throw new RegraNegocioException("Já existe um funcionário com o CPF " + f.getCpf() + ".");
            }
            if (f.isNovo()) {
                return dao.inserir(c, f);
            }
            if (!dao.atualizar(c, f)) {
                throw new RegraNegocioException("Funcionário inexistente ou já demitido.");
            }
            return f;
        });
    }

    /**
     * Registra a demissão (inativa o cadastro com a data informada).
     *
     * @param id   funcionário
     * @param data data de demissão (não pode ser antes da admissão)
     */
    public void demitir(long id, LocalDate data) {
        if (data == null) {
            throw new ValidacaoException("Data de demissão: obrigatória.");
        }
        emTransacao(c -> {
            Funcionario f = dao.buscarPorId(c, id)
                    .orElseThrow(() -> new RegistroNaoEncontradoException("Funcionário", id));
            if (data.isBefore(f.getDataAdmissao())) {
                throw new RegraNegocioException("A demissão não pode ser anterior à admissão.");
            }
            if (!dao.demitir(c, id, data)) {
                throw new RegraNegocioException(f.getNome() + " já está demitido(a).");
            }
            return null;
        });
    }

    /**
     * Retorna demonstrativo de salário.
     *
     * @param id               funcionário
     * @param mes              mês de referência
     * @param outrosBeneficios benefícios tributáveis
     * @param outrosDescontos  outros descontos
     * @return demonstrativo de salário
     */
    public CalculoSalario calcularSalario(long id, YearMonth mes, BigDecimal outrosBeneficios, BigDecimal outrosDescontos) {
        return folha.calcularSalario(buscar(id), mes, outrosBeneficios, outrosDescontos);
    }

    /**
     * Retorna demonstrativo de férias.
     *
     * @param id    funcionário
     * @param dias  dias de férias
     * @param abono vender 10 dias
     * @return demonstrativo de férias
     */
    public CalculoFerias calcularFerias(long id, int dias, boolean abono) {
        return folha.calcularFerias(buscar(id), dias, abono, LocalDate.now());
    }
}
