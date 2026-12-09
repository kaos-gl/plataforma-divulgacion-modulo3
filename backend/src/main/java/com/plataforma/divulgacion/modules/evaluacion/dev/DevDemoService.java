package com.plataforma.divulgacion.modules.evaluacion.dev;

import com.plataforma.divulgacion.shared.audit.AuditoriaService;
import com.plataforma.divulgacion.shared.audit.Resultado;
import java.sql.Connection;
import javax.sql.DataSource;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Herramientas de demostración. EXISTEN SOLO con el perfil "dev": en cualquier otro perfil este bean no se crea.
 *
 * <p>Los triggers de la BD protegen el historial (las asignaciones y las evaluaciones enviadas no se pueden borrar).
 * Para reiniciar la demo se desactivan SOLO esos triggers de usuario, dentro de la misma transacción que borra los
 * datos, y se vuelven a activar antes de confirmar. Si algo falla, PostgreSQL revierte también el cambio de triggers.
 * La bitácora de auditoría no se toca: sigue siendo append-only.</p>
 */
@Service
@Profile("dev")
public class DevDemoService {

    private static final String RUTA_SCRIPT_DATOS_PRUEBA = "db/seed/data.sql";

    private final JdbcClient clienteJdbc;
    private final DataSource fuenteDatos;
    private final AuditoriaService auditoria;

    public DevDemoService(JdbcClient clienteJdbc, DataSource fuenteDatos, AuditoriaService auditoria) {
        this.clienteJdbc = clienteJdbc;
        this.fuenteDatos = fuenteDatos;
        this.auditoria = auditoria;
    }

    /** Deja todos los proyectos aceptados en estado 0 / SIN_INICIAR conservando usuarios, evaluadores y proyectos. */
    @Transactional
    public ResumenOperacionDemo reiniciarACero() {
        ConteoEliminado conteoEliminado = eliminarAsignacionesYEvaluaciones();
        int proyectosSinIniciar = contarProyectosSinIniciar();
        auditoria.registrar("DEMO_REINICIO_A_CERO", "sistema", null,
                "asignacionesEliminadas=" + conteoEliminado.asignaciones()
                        + "; evaluacionesEliminadas=" + conteoEliminado.evaluaciones(), Resultado.EXITO);
        return new ResumenOperacionDemo("Todos los proyectos quedaron en estado 0 (sin iniciar).",
                conteoEliminado.asignaciones(), conteoEliminado.evaluaciones(), proyectosSinIniciar, 0);
    }

    /**
     * Restablece los escenarios de data.sql. Es idempotente: primero deja el módulo en cero y después ejecuta el
     * script de datos de prueba (que además es repetible por sí mismo), de modo que cada llamada produce
     * exactamente el mismo estado final sin duplicar información.
     */
    @Transactional
    public ResumenOperacionDemo cargarDatosDePrueba() {
        ConteoEliminado conteoEliminado = eliminarAsignacionesYEvaluaciones();
        ejecutarScriptDeDatosDePrueba();
        int proyectosSinIniciar = contarProyectosSinIniciar();
        int asignacionesActuales = clienteJdbc.sql("SELECT count(*) FROM asignaciones").query(Integer.class).single();
        auditoria.registrar("DEMO_DATOS_PRUEBA_CARGADOS", "sistema", null,
                "asignacionesCargadas=" + asignacionesActuales, Resultado.EXITO);
        return new ResumenOperacionDemo("Se cargaron los escenarios de prueba.", conteoEliminado.asignaciones(),
                conteoEliminado.evaluaciones(), proyectosSinIniciar, asignacionesActuales);
    }

    // ---------- internos ----------

    private record ConteoEliminado(int asignaciones, int evaluaciones) {}

    private ConteoEliminado eliminarAsignacionesYEvaluaciones() {
        clienteJdbc.sql("ALTER TABLE evaluaciones DISABLE TRIGGER USER").update();
        clienteJdbc.sql("ALTER TABLE asignaciones DISABLE TRIGGER USER").update();
        int evaluacionesEliminadas = clienteJdbc.sql("DELETE FROM evaluaciones").update();
        int asignacionesEliminadas = clienteJdbc.sql("DELETE FROM asignaciones").update();
        clienteJdbc.sql("ALTER TABLE asignaciones ENABLE TRIGGER USER").update();
        clienteJdbc.sql("ALTER TABLE evaluaciones ENABLE TRIGGER USER").update();
        return new ConteoEliminado(asignacionesEliminadas, evaluacionesEliminadas);
    }

    private void ejecutarScriptDeDatosDePrueba() {
        Connection conexionDeLaTransaccion = DataSourceUtils.getConnection(fuenteDatos);
        try {
            ResourceDatabasePopulator ejecutorDeScript = new ResourceDatabasePopulator(false, false, "UTF-8",
                    new ClassPathResource(RUTA_SCRIPT_DATOS_PRUEBA));
            ejecutorDeScript.populate(conexionDeLaTransaccion);
        } finally {
            DataSourceUtils.releaseConnection(conexionDeLaTransaccion, fuenteDatos);
        }
    }

    private int contarProyectosSinIniciar() {
        return clienteJdbc.sql("SELECT count(*) FROM v_seguimiento_proyectos WHERE semaforo = 'SIN_INICIAR'")
                .query(Integer.class).single();
    }
}
