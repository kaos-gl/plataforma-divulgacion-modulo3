package com.plataforma.divulgacion.shared.error;

import java.time.Instant;
import org.springframework.http.HttpStatus;

/** Formato único de error: nunca incluye trazas, SQL ni rutas internas. */
public record ApiError(Instant timestamp, int status, String error, String message) {

    public static ApiError of(HttpStatus estadoHttp, String mensaje) {
        return new ApiError(Instant.now(), estadoHttp.value(), etiquetaDe(estadoHttp), mensaje);
    }

    private static String etiquetaDe(HttpStatus estadoHttp) {
        return switch (estadoHttp) {
            case BAD_REQUEST -> "Solicitud incorrecta";
            case UNAUTHORIZED -> "Sesión no válida";
            case FORBIDDEN -> "Acceso no permitido";
            case NOT_FOUND -> "No encontrado";
            case METHOD_NOT_ALLOWED -> "Método no permitido";
            case CONFLICT -> "Conflicto con las reglas del proceso";
            case UNSUPPORTED_MEDIA_TYPE -> "Formato no admitido";
            case TOO_MANY_REQUESTS -> "Demasiados intentos";
            default -> "Error del servidor";
        };
    }
}
