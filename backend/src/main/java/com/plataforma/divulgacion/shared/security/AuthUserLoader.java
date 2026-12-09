package com.plataforma.divulgacion.shared.security;

import java.util.Optional;

/** Puerto implementado por el módulo de identidad: carga un usuario ACTIVO por id. */
public interface AuthUserLoader {
    Optional<AuthUser> cargarActivoPorId(Long id);
}
