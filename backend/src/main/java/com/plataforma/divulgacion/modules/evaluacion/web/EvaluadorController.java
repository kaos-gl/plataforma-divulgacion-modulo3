package com.plataforma.divulgacion.modules.evaluacion.web;

import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.EvaluacionDto;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.EvaluacionRequest;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.MiProyectoDetalle;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.MiProyectoItem;
import com.plataforma.divulgacion.modules.evaluacion.service.EvaluacionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Solo EVALUADOR. Ningún endpoint recibe el id del evaluador: se toma del token. */
@RestController
@RequestMapping("/api/evaluador")
@PreAuthorize("hasRole('EVALUADOR')")
public class EvaluadorController {

    private final EvaluacionService servicioEvaluacion;

    public EvaluadorController(EvaluacionService servicioEvaluacion) {
        this.servicioEvaluacion = servicioEvaluacion;
    }

    @GetMapping("/proyectos")
    public List<MiProyectoItem> misProyectos() {
        return servicioEvaluacion.misProyectos();
    }

    @GetMapping("/proyectos/{proyectoId}")
    public MiProyectoDetalle detalle(@PathVariable Long proyectoId) {
        return servicioEvaluacion.detalle(proyectoId);
    }

    @PutMapping("/proyectos/{proyectoId}/evaluacion")
    public MiProyectoDetalle guardarBorrador(@PathVariable Long proyectoId,
                                             @Valid @RequestBody EvaluacionRequest solicitudEvaluacion) {
        return servicioEvaluacion.guardarBorrador(proyectoId, solicitudEvaluacion);
    }

    @PostMapping("/proyectos/{proyectoId}/evaluacion/enviar")
    public MiProyectoDetalle enviar(@PathVariable Long proyectoId,
                                    @Valid @RequestBody EvaluacionRequest solicitudEvaluacion) {
        return servicioEvaluacion.enviar(proyectoId, solicitudEvaluacion);
    }

    @GetMapping("/evaluaciones/{evaluacionId}")
    public EvaluacionDto evaluacion(@PathVariable Long evaluacionId) {
        return servicioEvaluacion.evaluacionPorId(evaluacionId);
    }
}
