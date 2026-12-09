package com.plataforma.divulgacion.shared.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Registro append-only (la BD impide UPDATE/DELETE/TRUNCATE). */
@Entity
@Table(name = "auditoria_logs")
public class AuditoriaLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "actor_id")
    private Long actorId;

    @Column(nullable = false, length = 60)
    private String accion;

    @Column(nullable = false, length = 60)
    private String recurso;

    @Column(name = "recurso_id", length = 60)
    private String recursoId;

    @Column(columnDefinition = "text")
    private String detalle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Resultado resultado;

    @Column(name = "ip_origen", length = 45)
    private String ipOrigen;

    @Column(name = "\"timestamp\"", nullable = false)
    private Instant timestamp = Instant.now();

    protected AuditoriaLog() {}

    public AuditoriaLog(Long actorId, String accion, String recurso, String recursoId, String detalle,
                        Resultado resultado, String ipOrigen) {
        this.actorId = actorId;
        this.accion = accion;
        this.recurso = recurso;
        this.recursoId = recursoId;
        this.detalle = detalle;
        this.resultado = resultado;
        this.ipOrigen = ipOrigen;
    }
}
