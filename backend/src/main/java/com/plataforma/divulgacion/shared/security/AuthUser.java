package com.plataforma.divulgacion.shared.security;

/** Usuario autenticado disponible como principal en cada petición. */
public record AuthUser(Long id, String email, String nombre, Rol rol) {}
