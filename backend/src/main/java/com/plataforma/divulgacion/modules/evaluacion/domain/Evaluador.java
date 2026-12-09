package com.plataforma.divulgacion.modules.evaluacion.domain;

import jakarta.persistence.*;

/** Evaluador confirmado. Las preferencias (arreglos) se leen con SQL de consulta; aquí solo lo necesario para reglas. */
@Entity
@Table(name = "evaluadores")
public class Evaluador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false, updatable = false)
    private Long usuarioId;

    @Column(name = "institucion_id", nullable = false, updatable = false)
    private Long institucionId;

    @Column(nullable = false, updatable = false)
    private boolean disponible;

    @Column(nullable = false, updatable = false)
    private boolean confirmado;

    protected Evaluador() {}

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public Long getInstitucionId() { return institucionId; }
    public boolean isDisponible() { return disponible; }
    public boolean isConfirmado() { return confirmado; }
}
