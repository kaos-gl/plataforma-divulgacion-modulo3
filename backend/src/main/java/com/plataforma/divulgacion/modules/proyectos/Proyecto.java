package com.plataforma.divulgacion.modules.proyectos;

import jakarta.persistence.*;

/** Proyecto (Módulo 2). Para el Módulo 3 es de solo lectura. */
@Entity
@Table(name = "proyectos")
public class Proyecto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20, updatable = false)
    private String clave;

    @Column(nullable = false, length = 250, updatable = false)
    private String titulo;

    @Column(columnDefinition = "text", updatable = false)
    private String resumen;

    @Column(nullable = false, length = 20, updatable = false)
    private String categoria;

    @Column(nullable = false, length = 2, updatable = false)
    private String area;

    @Column(name = "institucion_id", nullable = false, updatable = false)
    private Long institucionId;

    @Column(nullable = false, length = 20, updatable = false)
    private String estado;

    protected Proyecto() {}

    public Long getId() { return id; }
    public String getClave() { return clave; }
    public String getTitulo() { return titulo; }
    public String getResumen() { return resumen; }
    public String getCategoria() { return categoria; }
    public String getArea() { return area; }
    public Long getInstitucionId() { return institucionId; }
    public String getEstado() { return estado; }
}
