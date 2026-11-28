package dev.marciowsz.portaria.seguranca;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OperadorRepository extends JpaRepository<Operador, Long> {

    Optional<Operador> findByUsuario(String usuario);
}
