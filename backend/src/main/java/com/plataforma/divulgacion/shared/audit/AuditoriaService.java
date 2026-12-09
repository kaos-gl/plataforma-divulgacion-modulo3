package com.plataforma.divulgacion.shared.audit;

import com.plataforma.divulgacion.shared.security.AuthUser;
import com.plataforma.divulgacion.shared.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);
    private final AuditoriaWriter escritorAuditoria;

    public AuditoriaService(AuditoriaWriter escritorAuditoria) {
        this.escritorAuditoria = escritorAuditoria;
    }

    /** Registra con el actor autenticado actual (o anónimo). */
    public void registrar(String accion, String recurso, Object recursoId, String detalle, Resultado resultado) {
        registrarComo(SecurityUtils.actual().map(AuthUser::id).orElse(null), accion, recurso, recursoId, detalle, resultado);
    }

    /** Registra indicando el actor (p. ej. login, donde aún no hay sesión). */
    public void registrarComo(Long actorId, String accion, String recurso, Object recursoId, String detalle,
                              Resultado resultado) {
        try {
            escritorAuditoria.guardar(new AuditoriaLog(actorId, limpiar(accion, 60), limpiar(recurso, 60),
                    recursoId == null ? null : limpiar(String.valueOf(recursoId), 60),
                    limpiar(detalle, 2000), resultado, ipOrigen()));
        } catch (RuntimeException errorAlRegistrar) {
            // La indisponibilidad de la bitácora no debe tumbar la operación; se deja constancia en el log.
            log.error("No se pudo registrar auditoría [{}]", accion, errorAlRegistrar);
        }
    }

    /** Evita inyección de saltos de línea (log forging) y limita el tamaño. */
    private static String limpiar(String textoOriginal, int longitudMaxima) {
        if (textoOriginal == null) return null;
        String textoSinSaltos = textoOriginal.replaceAll("[\\r\\n\\t]+", " ").trim();
        return textoSinSaltos.length() > longitudMaxima ? textoSinSaltos.substring(0, longitudMaxima) : textoSinSaltos;
    }

    private static String ipOrigen() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributosSolicitud) {
            return limpiar(atributosSolicitud.getRequest().getRemoteAddr(), 45);
        }
        return null;
    }
}
