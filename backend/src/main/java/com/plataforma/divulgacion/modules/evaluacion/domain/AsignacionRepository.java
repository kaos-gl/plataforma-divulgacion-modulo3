package com.plataforma.divulgacion.modules.evaluacion.domain;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AsignacionRepository extends JpaRepository<Asignacion, Long> {

    long countByProyectoIdAndEstadoIn(Long proyectoId, Collection<EstadoAsignacion> estados);

    long countByEvaluadorIdAndEstadoIn(Long evaluadorId, Collection<EstadoAsignacion> estados);

    boolean existsByProyectoIdAndEvaluadorIdAndEstadoIn(Long proyectoId, Long evaluadorId, Collection<EstadoAsignacion> estados);

    List<Asignacion> findByProyectoIdAndEstadoIn(Long proyectoId, Collection<EstadoAsignacion> estados);

    Optional<Asignacion> findByProyectoIdAndEvaluadorIdAndEstado(Long proyectoId, Long evaluadorId, EstadoAsignacion estado);

    /** Bloqueo pesimista: evita que dos organizadores retiren/reasignen la misma asignación a la vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Asignacion a where a.id = :id")
    Optional<Asignacion> buscarParaActualizar(@Param("id") Long id);
}
