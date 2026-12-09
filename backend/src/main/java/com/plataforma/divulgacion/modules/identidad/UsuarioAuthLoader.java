package com.plataforma.divulgacion.modules.identidad;

import com.plataforma.divulgacion.shared.security.AuthUser;
import com.plataforma.divulgacion.shared.security.AuthUserLoader;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Implementa el puerto de seguridad: el rol y el estado activo se leen de la BD en cada petición. */
@Component
class UsuarioAuthLoader implements AuthUserLoader {

    private final UsuarioRepository repositorioUsuarios;

    UsuarioAuthLoader(UsuarioRepository repositorioUsuarios) {
        this.repositorioUsuarios = repositorioUsuarios;
    }

    @Override
    public Optional<AuthUser> cargarActivoPorId(Long usuarioId) {
        return repositorioUsuarios.findById(usuarioId).filter(Usuario::isActivo)
                .map(usuario -> new AuthUser(usuario.getId(), usuario.getEmail(), usuario.getNombreCompleto(), usuario.getRol()));
    }
}
