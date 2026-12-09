package com.plataforma.divulgacion.shared.security;

import com.plataforma.divulgacion.shared.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/**
 * Emite y valida JWT firmados con HS256. El token solo contiene el id de usuario:
 * el rol y el estado activo se leen de la BD en cada petición (revocación inmediata).
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final String issuer;
    private final Duration ttl;

    public JwtService(AppProperties propiedadesAplicacion) {
        AppProperties.Jwt configuracionJwt = propiedadesAplicacion.security().jwt();
        byte[] bytesDeLaClave;
        try {
            bytesDeLaClave = Decoders.BASE64.decode(configuracionJwt.secret());
        } catch (RuntimeException errorDecodificacionBase64) {
            throw new IllegalStateException("JWT_SECRET debe estar codificado en Base64.");
        }
        if (bytesDeLaClave.length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes (256 bits).");
        }
        this.key = Keys.hmacShaKeyFor(bytesDeLaClave);
        this.issuer = configuracionJwt.issuer();
        this.ttl = Duration.ofMinutes(configuracionJwt.expirationMinutes());
    }

    public String generar(AuthUser usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(usuario.id()))
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(ttl)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public long segundosDeVigencia() {
        return ttl.toSeconds();
    }

    public Optional<Long> usuarioIdDe(String token) {
        try {
            Claims reclamosDelToken = Jwts.parser().verifyWith(key).requireIssuer(issuer).build()
                    .parseSignedClaims(token).getPayload();
            return Optional.of(Long.parseLong(reclamosDelToken.getSubject()));
        } catch (JwtException | IllegalArgumentException errorValidacionToken) {
            return Optional.empty();
        }
    }
}
