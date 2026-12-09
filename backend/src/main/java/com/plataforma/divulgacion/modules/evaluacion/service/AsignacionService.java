package com.plataforma.divulgacion.modules.evaluacion.service;

import static com.plataforma.divulgacion.modules.evaluacion.domain.EstadoAsignacion.ASIGNADA;
import static com.plataforma.divulgacion.modules.evaluacion.domain.EstadoAsignacion.NOTIFICADA;

import com.plataforma.divulgacion.modules.evaluacion.domain.Asignacion;
import com.plataforma.divulgacion.modules.evaluacion.domain.AsignacionRepository;
import com.plataforma.divulgacion.modules.evaluacion.domain.EstadoAsignacion;
import com.plataforma.divulgacion.modules.evaluacion.domain.EstadoEvaluacion;
import com.plataforma.divulgacion.modules.evaluacion.domain.Evaluador;
import com.plataforma.divulgacion.modules.evaluacion.domain.EvaluadorRepository;
import com.plataforma.divulgacion.modules.evaluacion.domain.EvaluacionRepository;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.CandidatoDto;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.ProyectoAsignacionDetalle;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.SeguimientoItem;
import com.plataforma.divulgacion.modules.evaluacion.query.EvaluacionQueryRepository;
import com.plataforma.divulgacion.modules.evaluacion.query.EvaluacionQueryRepository.CandidatoFila;
import com.plataforma.divulgacion.modules.evaluacion.query.EvaluacionQueryRepository.FiltroSeguimiento;
import com.plataforma.divulgacion.modules.proyectos.Proyecto;
import com.plataforma.divulgacion.modules.proyectos.ProyectoRepository;
import com.plataforma.divulgacion.shared.audit.AuditoriaService;
import com.plataforma.divulgacion.shared.audit.Resultado;
import com.plataforma.divulgacion.shared.config.AppProperties;
import com.plataforma.divulgacion.shared.error.ApiException;
import com.plataforma.divulgacion.shared.security.AuthUser;
import com.plataforma.divulgacion.shared.security.SecurityUtils;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso del ORGANIZADOR: asignar, notificar, retirar y reasignar evaluadores.
 * Todas las reglas se validan aquí (mensajes claros + auditoría) y además las impone la BD (triggers).
 */
@Service
public class AsignacionService {

    private static final List<EstadoAsignacion> ESTADOS_ACTIVOS = List.of(ASIGNADA, NOTIFICADA);
    private static final int LONGITUD_MINIMA_MOTIVO = 10;
    private static final Set<String> SEMAFOROS_VALIDOS = Set.of("SIN_INICIAR", "PENDIENTE", "COMPLETO");
    private static final Set<String> CATEGORIAS_VALIDAS = Set.of("Kids", "Junior", "Media superior", "Superior");
    private static final Set<String> AREAS_VALIDAS = Set.of("CE", "CI", "DS", "SA", "SP", "TI");

    private final ProyectoRepository repositorioProyectos;
    private final EvaluadorRepository repositorioEvaluadores;
    private final AsignacionRepository repositorioAsignaciones;
    private final EvaluacionRepository repositorioEvaluaciones;
    private final EvaluacionQueryRepository consultasEvaluacion;
    private final AuditoriaService auditoria;
    private final AppProperties propiedadesAplicacion;

    public AsignacionService(ProyectoRepository repositorioProyectos, EvaluadorRepository repositorioEvaluadores,
                             AsignacionRepository repositorioAsignaciones, EvaluacionRepository repositorioEvaluaciones,
                             EvaluacionQueryRepository consultasEvaluacion, AuditoriaService auditoria,
                             AppProperties propiedadesAplicacion) {
        this.repositorioProyectos = repositorioProyectos;
        this.repositorioEvaluadores = repositorioEvaluadores;
        this.repositorioAsignaciones = repositorioAsignaciones;
        this.repositorioEvaluaciones = repositorioEvaluaciones;
        this.consultasEvaluacion = consultasEvaluacion;
        this.auditoria = auditoria;
        this.propiedadesAplicacion = propiedadesAplicacion;
    }

    // ===================== Consultas =====================

    @Transactional(readOnly = true)
    public List<SeguimientoItem> seguimiento(String semaforo, String categoria, String area, String texto,
                                             Boolean asignacionCompleta) {
        String semaforoNormalizado = semaforo == null || semaforo.isBlank() ? null : semaforo.trim().toUpperCase();
        String categoriaNormalizada = vacioANull(categoria);
        String areaNormalizada = area == null || area.isBlank() ? null : area.trim().toUpperCase();
        if (semaforoNormalizado != null && !SEMAFOROS_VALIDOS.contains(semaforoNormalizado)) {
            throw ApiException.solicitudInvalida("El filtro de estado no es válido.");
        }
        if (categoriaNormalizada != null && !CATEGORIAS_VALIDAS.contains(categoriaNormalizada)) {
            throw ApiException.solicitudInvalida("La categoría indicada no es válida.");
        }
        if (areaNormalizada != null && !AREAS_VALIDAS.contains(areaNormalizada)) {
            throw ApiException.solicitudInvalida("El área indicada no es válida.");
        }
        String textoBusqueda = vacioANull(texto);
        if (textoBusqueda != null && textoBusqueda.length() > 100) {
            throw ApiException.solicitudInvalida("El texto de búsqueda es demasiado largo.");
        }
        return consultasEvaluacion.seguimiento(new FiltroSeguimiento(semaforoNormalizado, categoriaNormalizada,
                areaNormalizada, textoBusqueda, asignacionCompleta));
    }

    @Transactional(readOnly = true)
    public ProyectoAsignacionDetalle detalle(Long proyectoId) {
        Proyecto proyectoConsultado = buscarProyecto(proyectoId);
        SeguimientoItem resumenSeguimiento = consultasEvaluacion.seguimientoDe(proyectoId)
                .orElseThrow(() -> ApiException.noEncontrado("El proyecto no está disponible para asignación."));
        return new ProyectoAsignacionDetalle(resumenSeguimiento, proyectoConsultado.getResumen(),
                consultasEvaluacion.asignacionesDe(proyectoId));
    }

    @Transactional(readOnly = true)
    public List<CandidatoDto> candidatos(Long proyectoId, boolean soloAfines, boolean soloDisponibles) {
        Proyecto proyectoConsultado = buscarProyecto(proyectoId);
        int cargaMaximaPermitida = propiedadesAplicacion.evaluacion().cargaMaxima();
        List<CandidatoDto> candidatosEvaluados = new ArrayList<>();
        for (CandidatoFila filaCandidato : consultasEvaluacion.candidatos(proyectoId)) {
            boolean afinidadCategoria = filaCandidato.categorias().isEmpty()
                    || filaCandidato.categorias().contains(proyectoConsultado.getCategoria());
            boolean afinidadArea = filaCandidato.areas().isEmpty()
                    || filaCandidato.areas().contains(proyectoConsultado.getArea());
            if (soloAfines && !afinidadCategoria) continue;
            if (soloDisponibles && !filaCandidato.disponible()) continue;
            boolean hayConflictoInstitucional = filaCandidato.institucionId().equals(proyectoConsultado.getInstitucionId());
            List<String> motivosBloqueo = new ArrayList<>();
            if (hayConflictoInstitucional) {
                motivosBloqueo.add("Conflicto de interés: pertenece a la misma institución del proyecto.");
            }
            if (!filaCandidato.disponible()) motivosBloqueo.add("No está disponible.");
            if (filaCandidato.carga() >= cargaMaximaPermitida) {
                motivosBloqueo.add("Ya tiene el máximo de " + cargaMaximaPermitida + " proyectos.");
            }
            if (filaCandidato.yaAsignado()) motivosBloqueo.add("Ya está asignado a este proyecto.");
            candidatosEvaluados.add(new CandidatoDto(filaCandidato.id(), filaCandidato.nombre(),
                    filaCandidato.institucion(), filaCandidato.categorias(), filaCandidato.areas(),
                    filaCandidato.disponible(), filaCandidato.carga(), cargaMaximaPermitida, afinidadCategoria,
                    afinidadArea, hayConflictoInstitucional, filaCandidato.yaAsignado(),
                    motivosBloqueo.isEmpty(), motivosBloqueo));
        }
        return candidatosEvaluados;
    }

    // ===================== Comandos =====================

    @Transactional
    public ProyectoAsignacionDetalle asignar(Long proyectoId, Long evaluadorId) {
        AuthUser organizadorActual = SecurityUtils.requerido();
        Proyecto proyectoAsignado = buscarProyecto(proyectoId);
        Evaluador evaluadorAsignado = buscarEvaluador(evaluadorId);
        validarElegibilidad(proyectoAsignado, evaluadorAsignado);
        Asignacion asignacionCreada = repositorioAsignaciones.saveAndFlush(new Asignacion(proyectoAsignado.getId(),
                evaluadorAsignado.getId(), ASIGNADA, organizadorActual.id(), null, null));
        auditoria.registrar("ASIGNACION_CREADA", "asignacion", asignacionCreada.getId(),
                "proyecto=" + proyectoAsignado.getClave() + "; evaluadorId=" + evaluadorAsignado.getId(), Resultado.EXITO);
        return detalle(proyectoAsignado.getId());
    }

    @Transactional
    public ProyectoAsignacionDetalle notificar(Long proyectoId) {
        Proyecto proyectoNotificado = buscarProyecto(proyectoId);
        int cantidadEvaluadoresRequeridos = propiedadesAplicacion.evaluacion().evaluadoresPorProyecto();
        List<Asignacion> asignacionesActivas = repositorioAsignaciones.findByProyectoIdAndEstadoIn(proyectoId, ESTADOS_ACTIVOS);
        if (asignacionesActivas.size() != cantidadEvaluadoresRequeridos) {
            throw ApiException.conflicto("Para notificar, el proyecto debe tener exactamente "
                    + cantidadEvaluadoresRequeridos + " evaluadores asignados (ahora tiene "
                    + asignacionesActivas.size() + ").");
        }
        List<Asignacion> asignacionesPorNotificar = asignacionesActivas.stream()
                .filter(asignacionActiva -> asignacionActiva.getEstado() == ASIGNADA).toList();
        if (asignacionesPorNotificar.isEmpty()) {
            throw ApiException.conflicto("La asignación de este proyecto ya fue notificada.");
        }
        Instant momentoNotificacion = Instant.now();
        for (Asignacion asignacionPorNotificar : asignacionesPorNotificar) {
            asignacionPorNotificar.setEstado(NOTIFICADA);
            asignacionPorNotificar.setFechaNotificacion(momentoNotificacion);
            auditoria.registrar("ASIGNACION_NOTIFICADA", "asignacion", asignacionPorNotificar.getId(),
                    "proyecto=" + proyectoNotificado.getClave(), Resultado.EXITO);
        }
        repositorioAsignaciones.flush();
        return detalle(proyectoId);
    }

    @Transactional
    public ProyectoAsignacionDetalle retirar(Long asignacionId, String motivo) {
        Asignacion asignacionRetirada = repositorioAsignaciones.buscarParaActualizar(asignacionId)
                .orElseThrow(() -> ApiException.noEncontrado("La asignación indicada no existe."));
        verificarModificable(asignacionRetirada);
        String motivoValidado = motivoRequerido(asignacionRetirada, motivo);
        asignacionRetirada.setEstado(EstadoAsignacion.RETIRADA);
        asignacionRetirada.setMotivoReasignacion(motivoValidado);
        repositorioAsignaciones.saveAndFlush(asignacionRetirada);
        auditoria.registrar("ASIGNACION_RETIRADA", "asignacion", asignacionRetirada.getId(),
                "proyectoId=" + asignacionRetirada.getProyectoId() + "; motivo="
                        + (motivoValidado == null ? "(sin motivo)" : motivoValidado), Resultado.EXITO);
        return detalle(asignacionRetirada.getProyectoId());
    }

    @Transactional
    public ProyectoAsignacionDetalle reasignar(Long asignacionId, Long nuevoEvaluadorId, String motivo) {
        AuthUser organizadorActual = SecurityUtils.requerido();
        Asignacion asignacionAnterior = repositorioAsignaciones.buscarParaActualizar(asignacionId)
                .orElseThrow(() -> ApiException.noEncontrado("La asignación indicada no existe."));
        verificarModificable(asignacionAnterior);
        String motivoValidado = motivoRequerido(asignacionAnterior, motivo);
        if (asignacionAnterior.getEvaluadorId().equals(nuevoEvaluadorId)) {
            throw ApiException.solicitudInvalida("Elige un evaluador distinto al actual.");
        }
        Proyecto proyectoReasignado = buscarProyecto(asignacionAnterior.getProyectoId());
        Evaluador evaluadorNuevo = buscarEvaluador(nuevoEvaluadorId);

        // 1) liberar el lugar anterior (flush: el trigger de BD cuenta solo asignaciones activas)
        boolean asignacionAnteriorEstabaNotificada = asignacionAnterior.getEstado() == NOTIFICADA;
        asignacionAnterior.setEstado(EstadoAsignacion.REASIGNADA);
        asignacionAnterior.setMotivoReasignacion(motivoValidado);
        repositorioAsignaciones.saveAndFlush(asignacionAnterior);

        // 2) validar al nuevo evaluador y crear la nueva asignación (si falla, todo se revierte)
        validarElegibilidad(proyectoReasignado, evaluadorNuevo);
        Asignacion asignacionNueva = repositorioAsignaciones.saveAndFlush(new Asignacion(proyectoReasignado.getId(),
                evaluadorNuevo.getId(), asignacionAnteriorEstabaNotificada ? NOTIFICADA : ASIGNADA,
                organizadorActual.id(), asignacionAnterior.getId(),
                asignacionAnteriorEstabaNotificada ? Instant.now() : null));
        auditoria.registrar("ASIGNACION_REASIGNADA", "asignacion", asignacionNueva.getId(),
                "proyecto=" + proyectoReasignado.getClave() + "; reemplaza=" + asignacionAnterior.getId()
                        + "; motivo=" + (motivoValidado == null ? "(sin motivo)" : motivoValidado), Resultado.EXITO);
        return detalle(proyectoReasignado.getId());
    }

    // ===================== Reglas =====================

    private void validarElegibilidad(Proyecto proyecto, Evaluador evaluador) {
        if (!"ACEPTADO".equals(proyecto.getEstado())) {
            rechazar("ASIGNACION_RECHAZADA", proyecto, evaluador, "Solo se pueden asignar evaluadores a proyectos aceptados.");
        }
        if (!evaluador.isConfirmado() || !evaluador.isDisponible()) {
            rechazar("ASIGNACION_RECHAZADA", proyecto, evaluador, "El evaluador no está confirmado o no se encuentra disponible.");
        }
        if (proyecto.getInstitucionId().equals(evaluador.getInstitucionId())) {
            rechazar("CONFLICTO_INTERES_BLOQUEADO", proyecto, evaluador,
                    "Conflicto de interés: el evaluador pertenece a la misma institución del proyecto.");
        }
        if (repositorioAsignaciones.existsByProyectoIdAndEvaluadorIdAndEstadoIn(proyecto.getId(), evaluador.getId(), ESTADOS_ACTIVOS)) {
            rechazar("ASIGNACION_RECHAZADA", proyecto, evaluador, "Ese evaluador ya está asignado a este proyecto.");
        }
        int evaluadoresPorProyecto = propiedadesAplicacion.evaluacion().evaluadoresPorProyecto();
        if (repositorioAsignaciones.countByProyectoIdAndEstadoIn(proyecto.getId(), ESTADOS_ACTIVOS) >= evaluadoresPorProyecto) {
            rechazar("ASIGNACION_RECHAZADA", proyecto, evaluador,
                    "El proyecto ya cuenta con los " + evaluadoresPorProyecto + " evaluadores requeridos.");
        }
        int cargaMaximaPermitida = propiedadesAplicacion.evaluacion().cargaMaxima();
        if (repositorioAsignaciones.countByEvaluadorIdAndEstadoIn(evaluador.getId(), ESTADOS_ACTIVOS) >= cargaMaximaPermitida) {
            rechazar("CARGA_MAXIMA_EXCEDIDA", proyecto, evaluador,
                    "El evaluador ya alcanzó el máximo de " + cargaMaximaPermitida + " proyectos asignados.");
        }
    }

    private void rechazar(String accionAuditoria, Proyecto proyecto, Evaluador evaluador, String mensajeRechazo) {
        auditoria.registrar(accionAuditoria, "asignacion", null,
                "proyecto=" + proyecto.getClave() + "; evaluadorId=" + evaluador.getId() + "; " + mensajeRechazo,
                Resultado.DENEGADO);
        throw ApiException.conflicto(mensajeRechazo);
    }

    private void verificarModificable(Asignacion asignacion) {
        if (!asignacion.getEstado().activa()) {
            throw ApiException.conflicto("Esa asignación ya no está vigente.");
        }
        if (repositorioEvaluaciones.existsByAsignacionIdAndEstado(asignacion.getId(), EstadoEvaluacion.ENVIADA)) {
            auditoria.registrar("CAMBIO_ASIGNACION_RECHAZADO", "asignacion", asignacion.getId(),
                    "El evaluador ya envió su evaluación", Resultado.DENEGADO);
            throw ApiException.conflicto("No se puede cambiar esta asignación: el evaluador ya envió su evaluación.");
        }
    }

    /** Motivo obligatorio (mín. 10 caracteres) cuando la asignación ya fue notificada al evaluador. */
    private String motivoRequerido(Asignacion asignacion, String motivo) {
        String motivoLimpio = vacioANull(motivo);
        if (asignacion.getEstado() == NOTIFICADA
                && (motivoLimpio == null || motivoLimpio.length() < LONGITUD_MINIMA_MOTIVO)) {
            throw ApiException.solicitudInvalida("Indica el motivo del cambio (mínimo " + LONGITUD_MINIMA_MOTIVO
                    + " caracteres): el evaluador ya fue notificado.");
        }
        return motivoLimpio;
    }

    private Proyecto buscarProyecto(Long proyectoId) {
        return repositorioProyectos.findById(proyectoId)
                .orElseThrow(() -> ApiException.noEncontrado("El proyecto indicado no existe."));
    }

    private Evaluador buscarEvaluador(Long evaluadorId) {
        return repositorioEvaluadores.findById(evaluadorId)
                .orElseThrow(() -> ApiException.noEncontrado("El evaluador indicado no existe."));
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
