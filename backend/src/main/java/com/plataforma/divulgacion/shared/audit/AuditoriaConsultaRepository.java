package com.plataforma.divulgacion.shared.audit;

import com.plataforma.divulgacion.shared.api.PaginaDto;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Lectura paginada de la bitácora (SQL de solo lectura; une con usuarios para mostrar el nombre del actor). */
@Repository
public class AuditoriaConsultaRepository {

    private final JdbcClient clienteJdbc;

    public AuditoriaConsultaRepository(JdbcClient clienteJdbc) {
        this.clienteJdbc = clienteJdbc;
    }

    public PaginaDto<AuditoriaDto> buscar(String accion, String resultado, Long actorId, int page, int size) {
        StringBuilder clausulaWhere = new StringBuilder(" WHERE 1=1");
        if (accion != null) clausulaWhere.append(" AND registro.accion = :accion");
        if (resultado != null) clausulaWhere.append(" AND registro.resultado = :resultado");
        if (actorId != null) clausulaWhere.append(" AND registro.actor_id = :actorId");

        var consultaConteo = clienteJdbc.sql("SELECT count(*) FROM auditoria_logs registro" + clausulaWhere);
        var consultaPagina = clienteJdbc.sql("""
                SELECT registro.id, registro.actor_id, actor.nombre_completo AS actor_nombre, registro.accion,
                       registro.recurso, registro.recurso_id, registro.detalle, registro.resultado,
                       registro.ip_origen, registro."timestamp" AS fecha_registro
                  FROM auditoria_logs registro LEFT JOIN usuarios actor ON actor.id = registro.actor_id
                """ + clausulaWhere
                + " ORDER BY registro.\"timestamp\" DESC, registro.id DESC LIMIT :limite OFFSET :desplazamiento");
        if (accion != null) {
            consultaConteo = consultaConteo.param("accion", accion);
            consultaPagina = consultaPagina.param("accion", accion);
        }
        if (resultado != null) {
            consultaConteo = consultaConteo.param("resultado", resultado);
            consultaPagina = consultaPagina.param("resultado", resultado);
        }
        if (actorId != null) {
            consultaConteo = consultaConteo.param("actorId", actorId);
            consultaPagina = consultaPagina.param("actorId", actorId);
        }

        long totalRegistros = consultaConteo.query(Long.class).single();
        List<AuditoriaDto> registrosDePagina = consultaPagina
                .param("limite", size).param("desplazamiento", (long) page * size)
                .query((filaResultado, numeroDeFila) -> new AuditoriaDto(
                        filaResultado.getLong("id"), (Long) filaResultado.getObject("actor_id"),
                        filaResultado.getString("actor_nombre"), filaResultado.getString("accion"),
                        filaResultado.getString("recurso"), filaResultado.getString("recurso_id"),
                        filaResultado.getString("detalle"), filaResultado.getString("resultado"),
                        filaResultado.getString("ip_origen"),
                        filaResultado.getObject("fecha_registro", OffsetDateTime.class).toInstant()))
                .list();
        return new PaginaDto<>(registrosDePagina, page, size, totalRegistros);
    }
}
