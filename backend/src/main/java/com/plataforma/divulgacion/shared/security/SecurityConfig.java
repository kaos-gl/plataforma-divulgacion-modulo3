package com.plataforma.divulgacion.shared.security;

import com.plataforma.divulgacion.shared.config.AppProperties;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService, AuthUserLoader loader,
                                    RestSecurityHandlers handlers) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)          // API stateless con Bearer token (sin cookies)
            .cors(Customizer.withDefaults())
            .sessionManagement(gestionSesion -> gestionSesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .headers(cabeceras -> cabeceras
                .frameOptions(opcionesMarco -> opcionesMarco.deny())
                .contentTypeOptions(Customizer.withDefaults())
                .httpStrictTransportSecurity(politicaHsts -> politicaHsts.includeSubDomains(true).maxAgeInSeconds(31_536_000))
                .contentSecurityPolicy(politicaCsp -> politicaCsp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                .referrerPolicy(politicaReferrer -> politicaReferrer.policy(ReferrerPolicy.NO_REFERRER)))
            .authorizeHttpRequests(reglasDeAutorizacion -> reglasDeAutorizacion
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll())
            .exceptionHandling(manejoExcepciones -> manejoExcepciones
                .authenticationEntryPoint(handlers).accessDeniedHandler(handlers))
            .addFilterBefore(new JwtAuthFilter(jwtService, loader), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    /** Evita que Spring Boot genere un usuario en memoria con contraseña aleatoria. */
    @Bean
    UserDetailsService userDetailsService() {
        return nombreUsuario -> { throw new UsernameNotFoundException("No soportado"); };
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(AppProperties propiedadesAplicacion) {
        CorsConfiguration configuracionCors = new CorsConfiguration();
        configuracionCors.setAllowedOrigins(propiedadesAplicacion.security().cors().allowedOrigins());
        configuracionCors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuracionCors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuracionCors.setAllowCredentials(false);
        configuracionCors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource origenConfiguracionCors = new UrlBasedCorsConfigurationSource();
        origenConfiguracionCors.registerCorsConfiguration("/api/**", configuracionCors);
        return origenConfiguracionCors;
    }
}
