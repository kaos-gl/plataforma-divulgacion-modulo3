package com.plataforma.divulgacion.modules.identidad;

import com.plataforma.divulgacion.modules.identidad.AuthDtos.LoginRequest;
import com.plataforma.divulgacion.modules.identidad.AuthDtos.LoginResponse;
import com.plataforma.divulgacion.modules.identidad.AuthDtos.UsuarioDto;
import com.plataforma.divulgacion.shared.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService servicioAutenticacion;

    public AuthController(AuthService servicioAutenticacion) {
        this.servicioAutenticacion = servicioAutenticacion;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest solicitudLogin) {
        return servicioAutenticacion.login(solicitudLogin.email(), solicitudLogin.password());
    }

    @GetMapping("/me")
    public UsuarioDto me() {
        return AuthService.aDto(SecurityUtils.requerido());
    }
}
