package com.plataforma.divulgacion.modules.evaluacion.service;

import com.plataforma.divulgacion.modules.evaluacion.domain.Asignacion;
import com.plataforma.divulgacion.modules.evaluacion.domain.AsignacionRepository;
import com.plataforma.divulgacion.modules.evaluacion.domain.EstadoAsignacion;
import com.plataforma.divulgacion.modules.evaluacion.domain.EstadoEvaluacion;
import com.plataforma.divulgacion.modules.evaluacion.domain.Evaluacion;
import com.plataforma.divulgacion.modules.evaluacion.domain.EvaluacionRepository;
import com.plataforma.divulgacion.modules.evaluacion.domain.Evaluador;
import com.plataforma.divulgacion.modules.evaluacion.domain.EvaluadorRepository;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.EvaluacionDto;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.EvaluacionRequest;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.MiProyectoDetalle;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.MiProyectoItem;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.ProyectoAutorizado;
import com.plataforma.divulgacion.modules.evaluacion.query.EvaluacionQueryRepository;
import com.plataforma.divulgacion.modules.proyectos.Proyecto;
import com.plataforma.divulgacion.modules.proyectos.ProyectoRepository;
import com.plataforma.divulgacion.shared.audit.AuditoriaService;
import com.plataforma.divulgacion.shared.audit.Resultado;
import com.plataforma.divulgacion.shared.error.ApiException;
import com.plataforma.divulgacion.shared.security.AuthUser;
import com.plataforma.divulgacion.shared.security.SecurityUtils;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso del EVALUADOR. Anti-IDOR: el evaluador se identifica SIEMPRE por el token (nunca por parámetros)
 * y todo recurso ajeno responde 404 genérico + registro en auditoría, sin revelar si existe.
 */
@Service
public class EvaluacionService {

    private static final String MENSAJE_PROYECTO_NO_ENCONTRADO = "No encontramos ese proyecto entre tus asignaciones.";

    private final AsignacionRepository repositorioAsignaciones;
    private final EvaluadorRepository repositorioEvaluadores;
    private final EvaluacionRepository repositorioEvaluaciones;
    private final ProyectoRepository repositorioProyectos;
    private final EvaluacionQueryRepository consultasEvaluacion;
    private final AuditoriaService auditoria;
    private final EntityManager gestorEntidades;

    public EvaluacionService(AsignacionRepository repositorioAsignaciones, EvaluadorRepository repositorioEvaluadores,
                             EvaluacionRepository repositorioEvaluaciones, ProyectoRepository repositorioProyectos,
                             EvaluacionQueryRepository consultasEvaluacion, AuditoriaService auditoria,
                             EntityManager gestorEntidades) {
        this.repositorioAsignaciones = repositorioAsignaciones;
        this.repositorioEvaluadores = repositorioEvaluadores;
        this.repositorioEvaluaciones = repositorioEvaluaciones;
        this.repositorioProyectos = repositorioProyectos;
        this.consultasEvaluacion = consultasEvaluacion;
        this.auditoria = auditoria;
        this.gestorEntidades = gestorEntidades;
    }

    @Transactional(readOnly = true)
    public List<MiProyectoItem> misProyectos() {
        return consultasEvaluacion.misProyectos(SecurityUtils.requerido().id());
    }

    @Transactional(readOnly = true)
    public MiProyectoDetalle detalle(Long proyectoId) {
        AuthUser evaluadorActual = SecurityUtils.requerido();
        Asignacion asignacionPropia = buscarAsignacionPropia(proyectoId, evaluadorActual, "lectura");
        return armarDetalle(asignacionPropia);
    }

    @Transactional(readOnly = true)
    public EvaluacionDto evaluacionPorId(Long evaluacionId) {
        AuthUser evaluadorActual = SecurityUtils.requerido();
        Evaluacion evaluacionConsultada = repositorioEvaluaciones.findById(evaluacionId).orElse(null);
        boolean evaluacionEsPropia = evaluacionConsultada != null
                && repositorioAsignaciones.findById(evaluacionConsultada.getAsignacionId())
                .flatMap(asignacionConsultada -> repositorioEvaluadores.findById(asignacionConsultada.getEvaluadorId()))
                .map(evaluadorDueno -> evaluadorDueno.getUsuarioId().equals(evaluadorActual.id()))
                .orElse(false);
        if (!evaluacionEsPropia) {
            auditoria.registrar("ACCESO_NO_AUTORIZADO", "evaluacion", evaluacionId,
                    "Intento de consultar una evaluación que no le pertenece", Resultado.DENEGADO);
            throw ApiException.noEncontrado("No encontramos esa evaluación.");
        }
        return convertirADto(evaluacionConsultada);
    }

    @Transactional
    public MiProyectoDetalle guardarBorrador(Long proyectoId, EvaluacionRequest solicitudEvaluacion) {
        AuthUser evaluadorActual = SecurityUtils.requerido();
        Asignacion asignacionPropia = buscarAsignacionPropia(proyectoId, evaluadorActual, "escritura");
        Evaluacion evaluacionEnEdicion = obtenerEvaluacionEditable(asignacionPropia);
        aplicarContenido(evaluacionEnEdicion, solicitudEvaluacion);
        evaluacionEnEdicion.setEstado(EstadoEvaluacion.BORRADOR);
        persistir(evaluacionEnEdicion);
        auditoria.registrar("EVALUACION_BORRADOR_GUARDADO", "evaluacion", evaluacionEnEdicion.getId(),
                "asignacion=" + asignacionPropia.getId(), Resultado.EXITO);
        return armarDetalle(asignacionPropia);
    }

    @Transactional
    public MiProyectoDetalle enviar(Long proyectoId, EvaluacionRequest solicitudEvaluacion) {
        AuthUser evaluadorActual = SecurityUtils.requerido();
        Asignacion asignacionPropia = buscarAsignacionPropia(proyectoId, evaluadorActual, "escritura");
        if (solicitudEvaluacion.calificacionPromedio() == null) {
            throw ApiException.solicitudInvalida("Captura la calificación promedio (0 a 100) antes de enviar.");
        }
        if (solicitudEvaluacion.observaciones() == null || solicitudEvaluacion.observaciones().isBlank()) {
            throw ApiException.solicitudInvalida("Escribe tus observaciones antes de enviar la evaluación.");
        }
        Evaluacion evaluacionEnEdicion = obtenerEvaluacionEditable(asignacionPropia);
        aplicarContenido(evaluacionEnEdicion, solicitudEvaluacion);
        evaluacionEnEdicion.setEstado(EstadoEvaluacion.ENVIADA);
        persistir(evaluacionEnEdicion);
        auditoria.registrar("EVALUACION_ENVIADA", "evaluacion", evaluacionEnEdicion.getId(),
                "asignacion=" + asignacionPropia.getId(), Resultado.EXITO);
        return armarDetalle(asignacionPropia);
    }

    // ---------- internos ----------

    /** Devuelve la asignación NOTIFICADA del evaluador autenticado para ese proyecto o responde 404 + auditoría. */
    private Asignacion buscarAsignacionPropia(Long proyectoId, AuthUser evaluadorActual, String tipoOperacion) {
        Evaluador evaluadorAutenticado = repositorioEvaluadores.findByUsuarioId(evaluadorActual.id()).orElse(null);
        Asignacion asignacionEncontrada = evaluadorAutenticado == null ? null
                : repositorioAsignaciones.findByProyectoIdAndEvaluadorIdAndEstado(
                        proyectoId, evaluadorAutenticado.getId(), EstadoAsignacion.NOTIFICADA).orElse(null);
        if (asignacionEncontrada == null) {
            auditoria.registrar("ACCESO_NO_AUTORIZADO", "proyecto", proyectoId,
                    "Intento de " + tipoOperacion + " sobre un proyecto no asignado", Resultado.DENEGADO);
            throw ApiException.noEncontrado(MENSAJE_PROYECTO_NO_ENCONTRADO);
        }
        return asignacionEncontrada;
    }

    private Evaluacion obtenerEvaluacionEditable(Asignacion asignacion) {
        Evaluacion evaluacionExistente = repositorioEvaluaciones.findByAsignacionId(asignacion.getId()).orElse(null);
        if (evaluacionExistente != null && evaluacionExistente.getEstado() == EstadoEvaluacion.ENVIADA) {
            auditoria.registrar("EVALUACION_MODIFICACION_RECHAZADA", "evaluacion", evaluacionExistente.getId(),
                    "Intento de modificar una evaluación ya enviada", Resultado.DENEGADO);
            throw ApiException.conflicto("Esta evaluación ya fue enviada y no puede modificarse.");
        }
        return evaluacionExistente != null ? evaluacionExistente : new Evaluacion(asignacion.getId());
    }

    private static void aplicarContenido(Evaluacion evaluacionDestino, EvaluacionRequest solicitudEvaluacion) {
        evaluacionDestino.setCalificacionPromedio(solicitudEvaluacion.calificacionPromedio());
        evaluacionDestino.setObservaciones(limpiarTexto(solicitudEvaluacion.observaciones()));
        evaluacionDestino.setRecomendaciones(limpiarTexto(solicitudEvaluacion.recomendaciones()));
    }

    private void persistir(Evaluacion evaluacionPorGuardar) {
        Evaluacion evaluacionGuardada = repositorioEvaluaciones.saveAndFlush(evaluacionPorGuardar);
        gestorEntidades.refresh(evaluacionGuardada);   // los triggers de BD fijan fecha_envio / fecha_actualizacion
    }

    private MiProyectoDetalle armarDetalle(Asignacion asignacion) {
        Proyecto proyectoEvaluado = repositorioProyectos.findById(asignacion.getProyectoId())
                .orElseThrow(() -> ApiException.noEncontrado(MENSAJE_PROYECTO_NO_ENCONTRADO));
        Evaluacion evaluacionAsociada = repositorioEvaluaciones.findByAsignacionId(asignacion.getId()).orElse(null);
        boolean evaluacionEditable = evaluacionAsociada == null
                || evaluacionAsociada.getEstado() == EstadoEvaluacion.BORRADOR;
        return new MiProyectoDetalle(asignacion.getId(),
                new ProyectoAutorizado(proyectoEvaluado.getId(), proyectoEvaluado.getClave(),
                        proyectoEvaluado.getTitulo(), proyectoEvaluado.getCategoria(), proyectoEvaluado.getArea(),
                        proyectoEvaluado.getResumen()),
                evaluacionAsociada == null ? null : convertirADto(evaluacionAsociada), evaluacionEditable);
    }

    private static EvaluacionDto convertirADto(Evaluacion evaluacion) {
        return new EvaluacionDto(evaluacion.getId(), evaluacion.getEstado().name(), evaluacion.getCalificacionPromedio(),
                evaluacion.getObservaciones(), evaluacion.getRecomendaciones(), evaluacion.getFechaCreacion(),
                evaluacion.getFechaActualizacion(), evaluacion.getFechaEnvio());
    }

    private static String limpiarTexto(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
