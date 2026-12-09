package com.plataforma.divulgacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Casos negativos obligatorios del Módulo 3 contra una BD PostgreSQL real (requiere Docker).
 * Parten de los datos semilla (perfil dev). Los casos 9 a 11 cubren el cierre del módulo (exportación al Módulo 4)
 * y el modo demo; se ejecutan al final porque el reinicio a cero modifica los datos que usan los casos anteriores.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Testcontainers(disabledWithoutDocker = true)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ReglasNegocioTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> contenedorPostgres = new PostgreSQLContainer<>("postgres:17");

    private static final String CONTRASENA_DE_PRUEBA = "Prueba#2026";
    private static final String CORREO_ORGANIZADOR = "organizador1@plataforma.test";
    private static final String CORREO_ADMINISTRADOR = "admin@plataforma.test";

    @Autowired MockMvc clienteMvc;
    @Autowired JdbcClient clienteJdbc;
    @Autowired ObjectMapper serializadorJson;

    // ---------- 1. Carga máxima ----------
    @Test @Order(1)
    void rechazaElSextoProyectoDeUnEvaluador() throws Exception {
        asignar("org", "26-TI-0014", "eva07@plataforma.test")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.message", containsString("máximo de 5")))
                .andExpect(jsonPath("$.message", not(containsString("SQL"))));
    }

    // ---------- 2. Conflicto de interés institucional ----------
    @Test @Order(2)
    void bloqueaConflictoDeInteresInstitucional() throws Exception {
        asignar("org", "26-SA-0016", "eva01@plataforma.test")      // ambos de la UV
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Conflicto de interés")));
        assertThat(contarAuditoria("CONFLICTO_INTERES_BLOQUEADO")).isGreaterThanOrEqualTo(1);
    }

    // ---------- 3. Exactamente 3 evaluadores ----------
    @Test @Order(3)
    void rechazaUnCuartoEvaluador() throws Exception {
        asignar("org", "26-TI-0001", "eva03@plataforma.test")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("3 evaluadores")));
    }

    // ---------- 4. Anti-IDOR ----------
    @Test @Order(4)
    void evaluadorNoPuedeVerProyectosNiEvaluacionesAjenas() throws Exception {
        long accesosNoAutorizadosAntes = contarAuditoria("ACCESO_NO_AUTORIZADO");
        String tokenEvaluadorUno = obtenerToken("eva01@plataforma.test");
        Long proyectoAjenoId = consultarId("select id from proyectos where clave = '26-TI-0001'");
        clienteMvc.perform(get("/api/evaluador/proyectos/" + proyectoAjenoId)
                        .header("Authorization", "Bearer " + tokenEvaluadorUno))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", not(containsString("26-TI-0001"))));
        clienteMvc.perform(put("/api/evaluador/proyectos/" + proyectoAjenoId + "/evaluacion")
                        .header("Authorization", "Bearer " + tokenEvaluadorUno).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"calificacionPromedio\":10,\"observaciones\":\"intento\"}"))
                .andExpect(status().isNotFound());
        Long evaluacionAjenaId = consultarId("""
                select evaluacion.id from evaluaciones evaluacion
                  join asignaciones asignacion on asignacion.id = evaluacion.asignacion_id
                  join evaluadores evaluador on evaluador.id = asignacion.evaluador_id
                  join usuarios usuario on usuario.id = evaluador.usuario_id
                 where usuario.email = 'eva02@plataforma.test' limit 1""");
        clienteMvc.perform(get("/api/evaluador/evaluaciones/" + evaluacionAjenaId)
                        .header("Authorization", "Bearer " + tokenEvaluadorUno))
                .andExpect(status().isNotFound());
        assertThat(contarAuditoria("ACCESO_NO_AUTORIZADO")).isEqualTo(accesosNoAutorizadosAntes + 3);
    }

    // ---------- 5. Evaluación enviada = inmutable ----------
    @Test @Order(5)
    void evaluacionEnviadaNoSePuedeModificar() throws Exception {
        String tokenEvaluadorDos = obtenerToken("eva02@plataforma.test");
        Long proyectoEvaluadoId = consultarId("select id from proyectos where clave = '26-TI-0001'");
        String cuerpoSolicitud = "{\"calificacionPromedio\":100,\"observaciones\":\"cambio no permitido\",\"recomendaciones\":\"x\"}";
        clienteMvc.perform(put("/api/evaluador/proyectos/" + proyectoEvaluadoId + "/evaluacion")
                        .header("Authorization", "Bearer " + tokenEvaluadorDos)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpoSolicitud))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("ya fue enviada")));
        clienteMvc.perform(post("/api/evaluador/proyectos/" + proyectoEvaluadoId + "/evaluacion/enviar")
                        .header("Authorization", "Bearer " + tokenEvaluadorDos)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpoSolicitud))
                .andExpect(status().isConflict());
        Number calificacionGuardada = clienteJdbc.sql("""
                select evaluacion.calificacion_promedio from evaluaciones evaluacion
                  join asignaciones asignacion on asignacion.id = evaluacion.asignacion_id
                  join evaluadores evaluador on evaluador.id = asignacion.evaluador_id
                  join usuarios usuario on usuario.id = evaluador.usuario_id
                 where usuario.email = 'eva02@plataforma.test' and asignacion.proyecto_id = :proyectoId""")
                .param("proyectoId", proyectoEvaluadoId)
                .query(Number.class).single();
        assertThat(calificacionGuardada.doubleValue()).isEqualTo(90.0);
    }

    // ---------- 6. Reasignar una asignación notificada exige motivo ----------
    @Test @Order(6)
    void reasignarNotificadaSinMotivoEsRechazado() throws Exception {
        Long asignacionId = consultarId("""
                select asignacion.id from asignaciones asignacion
                  join proyectos proyecto on proyecto.id = asignacion.proyecto_id
                  join evaluadores evaluador on evaluador.id = asignacion.evaluador_id
                  join usuarios usuario on usuario.id = evaluador.usuario_id
                 where proyecto.clave = '26-DS-0003' and usuario.email = 'eva02@plataforma.test'""");
        Long nuevoEvaluadorId = consultarId("""
                select evaluador.id from evaluadores evaluador
                  join usuarios usuario on usuario.id = evaluador.usuario_id
                 where usuario.email = 'eva05@plataforma.test'""");
        clienteMvc.perform(post("/api/asignaciones/" + asignacionId + "/reasignar")
                        .header("Authorization", "Bearer " + obtenerToken(CORREO_ORGANIZADOR))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nuevoEvaluadorId\":" + nuevoEvaluadorId + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("motivo")));
    }

    // ---------- 7. Seguridad por rol ----------
    @Test @Order(7)
    void rolesYSesionSeRespetan() throws Exception {
        clienteMvc.perform(get("/api/seguimiento")).andExpect(status().isUnauthorized());
        clienteMvc.perform(get("/api/seguimiento").header("Authorization", "Bearer " + obtenerToken("eva01@plataforma.test")))
                .andExpect(status().isForbidden());
        clienteMvc.perform(get("/api/evaluador/proyectos").header("Authorization", "Bearer " + obtenerToken(CORREO_ORGANIZADOR)))
                .andExpect(status().isForbidden());
        // ADMIN solo lectura: puede ver el seguimiento pero no asignar
        clienteMvc.perform(get("/api/seguimiento").header("Authorization", "Bearer " + obtenerToken(CORREO_ADMINISTRADOR)))
                .andExpect(status().isOk());
        asignar("admin", "26-CE-0006", "eva03@plataforma.test").andExpect(status().isForbidden());
    }

    // ---------- 8. Flujo válido: reasignación con motivo ----------
    @Test @Order(8)
    void reasignarConMotivoConservaTresEvaluadoresActivos() throws Exception {
        Long asignacionId = consultarId("""
                select asignacion.id from asignaciones asignacion
                  join proyectos proyecto on proyecto.id = asignacion.proyecto_id
                  join evaluadores evaluador on evaluador.id = asignacion.evaluador_id
                  join usuarios usuario on usuario.id = evaluador.usuario_id
                 where proyecto.clave = '26-DS-0003' and usuario.email = 'eva02@plataforma.test'""");
        Long nuevoEvaluadorId = consultarId("""
                select evaluador.id from evaluadores evaluador
                  join usuarios usuario on usuario.id = evaluador.usuario_id
                 where usuario.email = 'eva05@plataforma.test'""");
        clienteMvc.perform(post("/api/asignaciones/" + asignacionId + "/reasignar")
                        .header("Authorization", "Bearer " + obtenerToken(CORREO_ORGANIZADOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nuevoEvaluadorId\":" + nuevoEvaluadorId
                                + ",\"motivo\":\"El evaluador solicitó ser relevado por agenda.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proyecto.evaluadoresAsignados").value(3));
        assertThat(contarAuditoria("ASIGNACION_REASIGNADA")).isEqualTo(1);
    }

    // ---------- 9. Cierre del módulo: exportación al Módulo 4 ----------
    @Test @Order(9)
    void resultadosFinalizadosSoloIncluyenProyectosConTresEvaluacionesEnviadas() throws Exception {
        clienteMvc.perform(get("/api/evaluaciones/resultados-finalizados")
                        .header("Authorization", "Bearer " + obtenerToken(CORREO_ORGANIZADOR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clave").value("26-TI-0001"))
                .andExpect(jsonPath("$[0].cantidadEvaluacionesEnviadas").value(3))
                .andExpect(jsonPath("$[0].promedioFinal").value(88.33))
                .andExpect(jsonPath("$[0].calificacionesIndividuales.length()").value(3));
        clienteMvc.perform(get("/api/evaluaciones/resultados-finalizados")
                        .header("Authorization", "Bearer " + obtenerToken(CORREO_ADMINISTRADOR)))
                .andExpect(status().isOk());
        clienteMvc.perform(get("/api/evaluaciones/resultados-finalizados")
                        .header("Authorization", "Bearer " + obtenerToken("eva01@plataforma.test")))
                .andExpect(status().isForbidden());
        clienteMvc.perform(get("/api/evaluaciones/resultados-finalizados")).andExpect(status().isUnauthorized());
    }

    // ---------- 10. Modo demo: reiniciar a cero ----------
    @Test @Order(10)
    void reiniciarACeroDejaTodosLosProyectosSinIniciarYConservaUsuariosYProyectos() throws Exception {
        long usuariosAntes = contarFilas("usuarios");
        long proyectosAntes = contarFilas("proyectos");
        long proyectosAceptados = consultarId("select count(*) from proyectos where estado = 'ACEPTADO'");

        // Solo el ORGANIZADOR puede usar el modo demo (ADMIN es de solo lectura; EVALUADOR solo califica lo suyo)
        clienteMvc.perform(post("/api/dev/reiniciar-cero")
                        .header("Authorization", "Bearer " + obtenerToken(CORREO_ADMINISTRADOR)))
                .andExpect(status().isForbidden());
        clienteMvc.perform(post("/api/dev/reiniciar-cero")
                        .header("Authorization", "Bearer " + obtenerToken("eva01@plataforma.test")))
                .andExpect(status().isForbidden());
        clienteMvc.perform(post("/api/dev/reiniciar-cero")).andExpect(status().isUnauthorized());

        clienteMvc.perform(post("/api/dev/reiniciar-cero")
                        .header("Authorization", "Bearer " + obtenerToken(CORREO_ORGANIZADOR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proyectosSinIniciar").value(proyectosAceptados));

        assertThat(contarFilas("asignaciones")).isZero();
        assertThat(contarFilas("evaluaciones")).isZero();
        assertThat(contarFilas("usuarios")).isEqualTo(usuariosAntes);
        assertThat(contarFilas("proyectos")).isEqualTo(proyectosAntes);
        assertThat(contarAuditoria("DEMO_REINICIO_A_CERO")).isEqualTo(1);
        assertThat(contarTriggersActivos("trg_asignaciones_proteger")).isEqualTo(1);
        assertThat(contarTriggersActivos("trg_evaluaciones_proteger")).isEqualTo(1);

        clienteMvc.perform(get("/api/evaluaciones/resultados-finalizados")
                        .header("Authorization", "Bearer " + obtenerToken(CORREO_ORGANIZADOR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- 11. Modo demo: cargar datos de prueba (idempotente) ----------
    @Test @Order(11)
    void cargarDatosDePruebaEsIdempotenteYRestauraLosEscenarios() throws Exception {
        String tokenOrganizador = obtenerToken(CORREO_ORGANIZADOR);
        clienteMvc.perform(post("/api/dev/cargar-datos-prueba").header("Authorization", "Bearer " + tokenOrganizador))
                .andExpect(status().isOk());
        long asignacionesTrasPrimeraCarga = contarFilas("asignaciones");
        long evaluacionesTrasPrimeraCarga = contarFilas("evaluaciones");
        long proyectosTrasPrimeraCarga = contarFilas("proyectos");
        long usuariosTrasPrimeraCarga = contarFilas("usuarios");
        assertThat(asignacionesTrasPrimeraCarga).isEqualTo(18);
        assertThat(evaluacionesTrasPrimeraCarga).isEqualTo(6);

        clienteMvc.perform(post("/api/dev/cargar-datos-prueba").header("Authorization", "Bearer " + tokenOrganizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asignacionesActuales").value(18));
        assertThat(contarFilas("asignaciones")).isEqualTo(asignacionesTrasPrimeraCarga);
        assertThat(contarFilas("evaluaciones")).isEqualTo(evaluacionesTrasPrimeraCarga);
        assertThat(contarFilas("proyectos")).isEqualTo(proyectosTrasPrimeraCarga);
        assertThat(contarFilas("usuarios")).isEqualTo(usuariosTrasPrimeraCarga);

        clienteMvc.perform(get("/api/evaluaciones/resultados-finalizados").header("Authorization", "Bearer " + tokenOrganizador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clave").value("26-TI-0001"));
        // Las reglas de negocio siguen vigentes tras recargar (triggers activos): un 4.º evaluador se rechaza
        asignar("org", "26-TI-0001", "eva03@plataforma.test").andExpect(status().isConflict());
    }

    // ---------- utilidades ----------
    private ResultActions asignar(String rolSolicitante, String claveProyecto, String correoEvaluador) throws Exception {
        String correoSolicitante = rolSolicitante.equals("admin") ? CORREO_ADMINISTRADOR : CORREO_ORGANIZADOR;
        Long proyectoId = consultarId("select id from proyectos where clave = '" + claveProyecto + "'");
        Long evaluadorId = consultarId("select evaluador.id from evaluadores evaluador join usuarios usuario on usuario.id = evaluador.usuario_id where usuario.email = '"
                + correoEvaluador + "'");
        return clienteMvc.perform(post("/api/asignaciones").header("Authorization", "Bearer " + obtenerToken(correoSolicitante))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"proyectoId\":" + proyectoId + ",\"evaluadorId\":" + evaluadorId + "}"));
    }

    private String obtenerToken(String correoElectronico) throws Exception {
        String cuerpoRespuestaLogin = clienteMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + correoElectronico + "\",\"password\":\"" + CONTRASENA_DE_PRUEBA + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return serializadorJson.readTree(cuerpoRespuestaLogin).get("token").asText();
    }

    private Long consultarId(String consultaSql) {
        return clienteJdbc.sql(consultaSql).query(Long.class).single();
    }

    private long contarAuditoria(String accionAuditoria) {
        return clienteJdbc.sql("select count(*) from auditoria_logs where accion = :accion").param("accion", accionAuditoria)
                .query(Long.class).single();
    }

    /** El nombre de tabla proviene siempre de constantes de esta clase de pruebas, nunca de entrada externa. */
    private long contarFilas(String nombreTabla) {
        return clienteJdbc.sql("select count(*) from " + nombreTabla).query(Long.class).single();
    }

    private long contarTriggersActivos(String nombreTrigger) {
        return clienteJdbc.sql("select count(*) from pg_trigger where tgname = :nombreTrigger and tgenabled = 'O'")
                .param("nombreTrigger", nombreTrigger).query(Long.class).single();
    }
}
