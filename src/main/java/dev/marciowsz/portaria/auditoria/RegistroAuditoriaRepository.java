package dev.marciowsz.portaria.auditoria;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoria, Long> {

    List<RegistroAuditoria> findByEntidadeAndEntidadeIdOrderByEmAscIdAsc(RegistroAuditoria.Entidade entidade, Long entidadeId);
}
