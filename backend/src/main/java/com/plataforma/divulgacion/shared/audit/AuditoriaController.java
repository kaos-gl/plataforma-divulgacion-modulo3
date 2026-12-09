package com.plataforma.divulgacion.shared.audit;

import com.plataforma.divulgacion.shared.api.PaginaDto;
import com.plataforma.divulgacion.shared.error.ApiException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Auditoría: solo lectura y solo para ADMIN. */
@RestController
@RequestMapping("/api/auditoria")
@PreAuthorize("hasRole('ADMIN')")
public class AuditoriaController {

    private final AuditoriaConsultaRepository repositorioConsultaAuditoria;

    public AuditoriaController(AuditoriaConsultaRepository repositorioConsultaAuditoria) {
        this.repositorioConsultaAuditoria = repositorioConsultaAuditoria;
    }

    @GetMapping
    public PaginaDto<AuditoriaDto> listar(@RequestParam(required = false) String accion,
                                          @RequestParam(required = false) String resultado,
                                          @RequestParam(required = false) Long actorId,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "25") int size) {
        String resultadoNormalizado = null;
        if (resultado != null && !resultado.isBlank()) {
            try {
                resultadoNormalizado = Resultado.valueOf(resultado.toUpperCase()).name();
            } catch (IllegalArgumentException resultadoDesconocido) {
                throw ApiException.solicitudInvalida("El resultado indicado no es válido.");
            }
        }
        String accionNormalizada = (accion == null || accion.isBlank()) ? null : accion.trim();
        return repositorioConsultaAuditoria.buscar(accionNormalizada, resultadoNormalizado, actorId,
                Math.max(page, 0), Math.min(Math.max(size, 1), 100));
    }
}
