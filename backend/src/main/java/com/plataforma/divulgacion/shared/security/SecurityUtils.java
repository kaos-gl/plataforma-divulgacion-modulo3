package com.plataforma.divulgacion.shared.security;

import com.plataforma.divulgacion.shared.error.ApiException;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static Optional<AuthUser> actual() {
        Authentication autenticacionActual = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacionActual != null && autenticacionActual.getPrincipal() instanceof AuthUser usuarioAutenticado) {
            return Optional.of(usuarioAutenticado);
        }
        return Optional.empty();
    }

    /** Usuario autenticado o 401 si no hay sesión válida. */
    public static AuthUser requerido() {
        return actual().orElseThrow(() ->
                ApiException.noAutenticado("Tu sesión no es válida o expiró. Inicia sesión de nuevo."));
    }
}
