package com.plataforma.divulgacion.modules.evaluacion.service;

import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.ResultadoFinalizadoDto;
import com.plataforma.divulgacion.modules.evaluacion.query.EvaluacionQueryRepository;
import com.plataforma.divulgacion.shared.audit.AuditoriaService;
import com.plataforma.divulgacion.shared.audit.Resultado;
import com.plataforma.divulgacion.shared.config.AppProperties;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cierre del Módulo 3: entrega al Módulo 4 únicamente los proyectos cuyas 3 evaluaciones ya fueron ENVIADAS,
 * junto con su promedio final. Los proyectos pendientes o sin iniciar nunca forman parte de la exportación.
 */
@Service
public class ResultadosService {

    private final EvaluacionQueryRepository consultasEvaluacion;
    private final AuditoriaService auditoria;
    private final AppProperties propiedadesAplicacion;

    public ResultadosService(EvaluacionQueryRepository consultasEvaluacion, AuditoriaService auditoria,
                             AppProperties propiedadesAplicacion) {
        this.consultasEvaluacion = consultasEvaluacion;
        this.auditoria = auditoria;
        this.propiedadesAplicacion = propiedadesAplicacion;
    }

    @Transactional(readOnly = true)
    public List<ResultadoFinalizadoDto> listarResultadosFinalizados() {
        int cantidadEvaluacionesRequeridas = propiedadesAplicacion.evaluacion().evaluadoresPorProyecto();
        List<ResultadoFinalizadoDto> resultadosFinalizados =
                consultasEvaluacion.resultadosFinalizados(cantidadEvaluacionesRequeridas);
        auditoria.registrar("RESULTADOS_FINALIZADOS_CONSULTADOS", "evaluacion", null,
                "proyectosExportados=" + resultadosFinalizados.size(), Resultado.EXITO);
        return resultadosFinalizados;
    }
}
