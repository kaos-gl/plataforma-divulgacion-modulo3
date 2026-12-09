package com.plataforma.divulgacion.modules.identidad;

import com.plataforma.divulgacion.shared.security.Rol;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank(message = "Escribe tu correo electrónico.")
            @Size(max = 254, message = "El correo electrónico es demasiado largo.") String email,
            @NotBlank(message = "Escribe tu contraseña.")
            @Size(max = 100, message = "La contraseña es demasiado larga.") String password) {}

    public record UsuarioDto(Long id, String nombre, String email, Rol rol) {}

    public record LoginResponse(String token, String tipo, long expiraEnSegundos, UsuarioDto usuario) {}
}
