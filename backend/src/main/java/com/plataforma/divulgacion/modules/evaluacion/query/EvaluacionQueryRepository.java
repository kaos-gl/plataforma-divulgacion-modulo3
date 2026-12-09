package com.plataforma.divulgacion.modules.evaluacion.query;

import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.AsignacionItem;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.MiProyectoItem;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.ResultadoFinalizadoDto;
import com.plataforma.divulgacion.modules.evaluacion.dto.EvaluacionDtos.SeguimientoItem;
import java.math.BigDecimal;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Consultas de lectura (SQL 100 % parametrizado, sin concatenar valores del usuario). */
@Repository
public class EvaluacionQueryRepository {

    private static final String SEGUIMIENTO_BASE = """
            SELECT vista.proyecto_id, vista.clave, vista.titulo, vista.categoria, vista.area,
                   institucion.nombre AS institucion, vista.evaluadores_asignados, vista.asignacion_completa,
                   vista.evaluaciones_enviadas, vista.semaforo, vista.promedio_general,
                   (SELECT count(*) FROM asignaciones asignacion
                     WHERE asignacion.proyecto_id = vista.proyecto_id AND asignacion.estado = 'NOTIFICADA') AS notificados
              FROM v_seguimiento_proyectos vista
              JOIN instituciones institucion ON institucion.id = vista.institucion_id
             WHERE 1 = 1
            """;

    /** Solo proyectos con exactamente 3 evaluadores activos y las 3 evaluaciones en estado ENVIADA. */
    private static final String RESULTADOS_FINALIZADOS = """
            SELECT vista.proyecto_id, vista.clave, vista.titulo, vista.categoria, vista.area,
                   institucion.nombre AS institucion, vista.evaluaciones_enviadas,
                   vista.promedio_general AS promedio_final,
                   (SELECT array_agg(evaluacion.calificacion_promedio ORDER BY evaluacion.fecha_envio, evaluacion.id)
                      FROM asignaciones asignacion
                      JOIN evaluaciones evaluacion ON evaluacion.asignacion_id = asignacion.id
                     WHERE asignacion.proyecto_id = vista.proyecto_id
                       AND asignacion.estado IN ('ASIGNADA','NOTIFICADA')
                       AND evaluacion.estado = 'ENVIADA') AS calificaciones_individuales,
                   (SELECT max(evaluacion.fecha_envio)
                      FROM asignaciones asignacion
                      JOIN evaluaciones evaluacion ON evaluacion.asignacion_id = asignacion.id
                     WHERE asignacion.proyecto_id = vista.proyecto_id
                       AND asignacion.estado IN ('ASIGNADA','NOTIFICADA')
                       AND evaluacion.estado = 'ENVIADA') AS fecha_ultimo_envio
              FROM v_seguimiento_proyectos vista
              JOIN instituciones institucion ON institucion.id = vista.institucion_id
             WHERE vista.asignacion_completa
               AND vista.evaluaciones_enviadas = :cantidadRequerida
             ORDER BY vista.clave
            """;

    private final JdbcClient clienteJdbc;

    public EvaluacionQueryRepository(JdbcClient clienteJdbc) {
        this.clienteJdbc = clienteJdbc;
    }

    public record FiltroSeguimiento(String semaforo, String categoria, String area, String texto, Boolean completa) {}

    public List<SeguimientoItem> seguimiento(FiltroSeguimiento filtroSeguimiento) {
        StringBuilder consultaSql = new StringBuilder(SEGUIMIENTO_BASE);
        Map<String, Object> parametrosConsulta = new HashMap<>();
        if (filtroSeguimiento.semaforo() != null) {
            consultaSql.append(" AND vista.semaforo = :semaforo");
            parametrosConsulta.put("semaforo", filtroSeguimiento.semaforo());
        }
        if (filtroSeguimiento.categoria() != null) {
            consultaSql.append(" AND vista.categoria = :categoria");
            parametrosConsulta.put("categoria", filtroSeguimiento.categoria());
        }
        if (filtroSeguimiento.area() != null) {
            consultaSql.append(" AND vista.area = :area");
            parametrosConsulta.put("area", filtroSeguimiento.area());
        }
        if (filtroSeguimiento.completa() != null) {
            consultaSql.append(" AND vista.asignacion_completa = :completa");
            parametrosConsulta.put("completa", filtroSeguimiento.completa());
        }
        if (filtroSeguimiento.texto() != null) {
            consultaSql.append(" AND (lower(vista.clave) LIKE :textoBusqueda ESCAPE '\\' OR lower(vista.titulo) LIKE :textoBusqueda ESCAPE '\\')");
            parametrosConsulta.put("textoBusqueda", "%" + filtroSeguimiento.texto().toLowerCase()
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        }
        consultaSql.append(" ORDER BY vista.clave");
        return clienteJdbc.sql(consultaSql.toString()).params(parametrosConsulta)
                .query((filaResultado, numeroDeFila) -> mapearSeguimiento(filaResultado)).list();
    }

    public Optional<SeguimientoItem> seguimientoDe(Long proyectoId) {
        return clienteJdbc.sql(SEGUIMIENTO_BASE + " AND vista.proyecto_id = :proyectoId").param("proyectoId", proyectoId)
                .query((filaResultado, numeroDeFila) -> mapearSeguimiento(filaResultado)).optional();
    }

    public List<AsignacionItem> asignacionesDe(Long proyectoId) {
        return clienteJdbc.sql("""
                SELECT asignacion.id, asignacion.evaluador_id, usuario.nombre_completo,
                       institucion.nombre AS institucion, asignacion.estado,
                       evaluacion.estado AS estado_evaluacion, asignacion.fecha_asignacion,
                       asignacion.fecha_notificacion, asignacion.motivo_reasignacion, asignacion.reemplaza_a
                  FROM asignaciones asignacion
                  JOIN evaluadores evaluador ON evaluador.id = asignacion.evaluador_id
                  JOIN usuarios usuario ON usuario.id = evaluador.usuario_id
                  JOIN instituciones institucion ON institucion.id = evaluador.institucion_id
                  LEFT JOIN evaluaciones evaluacion ON evaluacion.asignacion_id = asignacion.id
                 WHERE asignacion.proyecto_id = :proyectoId
                 ORDER BY (asignacion.estado IN ('ASIGNADA','NOTIFICADA')) DESC, asignacion.fecha_asignacion, asignacion.id
                """).param("proyectoId", proyectoId).query((filaResultado, numeroDeFila) -> {
            String estadoAsignacion = filaResultado.getString("estado");
            String estadoEvaluacion = filaResultado.getString("estado_evaluacion");
            boolean asignacionActiva = "ASIGNADA".equals(estadoAsignacion) || "NOTIFICADA".equals(estadoAsignacion);
            return new AsignacionItem(filaResultado.getLong("id"), filaResultado.getLong("evaluador_id"),
                    filaResultado.getString("nombre_completo"), filaResultado.getString("institucion"),
                    estadoAsignacion, estadoEvaluacion, instante(filaResultado, "fecha_asignacion"),
                    instante(filaResultado, "fecha_notificacion"), filaResultado.getString("motivo_reasignacion"),
                    filaResultado.getObject("reemplaza_a", Long.class), asignacionActiva,
                    asignacionActiva && !"ENVIADA".equals(estadoEvaluacion));
        }).list();
    }

    /** Fila cruda de un evaluador candidato (las banderas de elegibilidad se calculan en el servicio). */
    public record CandidatoFila(Long id, String nombre, String institucion, Long institucionId,
                                List<String> categorias, List<String> areas, boolean disponible,
                                int carga, boolean yaAsignado) {}

    public List<CandidatoFila> candidatos(Long proyectoId) {
        return clienteJdbc.sql("""
                SELECT evaluador.id, usuario.nombre_completo, institucion.nombre AS institucion,
                       evaluador.institucion_id, evaluador.categorias_preferidas, evaluador.areas_preferidas,
                       evaluador.disponible,
                       (SELECT count(*) FROM asignaciones asignacion
                         WHERE asignacion.evaluador_id = evaluador.id
                           AND asignacion.estado IN ('ASIGNADA','NOTIFICADA')) AS carga,
                       EXISTS (SELECT 1 FROM asignaciones asignacion
                                WHERE asignacion.evaluador_id = evaluador.id AND asignacion.proyecto_id = :proyectoId
                                  AND asignacion.estado IN ('ASIGNADA','NOTIFICADA')) AS ya_asignado
                  FROM evaluadores evaluador
                  JOIN usuarios usuario ON usuario.id = evaluador.usuario_id AND usuario.activo
                  JOIN instituciones institucion ON institucion.id = evaluador.institucion_id
                 WHERE evaluador.confirmado
                 ORDER BY usuario.nombre_completo
                """).param("proyectoId", proyectoId).query((filaResultado, numeroDeFila) -> new CandidatoFila(
                filaResultado.getLong("id"), filaResultado.getString("nombre_completo"),
                filaResultado.getString("institucion"), filaResultado.getLong("institucion_id"),
                lista(filaResultado, "categorias_preferidas"), lista(filaResultado, "areas_preferidas"),
                filaResultado.getBoolean("disponible"), filaResultado.getInt("carga"),
                filaResultado.getBoolean("ya_asignado"))).list();
    }

    /** Solo asignaciones NOTIFICADAS del evaluador autenticado (identificado por usuario_id del token). */
    public List<MiProyectoItem> misProyectos(Long usuarioId) {
        return clienteJdbc.sql("""
                SELECT proyecto.id AS proyecto_id, asignacion.id AS asignacion_id, proyecto.clave, proyecto.titulo,
                       proyecto.categoria, proyecto.area, asignacion.fecha_notificacion,
                       evaluacion.id AS evaluacion_id, evaluacion.estado AS estado_evaluacion,
                       evaluacion.calificacion_promedio, evaluacion.fecha_actualizacion, evaluacion.fecha_envio
                  FROM asignaciones asignacion
                  JOIN evaluadores evaluador ON evaluador.id = asignacion.evaluador_id
                  JOIN proyectos proyecto ON proyecto.id = asignacion.proyecto_id
                  LEFT JOIN evaluaciones evaluacion ON evaluacion.asignacion_id = asignacion.id
                 WHERE evaluador.usuario_id = :usuarioId AND asignacion.estado = 'NOTIFICADA'
                 ORDER BY (evaluacion.estado = 'ENVIADA') NULLS FIRST, proyecto.clave
                """).param("usuarioId", usuarioId).query((filaResultado, numeroDeFila) -> new MiProyectoItem(
                filaResultado.getLong("proyecto_id"), filaResultado.getLong("asignacion_id"),
                filaResultado.getString("clave"), filaResultado.getString("titulo"),
                filaResultado.getString("categoria"), filaResultado.getString("area"),
                instante(filaResultado, "fecha_notificacion"), filaResultado.getObject("evaluacion_id", Long.class),
                filaResultado.getString("estado_evaluacion"), filaResultado.getBigDecimal("calificacion_promedio"),
                instante(filaResultado, "fecha_actualizacion"), instante(filaResultado, "fecha_envio"))).list();
    }

    /** Proyectos listos para el Módulo 4: las 3 evaluaciones ENVIADAS y su promedio final. */
    public List<ResultadoFinalizadoDto> resultadosFinalizados(int cantidadEvaluacionesRequeridas) {
        return clienteJdbc.sql(RESULTADOS_FINALIZADOS).param("cantidadRequerida", cantidadEvaluacionesRequeridas)
                .query((filaResultado, numeroDeFila) -> new ResultadoFinalizadoDto(
                        filaResultado.getLong("proyecto_id"), filaResultado.getString("clave"),
                        filaResultado.getString("titulo"), filaResultado.getString("categoria"),
                        filaResultado.getString("area"), filaResultado.getString("institucion"),
                        filaResultado.getInt("evaluaciones_enviadas"), filaResultado.getBigDecimal("promedio_final"),
                        listaDeNumeros(filaResultado, "calificaciones_individuales"),
                        instante(filaResultado, "fecha_ultimo_envio")))
                .list();
    }

    // ---------- utilidades ----------
    private static SeguimientoItem mapearSeguimiento(ResultSet filaResultado) throws SQLException {
        return new SeguimientoItem(filaResultado.getLong("proyecto_id"), filaResultado.getString("clave"),
                filaResultado.getString("titulo"), filaResultado.getString("categoria"),
                filaResultado.getString("area"), filaResultado.getString("institucion"),
                filaResultado.getInt("evaluadores_asignados"), filaResultado.getInt("notificados"),
                filaResultado.getBoolean("asignacion_completa"), filaResultado.getInt("evaluaciones_enviadas"),
                filaResultado.getString("semaforo"), filaResultado.getBigDecimal("promedio_general"));
    }

    private static Instant instante(ResultSet filaResultado, String nombreColumna) throws SQLException {
        OffsetDateTime fechaConZona = filaResultado.getObject(nombreColumna, OffsetDateTime.class);
        return fechaConZona == null ? null : fechaConZona.toInstant();
    }

    private static List<String> lista(ResultSet filaResultado, String nombreColumna) throws SQLException {
        Array arregloSql = filaResultado.getArray(nombreColumna);
        return arregloSql == null ? List.of() : List.of((String[]) arregloSql.getArray());
    }

    private static List<BigDecimal> listaDeNumeros(ResultSet filaResultado, String nombreColumna) throws SQLException {
        Array arregloSql = filaResultado.getArray(nombreColumna);
        return arregloSql == null ? List.of() : List.of((BigDecimal[]) arregloSql.getArray());
    }
}
