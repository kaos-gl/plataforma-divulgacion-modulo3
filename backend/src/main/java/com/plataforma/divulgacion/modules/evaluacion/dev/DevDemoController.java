package com.plataforma.divulgacion.modules.evaluacion.dev;

import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Modo demo. SOLO se registra con el perfil "dev" (en producción estas rutas no existen y responden 404).
 * Además exige sesión de ORGANIZADOR: el ADMIN es de solo lectura y el EVALUADOR solo califica lo suyo.
 */
@RestController
@Profile("dev")
@RequestMapping("/api/dev")
@PreAuthorize("hasRole('ORGANIZADOR')")
public class DevDemoController {

    private final DevDemoService servicioDemo;

    public DevDemoController(DevDemoService servicioDemo) {
        this.servicioDemo = servicioDemo;
    }

    @PostMapping("/reiniciar-cero")
    public ResumenOperacionDemo reiniciarACero() {
        return servicioDemo.reiniciarACero();
    }

    @PostMapping("/cargar-datos-prueba")
    public ResumenOperacionDemo cargarDatosDePrueba() {
        return servicioDemo.cargarDatosDePrueba();
    }
}
