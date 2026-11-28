package dev.marciowsz.portaria.auditoria;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditoriaService {

    private final RegistroAuditoriaRepository repositorio;
    private final Clock relogio;

    AuditoriaService(RegistroAuditoriaRepository repositorio, Clock relogio) {
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    /** Grava na mesma transação da operação: se ela falhar, o registro também não fica. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(RegistroAuditoria.Entidade entidade, Long id, String acao, String detalhe, String usuario) {
        repositorio.save(new RegistroAuditoria(entidade, id, acao, detalhe, usuario, relogio.instant()));
    }

    @Transactional(readOnly = true)
    public List<RegistroAuditoria> historico(RegistroAuditoria.Entidade entidade, Long id) {
        return repositorio.findByEntidadeAndEntidadeIdOrderByEmAscIdAsc(entidade, id);
    }
}
