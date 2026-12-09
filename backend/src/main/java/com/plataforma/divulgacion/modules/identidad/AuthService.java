package com.plataforma.divulgacion.modules.identidad;

import com.plataforma.divulgacion.modules.identidad.AuthDtos.LoginResponse;
import com.plataforma.divulgacion.modules.identidad.AuthDtos.UsuarioDto;
import com.plataforma.divulgacion.shared.audit.AuditoriaService;
import com.plataforma.divulgacion.shared.audit.Resultado;
import com.plataforma.divulgacion.shared.config.AppProperties;
import com.plataforma.divulgacion.shared.error.ApiException;
import com.plataforma.divulgacion.shared.security.AuthUser;
import com.plataforma.divulgacion.shared.security.JwtService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String MSG_CREDENCIALES = "Correo o contraseña incorrectos.";
    /** Hash válido de relleno: iguala los tiempos de respuesta cuando el correo no existe. */
    private static final String HASH_RELLENO = "$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW";

    private final UsuarioRepository repositorioUsuarios;
    private final PasswordEncoder codificadorContrasenas;
    private final JwtService servicioJwt;
    private final AuditoriaService auditoria;
    private final AppProperties propiedadesAplicacion;

    public AuthService(UsuarioRepository repositorioUsuarios, PasswordEncoder codificadorContrasenas,
                       JwtService servicioJwt, AuditoriaService auditoria, AppProperties propiedadesAplicacion) {
        this.repositorioUsuarios = repositorioUsuarios;
        this.codificadorContrasenas = codificadorContrasenas;
        this.servicioJwt = servicioJwt;
        this.auditoria = auditoria;
        this.propiedadesAplicacion = propiedadesAplicacion;
    }

    /** noRollbackFor: el contador de intentos fallidos debe persistir aunque se lance la excepción 401/429. */
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse login(String email, String password) {
        Usuario usuarioEncontrado = repositorioUsuarios.findByEmailIgnoreCase(email.trim()).orElse(null);
        if (usuarioEncontrado == null) {
            codificadorContrasenas.matches(password, HASH_RELLENO);
            auditoria.registrarComo(null, "LOGIN_FALLIDO", "usuario", null, "Correo no registrado", Resultado.DENEGADO);
            throw ApiException.noAutenticado(MSG_CREDENCIALES);
        }
        Instant ahora = Instant.now();
        if (usuarioEncontrado.getBloqueadoHasta() != null && ahora.isBefore(usuarioEncontrado.getBloqueadoHasta())) {
            auditoria.registrarComo(usuarioEncontrado.getId(), "LOGIN_BLOQUEADO", "usuario", usuarioEncontrado.getId(),
                    "Cuenta bloqueada temporalmente", Resultado.DENEGADO);
            throw ApiException.demasiadosIntentos(
                    "Por seguridad, tu cuenta está bloqueada temporalmente. Inténtalo de nuevo en unos minutos.");
        }
        boolean contrasenaCorrecta = codificadorContrasenas.matches(password, usuarioEncontrado.getPasswordHash());
        if (!contrasenaCorrecta || !usuarioEncontrado.isActivo()) {
            if (!contrasenaCorrecta) {
                registrarFallo(usuarioEncontrado, ahora);
            } else {
                auditoria.registrarComo(usuarioEncontrado.getId(), "LOGIN_FALLIDO", "usuario", usuarioEncontrado.getId(),
                        "Cuenta inactiva", Resultado.DENEGADO);
            }
            throw ApiException.noAutenticado(MSG_CREDENCIALES);
        }
        usuarioEncontrado.setIntentosFallidos(0);
        usuarioEncontrado.setBloqueadoHasta(null);
        repositorioUsuarios.save(usuarioEncontrado);
        auditoria.registrarComo(usuarioEncontrado.getId(), "LOGIN_EXITOSO", "usuario", usuarioEncontrado.getId(),
                null, Resultado.EXITO);
        AuthUser usuarioAutenticado = new AuthUser(usuarioEncontrado.getId(), usuarioEncontrado.getEmail(),
                usuarioEncontrado.getNombreCompleto(), usuarioEncontrado.getRol());
        return new LoginResponse(servicioJwt.generar(usuarioAutenticado), "Bearer",
                servicioJwt.segundosDeVigencia(), aDto(usuarioAutenticado));
    }

    private void registrarFallo(Usuario usuarioConFallo, Instant ahora) {
        int intentosFallidosActuales = usuarioConFallo.getIntentosFallidos() + 1;
        AppProperties.Login configuracionLogin = propiedadesAplicacion.security().login();
        if (intentosFallidosActuales >= configuracionLogin.maxIntentosFallidos()) {
            usuarioConFallo.setBloqueadoHasta(ahora.plus(configuracionLogin.minutosBloqueo(), ChronoUnit.MINUTES));
            intentosFallidosActuales = 0;
        }
        usuarioConFallo.setIntentosFallidos(intentosFallidosActuales);
        repositorioUsuarios.save(usuarioConFallo);
        auditoria.registrarComo(usuarioConFallo.getId(), "LOGIN_FALLIDO", "usuario", usuarioConFallo.getId(),
                "Contraseña incorrecta", Resultado.DENEGADO);
    }

    public static UsuarioDto aDto(AuthUser usuarioAutenticado) {
        return new UsuarioDto(usuarioAutenticado.id(), usuarioAutenticado.nombre(), usuarioAutenticado.email(),
                usuarioAutenticado.rol());
    }
}
