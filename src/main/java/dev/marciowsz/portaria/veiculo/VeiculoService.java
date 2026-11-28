package dev.marciowsz.portaria.veiculo;

import java.time.Clock;
import java.util.Optional;

import dev.marciowsz.portaria.auditoria.AuditoriaService;
import dev.marciowsz.portaria.auditoria.RegistroAuditoria.Entidade;
import dev.marciowsz.portaria.comum.ConflitoException;
import dev.marciowsz.portaria.comum.NaoEncontradoException;
import dev.marciowsz.portaria.comum.Placa;
import dev.marciowsz.portaria.comum.RequisicaoInvalidaException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class VeiculoService {

    private final VeiculoRepository repositorio;
    private final AuditoriaService auditoria;
    private final Clock relogio;

    VeiculoService(VeiculoRepository repositorio, AuditoriaService auditoria, Clock relogio) {
        this.repositorio = repositorio;
        this.auditoria = auditoria;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Optional<Veiculo> porPlaca(String placa) {
        return repositorio.findByPlaca(Placa.normalizar(placa));
    }

    @Transactional(readOnly = true)
    public Veiculo buscar(String placa) {
        return porPlaca(placa).orElseThrow(() -> new NaoEncontradoException("Veículo " + placa + " não cadastrado."));
    }

    @Transactional(readOnly = true)
    public Page<Veiculo> listar(Situacao situacao, Pageable pageable) {
        return situacao == null ? repositorio.findAll(pageable) : repositorio.findBySituacao(situacao, pageable);
    }

    public Veiculo cadastrar(String placaInformada, String descricao, String usuario) {
        String placa = Placa.normalizar(placaInformada);
        if (!Placa.valida(placa)) {
            throw new RequisicaoInvalidaException("Placa fora do padrão brasileiro: " + placaInformada);
        }
        if (repositorio.existsByPlaca(placa)) {
            throw new ConflitoException("A placa " + placa + " já está cadastrada.");
        }
        Veiculo v = repositorio.save(new Veiculo(placa, descricao.trim(), relogio.instant()));
        auditoria.registrar(Entidade.VEICULO, v.getId(), "CADASTRADO", descricao, usuario);
        return v;
    }

    public Veiculo alterar(String placa, String descricao, String usuario) {
        Veiculo v = buscar(placa);
        v.alterarDescricao(descricao.trim(), relogio.instant());
        auditoria.registrar(Entidade.VEICULO, v.getId(), "ALTERADO", descricao, usuario);
        return v;
    }

    public Veiculo bloquear(String placa, String motivo, String usuario) {
        Veiculo v = buscar(placa);
        if (v.bloqueado()) {
            throw new ConflitoException("O veículo " + v.getPlaca() + " já está bloqueado.");
        }
        v.bloquear(motivo.trim(), relogio.instant());
        auditoria.registrar(Entidade.VEICULO, v.getId(), "BLOQUEADO", motivo, usuario);
        return v;
    }

    public Veiculo desbloquear(String placa, String usuario) {
        Veiculo v = buscar(placa);
        if (!v.bloqueado()) {
            throw new ConflitoException("O veículo " + v.getPlaca() + " não está bloqueado.");
        }
        v.desbloquear(relogio.instant());
        auditoria.registrar(Entidade.VEICULO, v.getId(), "DESBLOQUEADO", null, usuario);
        return v;
    }
}
