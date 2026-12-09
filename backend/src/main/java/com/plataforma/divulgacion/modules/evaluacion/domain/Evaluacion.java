package com.plataforma.divulgacion.modules.evaluacion.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "evaluaciones")
public class Evaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asignacion_id", nullable = false, updatable = false)
    private Long asignacionId;

    @Column(name = "calificacion_promedio", precision = 5, scale = 2)
    private BigDecimal calificacionPromedio;

    @Column(columnDefinition = "text")
    private String observaciones;

    @Column(columnDefinition = "text")
    private String recomendaciones;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoEvaluacion estado = EstadoEvaluacion.BORRADOR;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private Instant fechaCreacion = Instant.now();

    @Column(name = "fecha_actualizacion", nullable = false)
    private Instant fechaActualizacion = Instant.now();

    @Column(name = "fecha_envio")
    private Instant fechaEnvio;

    protected Evaluacion() {}

    public Evaluacion(Long asignacionId) { this.asignacionId = asignacionId; }

    public Long getId() { return id; }
    public Long getAsignacionId() { return asignacionId; }
    public BigDecimal getCalificacionPromedio() { return calificacionPromedio; }
    public void setCalificacionPromedio(BigDecimal calificacionPromedio) { this.calificacionPromedio = calificacionPromedio; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public String getRecomendaciones() { return recomendaciones; }
    public void setRecomendaciones(String recomendaciones) { this.recomendaciones = recomendaciones; }
    public EstadoEvaluacion getEstado() { return estado; }
    public void setEstado(EstadoEvaluacion estado) { this.estado = estado; }
    public Instant getFechaCreacion() { return fechaCreacion; }
    public Instant getFechaActualizacion() { return fechaActualizacion; }
    public Instant getFechaEnvio() { return fechaEnvio; }
}
