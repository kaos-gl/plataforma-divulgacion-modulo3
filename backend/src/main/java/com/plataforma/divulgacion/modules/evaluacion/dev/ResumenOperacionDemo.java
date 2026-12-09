package com.plataforma.divulgacion.modules.evaluacion.dev;

/** Resultado de una operación del modo demo (solo perfil dev). */
public record ResumenOperacionDemo(String mensaje, int asignacionesEliminadas, int evaluacionesEliminadas,
                                   int proyectosSinIniciar, int asignacionesActuales) {}
