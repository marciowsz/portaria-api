package dev.marciowsz.portaria.passagem;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PassagemRepository extends JpaRepository<Passagem, Long>, JpaSpecificationExecutor<Passagem> {

    Optional<Passagem> findByCameraAndPlacaLidaAndHorario(String camera, String placaLida, OffsetDateTime horario);

    Page<Passagem> findByPendenteTrue(Pageable pageable);
}
