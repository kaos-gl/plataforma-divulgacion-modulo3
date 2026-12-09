package com.plataforma.divulgacion.shared.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Parámetros propios de la plataforma (prefijo "app" en application.yml). */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Security security, Evaluacion evaluacion) {

    public record Security(Jwt jwt, Cors cors, Login login) {}

    public record Jwt(String secret, String issuer, int expirationMinutes) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Login(int maxIntentosFallidos, int minutosBloqueo) {}

    public record Evaluacion(int evaluadoresPorProyecto, int cargaMinima, int cargaMaxima) {}
}
