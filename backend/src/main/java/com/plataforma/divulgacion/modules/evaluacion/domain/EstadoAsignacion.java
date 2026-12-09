package com.plataforma.divulgacion.modules.evaluacion.domain;

public enum EstadoAsignacion {
    ASIGNADA, NOTIFICADA, RETIRADA, REASIGNADA;

    public boolean activa() { return this == ASIGNADA || this == NOTIFICADA; }
}
