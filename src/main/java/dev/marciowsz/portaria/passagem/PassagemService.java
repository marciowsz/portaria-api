package dev.marciowsz.portaria.passagem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import dev.marciowsz.portaria.auditoria.AuditoriaService;
import dev.marciowsz.portaria.auditoria.RegistroAuditoria;
import dev.marciowsz.portaria.auditoria.RegistroAuditoria.Entidade;
import dev.marciowsz.portaria.comum.NaoEncontradoException;
import dev.marciowsz.portaria.comum.Placa;
import dev.marciowsz.portaria.comum.RequisicaoInvalidaException;
import dev.marciowsz.portaria.passagem.PassagemDtos.EventoPlaca;
import dev.marciowsz.portaria.veiculo.VeiculoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PassagemService {

    /** {@code nova} é falso quando o evento já tinha sido recebido antes (reenvio da câmera). */
    public record Recebimento(Passagem passagem, boolean nova) {}

    private final PassagemRepository repositorio;
    private final VeiculoService veiculos;
    private final AuditoriaService auditoria;
    private final RegraDeDecisao regra;
    private final Clock relogio;

    PassagemService(PassagemRepository repositorio, VeiculoService veiculos, AuditoriaService auditoria,
                    RegraDeDecisao regra, Clock relogio) {
        this.repositorio = repositorio;
        this.veiculos = veiculos;
        this.auditoria = auditoria;
        this.regra = regra;
        this.relogio = relogio;
    }

    @Transactional
    public Recebimento receber(EventoPlaca evento) {
        String camera = evento.cameraOuPadrao();
        String placa = Placa.normalizar(evento.placa());
        if (placa.isEmpty()) {
            throw new RequisicaoInvalidaException("A placa lida não tem letras nem números: " + evento.placa());
        }

        Optional<Passagem> existente = buscarEvento(evento);
        if (existente.isPresent()) {
            return new Recebimento(existente.get(), false);
        }

        StatusPipeline status = StatusPipeline.de(evento.status());
        // 3 casas, sempre para baixo: 0,6999 é gravado e julgado como 0,699, nunca arredondado para 0,700
        BigDecimal confianca = evento.confianca().setScale(3, RoundingMode.DOWN);
        RegraDeDecisao.Resultado resultado = regra.avaliar(placa, confianca, status, veiculos.porPlaca(placa));
        Passagem p = repositorio.saveAndFlush(new Passagem(camera, placa, Placa.valida(placa) ? placa : null,
                confianca, horario(evento), status, evento.caminhoFrame(), evento.caminhoRecorte(),
                resultado, relogio.instant()));

        auditoria.registrar(Entidade.PASSAGEM, p.getId(), "DECISAO_AUTOMATICA",
                resultado.decisao() + ": " + resultado.motivo(), "camera:" + camera);
        return new Recebimento(p, true);
    }

    /** Procura o mesmo evento (câmera + placa lida + horário). Usada também após um conflito de inserção. */
    @Transactional(readOnly = true)
    public Optional<Passagem> buscarEvento(EventoPlaca evento) {
        return repositorio.findByCameraAndPlacaLidaAndHorario(
                evento.cameraOuPadrao(), Placa.normalizar(evento.placa()), horario(evento));
    }

    /**
     * O banco guarda o horário com precisão de microssegundos. Sem truncar, um evento com nanossegundos
     * seria gravado arredondado e o reenvio não o encontraria (quebrando a idempotência).
     */
    private static OffsetDateTime horario(EventoPlaca evento) {
        return evento.horario().truncatedTo(ChronoUnit.MICROS);
    }

    @Transactional(readOnly = true)
    public Passagem buscar(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Passagem " + id + " não encontrada."));
    }

    @Transactional(readOnly = true)
    public Page<Passagem> pesquisar(String placa, Decisao decisao, Boolean pendente, Pageable pageable) {
        Specification<Passagem> filtro = Specification.unrestricted();
        if (placa != null && !placa.isBlank()) {
            String p = Placa.normalizar(placa);
            filtro = filtro.and((r, q, cb) -> cb.or(cb.equal(r.get("placaFinal"), p), cb.equal(r.get("placaLida"), p)));
        }
        if (decisao != null) {
            filtro = filtro.and((r, q, cb) -> cb.equal(r.get("decisao"), decisao));
        }
        if (pendente != null) {
            filtro = filtro.and((r, q, cb) -> cb.equal(r.get("pendente"), pendente));
        }
        return repositorio.findAll(filtro, pageable);
    }

    @Transactional(readOnly = true)
    public List<RegistroAuditoria> historico(Long id) {
        buscar(id);
        return auditoria.historico(Entidade.PASSAGEM, id);
    }
}
