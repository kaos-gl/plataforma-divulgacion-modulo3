package com.plataforma.divulgacion.modules.evaluacion.web;

import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.ResultadoFinalizadoDto;
import com.plataforma.divulgacion.modules.evaluacion.service.ResultadosService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exportación hacia el Módulo 4. Solo lectura: ORGANIZADOR y ADMIN (los evaluadores no acceden). */
@RestController
@RequestMapping("/api/evaluaciones")
@PreAuthorize("hasAnyRole('ORGANIZADOR','ADMIN')")
public class ResultadosController {

    private final ResultadosService servicioResultados;

    public ResultadosController(ResultadosService servicioResultados) {
        this.servicioResultados = servicioResultados;
    }

    @GetMapping("/resultados-finalizados")
    public List<ResultadoFinalizadoDto> resultadosFinalizados() {
        return servicioResultados.listarResultadosFinalizados();
    }
}
