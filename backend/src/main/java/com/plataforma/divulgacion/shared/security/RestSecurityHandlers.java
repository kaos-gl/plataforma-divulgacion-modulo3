package com.plataforma.divulgacion.shared.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.plataforma.divulgacion.shared.audit.AuditoriaService;
import com.plataforma.divulgacion.shared.audit.Resultado;
import com.plataforma.divulgacion.shared.error.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** Respuestas 401/403 en JSON estándar para errores detectados en la cadena de filtros. */
@Component
public class RestSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper serializadorJson;
    private final AuditoriaService auditoria;

    public RestSecurityHandlers(ObjectMapper serializadorJson, AuditoriaService auditoria) {
        this.serializadorJson = serializadorJson;
        this.auditoria = auditoria;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException excepcionAutenticacion)
            throws IOException {
        escribir(response, HttpStatus.UNAUTHORIZED, "Tu sesión no es válida o expiró. Inicia sesión de nuevo.");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException excepcionAcceso)
            throws IOException {
        auditoria.registrar("ACCESO_DENEGADO", "endpoint", null,
                request.getMethod() + " " + request.getRequestURI(), Resultado.DENEGADO);
        escribir(response, HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta acción.");
    }

    private void escribir(HttpServletResponse response, HttpStatus estadoHttp, String mensaje) throws IOException {
        response.setStatus(estadoHttp.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        serializadorJson.writeValue(response.getOutputStream(), ApiError.of(estadoHttp, mensaje));
    }
}
