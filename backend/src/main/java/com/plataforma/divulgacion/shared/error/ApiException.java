package com.plataforma.divulgacion.shared.error;

import org.springframework.http.HttpStatus;

/** Excepción controlada con mensaje seguro (en español) para mostrar al usuario. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String mensajeParaUsuario) {
        super(mensajeParaUsuario, null, false, false);   // sin traza de pila: son errores esperados
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }

    public static ApiException noEncontrado(String mensajeParaUsuario) { return new ApiException(HttpStatus.NOT_FOUND, mensajeParaUsuario); }
    public static ApiException conflicto(String mensajeParaUsuario) { return new ApiException(HttpStatus.CONFLICT, mensajeParaUsuario); }
    public static ApiException solicitudInvalida(String mensajeParaUsuario) { return new ApiException(HttpStatus.BAD_REQUEST, mensajeParaUsuario); }
    public static ApiException noAutenticado(String mensajeParaUsuario) { return new ApiException(HttpStatus.UNAUTHORIZED, mensajeParaUsuario); }
    public static ApiException demasiadosIntentos(String mensajeParaUsuario) { return new ApiException(HttpStatus.TOO_MANY_REQUESTS, mensajeParaUsuario); }
}
