package com.plataforma.divulgacion.modules.evaluacion.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class EvaluacionDtos {
    private EvaluacionDtos() {}

    // ---------- Organizador / Admin ----------
    public record SeguimientoItem(Long proyectoId, String clave, String titulo, String categoria, String area,
                                  String institucion, int evaluadoresAsignados, int evaluadoresNotificados,
                                  boolean asignacionCompleta, int evaluacionesEnviadas, String semaforo,
                                  BigDecimal promedioGeneral) {}

    public record CandidatoDto(Long evaluadorId, String nombre, String institucion, List<String> categorias,
                               List<String> areas, boolean disponible, int cargaActual, int cargaMaxima,
                               boolean afinCategoria, boolean afinArea, boolean conflictoInstitucional,
                               boolean yaAsignado, boolean seleccionable, List<String> motivosBloqueo) {}

    public record AsignacionItem(Long id, Long evaluadorId, String evaluadorNombre, String evaluadorInstitucion,
                                 String estado, String evaluacionEstado, Instant fechaAsignacion,
                                 Instant fechaNotificacion, String motivoReasignacion, Long reemplazaA,
                                 boolean activa, boolean modificable) {}

    public record ProyectoAsignacionDetalle(SeguimientoItem proyecto, String resumen, List<AsignacionItem> asignaciones) {}

    public record CrearAsignacionRequest(
            @NotNull(message = "Selecciona un proyecto.") Long proyectoId,
            @NotNull(message = "Selecciona un evaluador.") Long evaluadorId) {}

    public record RetirarRequest(
            @Size(max = 1000, message = "El motivo no puede exceder 1000 caracteres.") String motivo) {}

    public record ReasignarRequest(
            @NotNull(message = "Selecciona al nuevo evaluador.") Long nuevoEvaluadorId,
            @Size(max = 1000, message = "El motivo no puede exceder 1000 caracteres.") String motivo) {}

    // ---------- Exportación al Módulo 4 ----------
    /**
     * Resultado final de un proyecto con sus 3 evaluaciones ENVIADAS. No incluye la identidad de los evaluadores:
     * el Módulo 4 solo necesita el promedio final y las calificaciones individuales.
     */
    public record ResultadoFinalizadoDto(Long proyectoId, String clave, String titulo, String categoria, String area,
                                         String institucion, int cantidadEvaluacionesEnviadas,
                                         BigDecimal promedioFinal, List<BigDecimal> calificacionesIndividuales,
                                         Instant fechaUltimoEnvio) {}

    // ---------- Evaluador ----------
    public record EvaluacionRequest(
            @DecimalMin(value = "0", message = "La calificación debe estar entre 0 y 100.")
            @DecimalMax(value = "100", message = "La calificación debe estar entre 0 y 100.")
            @Digits(integer = 3, fraction = 2, message = "La calificación admite hasta 2 decimales.")
            BigDecimal calificacionPromedio,
            @Size(max = 5000, message = "Las observaciones no pueden exceder 5000 caracteres.") String observaciones,
            @Size(max = 5000, message = "Las recomendaciones no pueden exceder 5000 caracteres.") String recomendaciones) {}

    public record MiProyectoItem(Long proyectoId, Long asignacionId, String clave, String titulo, String categoria,
                                 String area, Instant fechaNotificacion, Long evaluacionId, String evaluacionEstado,
                                 BigDecimal calificacionPromedio, Instant fechaActualizacion, Instant fechaEnvio) {}

    /** Únicos datos del proyecto visibles para el evaluador (sin institución ni autores: evaluación imparcial). */
    public record ProyectoAutorizado(Long id, String clave, String titulo, String categoria, String area, String resumen) {}

    public record EvaluacionDto(Long id, String estado, BigDecimal calificacionPromedio, String observaciones,
                                String recomendaciones, Instant fechaCreacion, Instant fechaActualizacion,
                                Instant fechaEnvio) {}

    public record MiProyectoDetalle(Long asignacionId, ProyectoAutorizado proyecto, EvaluacionDto evaluacion,
                                    boolean editable) {}
}
