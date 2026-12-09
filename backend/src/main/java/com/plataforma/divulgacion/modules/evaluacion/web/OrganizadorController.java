package com.plataforma.divulgacion.modules.evaluacion.web;

import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.CandidatoDto;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.CrearAsignacionRequest;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.ProyectoAsignacionDetalle;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.ReasignarRequest;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.RetirarRequest;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.SeguimientoItem;
import com.plataforma.divulgacion.modules.evaluacion.service.AsignacionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Lectura: ORGANIZADOR y ADMIN. Escritura: solo ORGANIZADOR (el ADMIN audita, no opera). */
@RestController
@RequestMapping("/api")
public class OrganizadorController {

    private final AsignacionService servicioAsignacion;

    public OrganizadorController(AsignacionService servicioAsignacion) {
        this.servicioAsignacion = servicioAsignacion;
    }

    @GetMapping("/seguimiento")
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
    public List<SeguimientoItem> seguimiento(@RequestParam(required = false) String semaforo,
                                             @RequestParam(required = false) String categoria,
                                             @RequestParam(required = false) String area,
                                             @RequestParam(required = false) String q,
                                             @RequestParam(required = false) Boolean asignacionCompleta) {
        return servicioAsignacion.seguimiento(semaforo, categoria, area, q, asignacionCompleta);
    }

    @GetMapping("/proyectos/{proyectoId}/asignaciones")
    @PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
    public ProyectoAsignacionDetalle detalle(@PathVariable Long proyectoId) {
        return servicioAsignacion.detalle(proyectoId);
    }

    @GetMapping("/proyectos/{proyectoId}/candidatos")
    @PreAuthorize("hasRole('ORGANIZADOR')")
    public List<CandidatoDto> candidatos(@PathVariable Long proyectoId,
                                         @RequestParam(defaultValue = "true") boolean soloAfines,
                                         @RequestParam(defaultValue = "true") boolean soloDisponibles) {
        return servicioAsignacion.candidatos(proyectoId, soloAfines, soloDisponibles);
    }

    @PostMapping("/asignaciones")
    @PreAuthorize("hasRole('ORGANIZADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProyectoAsignacionDetalle asignar(@Valid @RequestBody CrearAsignacionRequest solicitudAsignacion) {
        return servicioAsignacion.asignar(solicitudAsignacion.proyectoId(), solicitudAsignacion.evaluadorId());
    }

    @PostMapping("/proyectos/{proyectoId}/notificar")
    @PreAuthorize("hasRole('ORGANIZADOR')")
    public ProyectoAsignacionDetalle notificar(@PathVariable Long proyectoId) {
        return servicioAsignacion.notificar(proyectoId);
    }

    @PostMapping("/asignaciones/{asignacionId}/retirar")
    @PreAuthorize("hasRole('ORGANIZADOR')")
    public ProyectoAsignacionDetalle retirar(@PathVariable Long asignacionId, @Valid @RequestBody RetirarRequest solicitudRetiro) {
        return servicioAsignacion.retirar(asignacionId, solicitudRetiro.motivo());
    }

    @PostMapping("/asignaciones/{asignacionId}/reasignar")
    @PreAuthorize("hasRole('ORGANIZADOR')")
    public ProyectoAsignacionDetalle reasignar(@PathVariable Long asignacionId, @Valid @RequestBody ReasignarRequest solicitudReasignacion) {
        return servicioAsignacion.reasignar(asignacionId, solicitudReasignacion.nuevoEvaluadorId(),
                solicitudReasignacion.motivo());
    }
}
