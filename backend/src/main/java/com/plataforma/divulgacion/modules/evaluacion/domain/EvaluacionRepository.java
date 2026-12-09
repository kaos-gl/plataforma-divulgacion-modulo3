package com.plataforma.divulgacion.modules.evaluacion.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvaluacionRepository extends JpaRepository<Evaluacion, Long> {
    Optional<Evaluacion> findByAsignacionId(Long asignacionId);
    boolean existsByAsignacionIdAndEstado(Long asignacionId, EstadoEvaluacion estado);
}
