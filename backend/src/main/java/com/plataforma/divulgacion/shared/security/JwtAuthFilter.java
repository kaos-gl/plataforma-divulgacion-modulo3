package com.plataforma.divulgacion.shared.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/** Autentica peticiones con "Authorization: Bearer <jwt>". Un token inválido simplemente no autentica (→ 401). */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final AuthUserLoader loader;

    public JwtAuthFilter(JwtService jwtService, AuthUserLoader loader) {
        this.jwtService = jwtService;
        this.loader = loader;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain cadenaDeFiltros)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.substring(7).trim();
            jwtService.usuarioIdDe(token).flatMap(loader::cargarActivoPorId).ifPresent(usuarioAutenticado -> {
                var autenticacionUsuario = new UsernamePasswordAuthenticationToken(
                        usuarioAutenticado, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + usuarioAutenticado.rol().name())));
                autenticacionUsuario.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(autenticacionUsuario);
            });
        }
        cadenaDeFiltros.doFilter(request, response);
    }
}
