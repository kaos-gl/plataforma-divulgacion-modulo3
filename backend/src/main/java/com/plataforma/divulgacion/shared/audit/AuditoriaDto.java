package com.plataforma.divulgacion.shared.audit;

import java.time.Instant;

public record AuditoriaDto(Long id, Long actorId, String actorNombre, String accion, String recurso,
                           String recursoId, String detalle, String resultado, String ipOrigen, Instant timestamp) {}
