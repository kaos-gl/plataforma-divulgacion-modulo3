package com.plataforma.divulgacion.modules.evaluacion.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "asignaciones")
public class Asignacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "proyecto_id", nullable = false, updatable = false)
    private Long proyectoId;

    @Column(name = "evaluador_id", nullable = false, updatable = false)
    private Long evaluadorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoAsignacion estado;

    @Column(name = "motivo_reasignacion", columnDefinition = "text")
    private String motivoReasignacion;

    @Column(name = "fecha_asignacion", nullable = false, updatable = false)
    private Instant fechaAsignacion = Instant.now();

    @Column(name = "fecha_notificacion")
    private Instant fechaNotificacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private Instant fechaActualizacion = Instant.now();

    @Column(name = "asignado_por", updatable = false)
    private Long asignadoPor;

    @Column(name = "reemplaza_a", updatable = false)
    private Long reemplazaA;

    protected Asignacion() {}

    public Asignacion(Long proyectoId, Long evaluadorId, EstadoAsignacion estado, Long asignadoPor, Long reemplazaA,
                      Instant fechaNotificacion) {
        this.proyectoId = proyectoId;
        this.evaluadorId = evaluadorId;
        this.estado = estado;
        this.asignadoPor = asignadoPor;
        this.reemplazaA = reemplazaA;
        this.fechaNotificacion = fechaNotificacion;
    }

    public Long getId() { return id; }
    public Long getProyectoId() { return proyectoId; }
    public Long getEvaluadorId() { return evaluadorId; }
    public EstadoAsignacion getEstado() { return estado; }
    public void setEstado(EstadoAsignacion estado) { this.estado = estado; }
    public String getMotivoReasignacion() { return motivoReasignacion; }
    public void setMotivoReasignacion(String motivoReasignacion) { this.motivoReasignacion = motivoReasignacion; }
    public Instant getFechaNotificacion() { return fechaNotificacion; }
    public void setFechaNotificacion(Instant fechaNotificacion) { this.fechaNotificacion = fechaNotificacion; }
}
