package com.plataforma.divulgacion.modules.evaluacion.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvaluadorRepository extends JpaRepository<Evaluador, Long> {
    Optional<Evaluador> findByUsuarioId(Long usuarioId);
}
