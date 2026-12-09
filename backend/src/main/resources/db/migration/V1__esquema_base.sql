-- =====================================================================
-- V1 · Esquema base (Módulo 3: Asignación y Evaluación de Proyectos)
-- Plataforma segura para la gestión de eventos de divulgación científica
-- PostgreSQL 17 · Gestionado por Flyway (NO editar tras aplicarse; crear V2, V3...)
--
-- Defensa en profundidad: las reglas críticas se validan en el servicio
-- (Fase 2) y TAMBIÉN aquí mediante constraints y triggers, de modo que
-- ningún bug ni acceso directo a la BD pueda violar la integridad.
--
-- Códigos SQLSTATE personalizados (el backend los traduce a HTTP 409/400):
--   AS001 conflicto de interés institucional
--   AS002 proyecto ya tiene 3 evaluadores
--   AS003 evaluador alcanzó 5 proyectos
--   AS004 evaluador no confirmado / no disponible / rol inválido
--   AS005 proyecto no está en estado ACEPTADO
--   AS006 no se puede retirar una asignación con evaluación ENVIADA
--   AS007 historial de asignaciones inmutable / estado inicial inválido
--   AS008 evaluación ENVIADA inmutable
--   AS009 evaluación sobre asignación no activa
--   AS010 auditoría append-only
-- =====================================================================

-- ---------------------------------------------------------------------
-- Catálogos / entidades compartidas (futuros Módulos 1 y 2)
-- ---------------------------------------------------------------------
CREATE TABLE instituciones (
    id      BIGSERIAL PRIMARY KEY,
    nombre  VARCHAR(200) NOT NULL,
    siglas  VARCHAR(20),
    ciudad  VARCHAR(100),
    activa  BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_instituciones_nombre UNIQUE (nombre),
    CONSTRAINT uq_instituciones_siglas UNIQUE (siglas)
);

CREATE TABLE usuarios (
    id                 BIGSERIAL PRIMARY KEY,
    nombre_completo    VARCHAR(150) NOT NULL,
    email              VARCHAR(254) NOT NULL,
    password_hash      VARCHAR(100) NOT NULL,           -- BCrypt, nunca texto plano
    rol                VARCHAR(20)  NOT NULL,
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    intentos_fallidos  INTEGER      NOT NULL DEFAULT 0,  -- bloqueo anti fuerza bruta
    bloqueado_hasta    TIMESTAMPTZ,
    creado_en          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_usuarios_rol CHECK (rol IN ('ORGANIZADOR','EVALUADOR','ADMIN')),
    CONSTRAINT ck_usuarios_intentos CHECK (intentos_fallidos >= 0)
);
CREATE UNIQUE INDEX uq_usuarios_email ON usuarios (lower(email));

CREATE TABLE proyectos (
    id             BIGSERIAL PRIMARY KEY,
    clave          VARCHAR(20)  NOT NULL,                -- ej. 26-TI-0001
    titulo         VARCHAR(250) NOT NULL,
    resumen        TEXT,
    categoria      VARCHAR(20)  NOT NULL,
    area           VARCHAR(2)   NOT NULL,
    institucion_id BIGINT       NOT NULL REFERENCES instituciones(id),
    estado         VARCHAR(20)  NOT NULL DEFAULT 'ACEPTADO',
    creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_proyectos_clave UNIQUE (clave),
    CONSTRAINT ck_proyectos_clave CHECK (clave ~ '^[0-9]{2}-(CE|CI|DS|SA|SP|TI)-[0-9]{4}$'),
    CONSTRAINT ck_proyectos_categoria CHECK (categoria IN ('Kids','Junior','Media superior','Superior')),
    CONSTRAINT ck_proyectos_area CHECK (area IN ('CE','CI','DS','SA','SP','TI')),
    CONSTRAINT ck_proyectos_estado CHECK (estado IN ('EN_REVISION','ACEPTADO','RECHAZADO'))
);
CREATE INDEX ix_proyectos_institucion ON proyectos (institucion_id);
CREATE INDEX ix_proyectos_cat_area ON proyectos (categoria, area);

-- ---------------------------------------------------------------------
-- Módulo 3
-- ---------------------------------------------------------------------
CREATE TABLE evaluadores (
    id                    BIGSERIAL PRIMARY KEY,
    usuario_id            BIGINT  NOT NULL REFERENCES usuarios(id),
    institucion_id        BIGINT  NOT NULL REFERENCES instituciones(id),
    categorias_preferidas TEXT[]  NOT NULL DEFAULT '{}',
    areas_preferidas      TEXT[]  NOT NULL DEFAULT '{}',
    disponible            BOOLEAN NOT NULL DEFAULT TRUE,
    confirmado            BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_evaluadores_usuario UNIQUE (usuario_id),
    CONSTRAINT ck_evaluadores_categorias CHECK
        (categorias_preferidas <@ ARRAY['Kids','Junior','Media superior','Superior']::text[]),
    CONSTRAINT ck_evaluadores_areas CHECK
        (areas_preferidas <@ ARRAY['CE','CI','DS','SA','SP','TI']::text[])
);
CREATE INDEX ix_evaluadores_institucion ON evaluadores (institucion_id);

CREATE TABLE asignaciones (
    id                  BIGSERIAL PRIMARY KEY,
    proyecto_id         BIGINT      NOT NULL REFERENCES proyectos(id),
    evaluador_id        BIGINT      NOT NULL REFERENCES evaluadores(id),
    estado              VARCHAR(20) NOT NULL DEFAULT 'ASIGNADA',
    motivo_reasignacion TEXT,
    fecha_asignacion    TIMESTAMPTZ NOT NULL DEFAULT now(),
    fecha_notificacion  TIMESTAMPTZ,
    fecha_actualizacion TIMESTAMPTZ NOT NULL DEFAULT now(),
    asignado_por        BIGINT      REFERENCES usuarios(id),
    reemplaza_a         BIGINT      REFERENCES asignaciones(id),
    CONSTRAINT ck_asignaciones_estado CHECK (estado IN ('ASIGNADA','NOTIFICADA','RETIRADA','REASIGNADA')),
    CONSTRAINT ck_asignaciones_notificada CHECK (estado <> 'NOTIFICADA' OR fecha_notificacion IS NOT NULL),
    -- Reasignar/retirar una asignación ya notificada exige motivo (mín. 10 caracteres)
    CONSTRAINT ck_asignaciones_motivo CHECK (
        estado NOT IN ('RETIRADA','REASIGNADA')
        OR fecha_notificacion IS NULL
        OR char_length(btrim(coalesce(motivo_reasignacion, ''))) >= 10)
);
-- Un mismo evaluador no puede estar dos veces activo en el mismo proyecto
CREATE UNIQUE INDEX uq_asignacion_activa
    ON asignaciones (proyecto_id, evaluador_id) WHERE estado IN ('ASIGNADA','NOTIFICADA');
CREATE INDEX ix_asignaciones_proyecto  ON asignaciones (proyecto_id);
CREATE INDEX ix_asignaciones_evaluador ON asignaciones (evaluador_id) WHERE estado IN ('ASIGNADA','NOTIFICADA');

CREATE TABLE evaluaciones (
    id                    BIGSERIAL PRIMARY KEY,
    asignacion_id         BIGINT        NOT NULL REFERENCES asignaciones(id),
    calificacion_promedio NUMERIC(5,2),
    observaciones         TEXT,
    recomendaciones       TEXT,
    estado                VARCHAR(10)   NOT NULL DEFAULT 'BORRADOR',
    fecha_creacion        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    fecha_actualizacion   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    fecha_envio           TIMESTAMPTZ,
    CONSTRAINT uq_evaluaciones_asignacion UNIQUE (asignacion_id),
    CONSTRAINT ck_evaluaciones_estado CHECK (estado IN ('BORRADOR','ENVIADA')),
    CONSTRAINT ck_evaluaciones_rango CHECK (calificacion_promedio IS NULL OR calificacion_promedio BETWEEN 0 AND 100),
    CONSTRAINT ck_evaluaciones_enviada_completa CHECK (
        estado = 'BORRADOR'
        OR (calificacion_promedio IS NOT NULL AND char_length(btrim(coalesce(observaciones, ''))) > 0))
);
CREATE INDEX ix_evaluaciones_estado ON evaluaciones (estado);

CREATE TABLE auditoria_logs (
    id         BIGSERIAL PRIMARY KEY,
    actor_id   BIGINT       REFERENCES usuarios(id),     -- NULL = anónimo (login fallido)
    accion     VARCHAR(60)  NOT NULL,
    recurso    VARCHAR(60)  NOT NULL,
    recurso_id VARCHAR(60),
    detalle    TEXT,
    resultado  VARCHAR(10)  NOT NULL DEFAULT 'EXITO',
    ip_origen  VARCHAR(45),
    timestamp  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_auditoria_resultado CHECK (resultado IN ('EXITO','DENEGADO','ERROR'))
);
CREATE INDEX ix_auditoria_timestamp ON auditoria_logs (timestamp DESC);
CREATE INDEX ix_auditoria_actor     ON auditoria_logs (actor_id);
CREATE INDEX ix_auditoria_accion    ON auditoria_logs (accion);

-- ---------------------------------------------------------------------
-- Triggers de integridad
-- ---------------------------------------------------------------------

-- Evaluador debe ser un usuario con rol EVALUADOR
CREATE FUNCTION fn_validar_evaluador() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM usuarios WHERE id = NEW.usuario_id AND rol = 'EVALUADOR') THEN
        RAISE EXCEPTION 'El usuario indicado no tiene el rol de evaluador.' USING ERRCODE = 'AS004';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER trg_evaluadores_rol BEFORE INSERT OR UPDATE OF usuario_id ON evaluadores
    FOR EACH ROW EXECUTE FUNCTION fn_validar_evaluador();

-- Reglas de negocio al crear una asignación (serializa por proyecto y evaluador)
CREATE FUNCTION fn_validar_nueva_asignacion() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    v_proy_inst BIGINT;  v_proy_estado VARCHAR(20);
    v_eval_inst BIGINT;  v_eval_conf BOOLEAN;  v_eval_disp BOOLEAN;
    v_total_proy INTEGER; v_total_eval INTEGER;
BEGIN
    IF NEW.estado NOT IN ('ASIGNADA','NOTIFICADA') THEN
        RAISE EXCEPTION 'Una asignación nueva debe crearse como activa.' USING ERRCODE = 'AS007';
    END IF;

    -- Orden de bloqueo fijo (proyecto -> evaluador) para evitar interbloqueos y carreras
    SELECT institucion_id, estado INTO v_proy_inst, v_proy_estado
      FROM proyectos WHERE id = NEW.proyecto_id FOR NO KEY UPDATE;
    SELECT institucion_id, confirmado, disponible INTO v_eval_inst, v_eval_conf, v_eval_disp
      FROM evaluadores WHERE id = NEW.evaluador_id FOR NO KEY UPDATE;

    IF v_proy_estado IS DISTINCT FROM 'ACEPTADO' THEN
        RAISE EXCEPTION 'Solo se pueden asignar evaluadores a proyectos aceptados.' USING ERRCODE = 'AS005';
    END IF;
    IF NOT v_eval_conf OR NOT v_eval_disp THEN
        RAISE EXCEPTION 'El evaluador no está confirmado o no se encuentra disponible.' USING ERRCODE = 'AS004';
    END IF;
    IF v_proy_inst = v_eval_inst THEN
        RAISE EXCEPTION 'Conflicto de interés: el evaluador pertenece a la misma institución del proyecto.' USING ERRCODE = 'AS001';
    END IF;

    SELECT count(*) INTO v_total_proy FROM asignaciones
     WHERE proyecto_id = NEW.proyecto_id AND estado IN ('ASIGNADA','NOTIFICADA') AND id <> NEW.id;
    IF v_total_proy >= 3 THEN
        RAISE EXCEPTION 'El proyecto ya cuenta con los 3 evaluadores requeridos.' USING ERRCODE = 'AS002';
    END IF;

    SELECT count(*) INTO v_total_eval FROM asignaciones
     WHERE evaluador_id = NEW.evaluador_id AND estado IN ('ASIGNADA','NOTIFICADA') AND id <> NEW.id;
    IF v_total_eval >= 5 THEN
        RAISE EXCEPTION 'El evaluador ya alcanzó el máximo de 5 proyectos asignados.' USING ERRCODE = 'AS003';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER trg_asignaciones_validar BEFORE INSERT ON asignaciones
    FOR EACH ROW EXECUTE FUNCTION fn_validar_nueva_asignacion();

-- Historial de asignaciones protegido
CREATE FUNCTION fn_proteger_asignacion() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        RAISE EXCEPTION 'Las asignaciones no pueden eliminarse; deben retirarse o reasignarse.' USING ERRCODE = 'AS007';
    END IF;
    IF NEW.proyecto_id <> OLD.proyecto_id OR NEW.evaluador_id <> OLD.evaluador_id THEN
        RAISE EXCEPTION 'No se puede cambiar el proyecto ni el evaluador de una asignación existente.' USING ERRCODE = 'AS007';
    END IF;
    IF OLD.estado IN ('RETIRADA','REASIGNADA') AND NEW.estado IN ('ASIGNADA','NOTIFICADA') THEN
        RAISE EXCEPTION 'Una asignación retirada no puede reactivarse; cree una nueva.' USING ERRCODE = 'AS007';
    END IF;
    IF OLD.estado IN ('ASIGNADA','NOTIFICADA') AND NEW.estado IN ('RETIRADA','REASIGNADA')
       AND EXISTS (SELECT 1 FROM evaluaciones WHERE asignacion_id = OLD.id AND estado = 'ENVIADA') THEN
        RAISE EXCEPTION 'No se puede retirar una asignación cuya evaluación ya fue enviada.' USING ERRCODE = 'AS006';
    END IF;
    NEW.fecha_actualizacion := now();
    RETURN NEW;
END $$;
CREATE TRIGGER trg_asignaciones_proteger BEFORE UPDATE OR DELETE ON asignaciones
    FOR EACH ROW EXECUTE FUNCTION fn_proteger_asignacion();

-- Evaluación ENVIADA = inmutable
CREATE FUNCTION fn_proteger_evaluacion() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NOT EXISTS (SELECT 1 FROM asignaciones WHERE id = NEW.asignacion_id AND estado IN ('ASIGNADA','NOTIFICADA')) THEN
            RAISE EXCEPTION 'Solo se puede evaluar una asignación activa.' USING ERRCODE = 'AS009';
        END IF;
        IF NEW.estado = 'ENVIADA' AND NEW.fecha_envio IS NULL THEN NEW.fecha_envio := now(); END IF;
        RETURN NEW;
    END IF;

    IF OLD.estado = 'ENVIADA' THEN
        RAISE EXCEPTION 'La evaluación ya fue enviada y no puede modificarse ni eliminarse.' USING ERRCODE = 'AS008';
    END IF;
    IF TG_OP = 'DELETE' THEN RETURN OLD; END IF;

    IF NEW.asignacion_id <> OLD.asignacion_id THEN
        RAISE EXCEPTION 'No se puede cambiar la asignación de una evaluación.' USING ERRCODE = 'AS008';
    END IF;
    IF NEW.estado = 'ENVIADA' THEN NEW.fecha_envio := now(); END IF;
    NEW.fecha_actualizacion := now();
    RETURN NEW;
END $$;
CREATE TRIGGER trg_evaluaciones_proteger BEFORE INSERT OR UPDATE OR DELETE ON evaluaciones
    FOR EACH ROW EXECUTE FUNCTION fn_proteger_evaluacion();

-- Bitácora de auditoría append-only
CREATE FUNCTION fn_auditoria_inmutable() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Los registros de auditoría no pueden modificarse ni eliminarse.' USING ERRCODE = 'AS010';
END $$;
CREATE TRIGGER trg_auditoria_row BEFORE UPDATE OR DELETE ON auditoria_logs
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();
CREATE TRIGGER trg_auditoria_truncate BEFORE TRUNCATE ON auditoria_logs
    FOR EACH STATEMENT EXECUTE FUNCTION fn_auditoria_inmutable();

-- ---------------------------------------------------------------------
-- Vistas de lectura (semáforo y carga) — la Fase 2 las consume
-- Semáforo: SIN_INICIAR = 0/3 enviadas · PENDIENTE = 1-2/3 · COMPLETO = 3/3
-- Nota: la carga MÍNIMA (1 proyecto por evaluador) no puede imponerse por
-- trigger (es un estado final deseable); se reporta con cupo_minimo_cubierto.
-- ---------------------------------------------------------------------
CREATE VIEW v_seguimiento_proyectos AS
SELECT p.id AS proyecto_id, p.clave, p.titulo, p.categoria, p.area, p.institucion_id,
       count(a.id)::int AS evaluadores_asignados,
       (count(a.id) = 3) AS asignacion_completa,
       count(e.id) FILTER (WHERE e.estado = 'ENVIADA')::int AS evaluaciones_enviadas,
       CASE count(e.id) FILTER (WHERE e.estado = 'ENVIADA')
            WHEN 0 THEN 'SIN_INICIAR' WHEN 3 THEN 'COMPLETO' ELSE 'PENDIENTE' END AS semaforo,
       round(avg(e.calificacion_promedio) FILTER (WHERE e.estado = 'ENVIADA'), 2) AS promedio_general
  FROM proyectos p
  LEFT JOIN asignaciones a ON a.proyecto_id = p.id AND a.estado IN ('ASIGNADA','NOTIFICADA')
  LEFT JOIN evaluaciones e ON e.asignacion_id = a.id
 WHERE p.estado = 'ACEPTADO'
 GROUP BY p.id;

CREATE VIEW v_carga_evaluadores AS
SELECT ev.id AS evaluador_id, ev.usuario_id, u.nombre_completo, ev.institucion_id,
       ev.disponible, ev.confirmado,
       count(a.id)::int AS proyectos_asignados,
       (5 - count(a.id))::int AS cupo_restante,
       (count(a.id) >= 1) AS cupo_minimo_cubierto
  FROM evaluadores ev
  JOIN usuarios u ON u.id = ev.usuario_id
  LEFT JOIN asignaciones a ON a.evaluador_id = ev.id AND a.estado IN ('ASIGNADA','NOTIFICADA')
 GROUP BY ev.id, u.nombre_completo;
