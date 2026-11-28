package dev.marciowsz.portaria.conferencia;

import java.time.Clock;
import java.util.Optional;

import dev.marciowsz.portaria.auditoria.AuditoriaService;
import dev.marciowsz.portaria.auditoria.RegistroAuditoria.Entidade;
import dev.marciowsz.portaria.comum.ConflitoException;
import dev.marciowsz.portaria.comum.Placa;
import dev.marciowsz.portaria.comum.RequisicaoInvalidaException;
import dev.marciowsz.portaria.passagem.Decisao;
import dev.marciowsz.portaria.passagem.Passagem;
import dev.marciowsz.portaria.passagem.PassagemRepository;
import dev.marciowsz.portaria.passagem.PassagemService;
import dev.marciowsz.portaria.passagem.RegraDeDecisao;
import dev.marciowsz.portaria.veiculo.Veiculo;
import dev.marciowsz.portaria.veiculo.VeiculoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A fila de passagens que esperam um operador: aprovar, corrigir a placa ou negar. */
@Service
@Transactional
public class ConferenciaService {

    private final PassagemRepository passagens;
    private final PassagemService passagemService;
    private final VeiculoService veiculos;
    private final AuditoriaService auditoria;
    private final RegraDeDecisao regra;
    private final Clock relogio;

    ConferenciaService(PassagemRepository passagens, PassagemService passagemService, VeiculoService veiculos,
                       AuditoriaService auditoria, RegraDeDecisao regra, Clock relogio) {
        this.passagens = passagens;
        this.passagemService = passagemService;
        this.veiculos = veiculos;
        this.auditoria = auditoria;
        this.regra = regra;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<Passagem> pendentes(Pageable pageable) {
        return passagens.findByPendenteTrue(pageable);
    }

    /** O operador confirma que o veículo pode entrar (ex.: visitante não cadastrado). */
    public Passagem aprovar(Long id, String observacao, String operador) {
        Passagem p = pendente(id);
        Optional<Veiculo> v = Optional.ofNullable(p.getPlacaFinal()).flatMap(veiculos::porPlaca);
        if (v.isPresent() && v.get().bloqueado()) {
            throw new ConflitoException("O veículo " + v.get().getPlaca()
                    + " está bloqueado. Desbloqueie o cadastro antes de liberar.");
        }
        String motivo = textoOuPadrao(observacao, "Liberado na conferência.");
        p.resolver(Decisao.LIBERADO, motivo, operador, relogio.instant());
        auditoria.registrar(Entidade.PASSAGEM, id, "CONFERENCIA_APROVADA", motivo, operador);
        return p;
    }

    /** O operador lê a placa no recorte e corrige; a decisão passa a seguir o cadastro. */
    public Passagem corrigir(Long id, String placaInformada, String operador) {
        Passagem p = pendente(id);
        String placa = Placa.normalizar(placaInformada);
        if (!Placa.valida(placa)) {
            throw new RequisicaoInvalidaException("Placa fora do padrão brasileiro: " + placaInformada);
        }
        String anterior = p.getPlacaFinal() != null ? p.getPlacaFinal() : p.getPlacaLida();
        RegraDeDecisao.Resultado resultado = regra.decidirPeloCadastro(veiculos.porPlaca(placa));
        p.corrigirPlaca(placa, resultado, operador, relogio.instant());
        auditoria.registrar(Entidade.PASSAGEM, id, "PLACA_CORRIGIDA",
                anterior + " -> " + placa + ". " + resultado.decisao() + ": " + resultado.motivo(), operador);
        return p;
    }

    public Passagem negar(Long id, String motivo, String operador) {
        Passagem p = pendente(id);
        p.resolver(Decisao.NEGADO, motivo.trim(), operador, relogio.instant());
        auditoria.registrar(Entidade.PASSAGEM, id, "CONFERENCIA_NEGADA", motivo, operador);
        return p;
    }

    private Passagem pendente(Long id) {
        Passagem p = passagemService.buscar(id);
        if (!p.isPendente()) {
            throw new ConflitoException("A passagem " + id + " já foi resolvida como " + p.getDecisao() + ".");
        }
        return p;
    }

    private static String textoOuPadrao(String texto, String padrao) {
        return texto == null || texto.isBlank() ? padrao : texto.trim();
    }
}
