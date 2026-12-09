package com.plataforma.divulgacion.shared.audit;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Escribe en su PROPIA transacción: el evento queda registrado aunque la operación original haga rollback. */
@Component
class AuditoriaWriter {

    private final AuditoriaLogRepository repositorioAuditoria;

    AuditoriaWriter(AuditoriaLogRepository repositorioAuditoria) {
        this.repositorioAuditoria = repositorioAuditoria;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void guardar(AuditoriaLog registroAuditoria) {
        repositorioAuditoria.save(registroAuditoria);
    }
}
