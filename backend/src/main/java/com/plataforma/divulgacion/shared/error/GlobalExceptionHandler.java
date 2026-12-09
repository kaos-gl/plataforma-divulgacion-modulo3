package com.plataforma.divulgacion.shared.error;

import com.plataforma.divulgacion.shared.audit.AuditoriaService;
import com.plataforma.divulgacion.shared.audit.Resultado;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.SQLException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Traduce cualquier excepción a {timestamp, status, error, message}.
 * Los detalles técnicos solo se escriben en el log del servidor.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final AuditoriaService auditoria;

    public GlobalExceptionHandler(AuditoriaService auditoria) {
        this.auditoria = auditoria;
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> errorControlado(ApiException excepcionControlada) {
        return responder(excepcionControlada.getStatus(), excepcionControlada.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validacion(MethodArgumentNotValidException excepcionValidacion) {
        String detalleValidacion = excepcionValidacion.getBindingResult().getFieldErrors().stream()
                .map(errorCampo -> errorCampo.getDefaultMessage()).distinct().collect(Collectors.joining(" "));
        return responder(HttpStatus.BAD_REQUEST,
                detalleValidacion.isBlank() ? "Revisa los datos capturados." : detalleValidacion);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    ResponseEntity<ApiError> solicitudMalFormada(Exception excepcionSolicitud) {
        return responder(HttpStatus.BAD_REQUEST, "La solicitud no es válida. Revisa los datos enviados.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> metodoNoPermitido(Exception excepcionMetodo) {
        return responder(HttpStatus.METHOD_NOT_ALLOWED, "Esta operación no está disponible para ese recurso.");
    }

    @ExceptionHandler({HttpMediaTypeNotSupportedException.class, HttpMediaTypeNotAcceptableException.class})
    ResponseEntity<ApiError> formatoNoAdmitido(Exception excepcionFormato) {
        return responder(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "El formato de los datos no es compatible.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> recursoNoExiste(Exception excepcionRecurso) {
        return responder(HttpStatus.NOT_FOUND, "El recurso solicitado no existe.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> accesoDenegado(AccessDeniedException excepcionAcceso, HttpServletRequest solicitudHttp) {
        auditoria.registrar("ACCESO_DENEGADO", "endpoint", null,
                solicitudHttp.getMethod() + " " + solicitudHttp.getRequestURI(), Resultado.DENEGADO);
        return responder(HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta acción.");
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ApiError> noAutenticado(AuthenticationException excepcionAutenticacion) {
        return responder(HttpStatus.UNAUTHORIZED, "Tu sesión no es válida o expiró. Inicia sesión de nuevo.");
    }

    @ExceptionHandler({DataAccessException.class, PersistenceException.class, TransactionException.class})
    ResponseEntity<ApiError> baseDeDatos(Exception excepcionBaseDatos, HttpServletRequest solicitudHttp) {
        String codigoSqlState = codigoSqlStateDe(excepcionBaseDatos);
        if (codigoSqlState != null) {
            ResponseEntity<ApiError> respuestaTraducida = traducir(codigoSqlState, solicitudHttp);
            if (respuestaTraducida != null) return respuestaTraducida;
        }
        return inesperado(excepcionBaseDatos, solicitudHttp);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> inesperado(Exception excepcionInesperada, HttpServletRequest solicitudHttp) {
        log.error("Error no controlado en {} {}", solicitudHttp.getMethod(), solicitudHttp.getRequestURI(),
                excepcionInesperada);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un problema inesperado. Inténtalo de nuevo más tarde.");
    }

    // ---- reglas de integridad de la BD (triggers AS0xx y constraints) ----
    private ResponseEntity<ApiError> traducir(String codigoSqlState, HttpServletRequest solicitudHttp) {
        String mensajeTraducido = switch (codigoSqlState) {
            case "AS001" -> "Conflicto de interés: el evaluador pertenece a la misma institución del proyecto.";
            case "AS002" -> "El proyecto ya cuenta con los 3 evaluadores requeridos.";
            case "AS003" -> "El evaluador ya alcanzó el máximo de 5 proyectos asignados.";
            case "AS004" -> "El evaluador no está confirmado o no se encuentra disponible.";
            case "AS005" -> "Solo se pueden asignar evaluadores a proyectos aceptados.";
            case "AS006" -> "No se puede retirar una asignación cuya evaluación ya fue enviada.";
            case "AS007" -> "Esa asignación ya no admite cambios.";
            case "AS008" -> "La evaluación ya fue enviada y no puede modificarse.";
            case "AS009" -> "Solo se puede evaluar una asignación activa.";
            case "AS010" -> "Los registros de auditoría no pueden modificarse.";
            case "23505" -> "Esa operación ya fue registrada anteriormente.";
            case "23503" -> "La operación hace referencia a información inexistente o en uso.";
            default -> null;
        };
        if (mensajeTraducido != null) {
            auditoria.registrar("OPERACION_RECHAZADA_POR_INTEGRIDAD", "endpoint", null,
                    solicitudHttp.getMethod() + " " + solicitudHttp.getRequestURI() + " [" + codigoSqlState + "]",
                    Resultado.DENEGADO);
            return responder(HttpStatus.CONFLICT, mensajeTraducido);
        }
        if ("23514".equals(codigoSqlState) || "22003".equals(codigoSqlState) || "22001".equals(codigoSqlState)) {
            return responder(HttpStatus.BAD_REQUEST, "Los datos capturados no cumplen las reglas de validación.");
        }
        return null;
    }

    private static String codigoSqlStateDe(Throwable causaInicial) {
        Throwable causaActual = causaInicial;
        for (int nivelDeCausa = 0; causaActual != null && nivelDeCausa < 12; nivelDeCausa++) {
            if (causaActual instanceof SQLException excepcionSql && excepcionSql.getSQLState() != null) {
                return excepcionSql.getSQLState();
            }
            causaActual = causaActual.getCause();
        }
        return null;
    }

    private static ResponseEntity<ApiError> responder(HttpStatus estadoHttp, String mensajeParaUsuario) {
        return ResponseEntity.status(estadoHttp).contentType(MediaType.APPLICATION_JSON)
                .body(ApiError.of(estadoHttp, mensajeParaUsuario));
    }
}
