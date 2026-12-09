-- =====================================================================
-- data.sql · DATOS SEMILLA SOLO PARA DESARROLLO (perfil "dev")
-- Permite probar el Módulo 3 sin los Módulos 1 y 2.
-- Idempotente: puede ejecutarse en cada arranque sin duplicar datos.
--
-- Contraseña de TODOS los usuarios de prueba:  Prueba#2026   (BCrypt, cost 10)
--
-- Escenarios incluidos (carga por evaluador entre paréntesis):
--  · 26-TI-0001  COMPLETO    3/3 enviadas (prom. 88.33)        eva02, eva04, eva06
--  · 26-TI-0002  PENDIENTE   1/3 enviadas (+1 borrador)        eva01, eva04, eva06
--  · 26-DS-0003  SIN INICIAR 0/3, 3 evaluadores notificados    eva01, eva02, eva06
--  · 26-CI-0004  asignación incompleta (2/3, sin notificar)    eva01, eva04
--  · eva07 (UV)  tiene 5/5 proyectos  -> probar rechazo del 6.º
--  · Conflicto institucional: eva01 (UV) vs 26-TI-0001 / 26-SA-0016 (UV);
--                              eva02 (ITO) vs 26-TI-0002 / 26-CE-0015 (ITO)
--  · eva13 (no disponible) y eva14 (no confirmado) NO deben ofrecerse
--  · eva08 (UNAM) tiene proyectos propios -> prueba anti-IDOR contra eva07
--  · 26-TI-0017 está EN_REVISION -> no debe aparecer ni poder asignarse
-- =====================================================================

-- ---------- Instituciones ----------
INSERT INTO instituciones (nombre, siglas, ciudad) VALUES
 ('Universidad Veracruzana',                 'UV',      'Xalapa'),
 ('Instituto Tecnológico de Orizaba',        'ITO',     'Orizaba'),
 ('Instituto Politécnico Nacional',          'IPN',     'Ciudad de México'),
 ('Universidad Nacional Autónoma de México', 'UNAM',    'Ciudad de México'),
 ('Benemérita Universidad Autónoma de Puebla','BUAP',   'Puebla'),
 ('Tecnológico de Monterrey',                'ITESM',   'Monterrey'),
 ('CBTis 79',                                'CBTIS79', 'Orizaba'),
 ('Escuela Primaria Benito Juárez',          'EPBJ',    'Córdoba'),
 ('Escuela Secundaria Técnica 45',           'ETI45',   'Orizaba')
ON CONFLICT DO NOTHING;

-- ---------- Usuarios (password: Prueba#2026) ----------
INSERT INTO usuarios (nombre_completo, email, password_hash, rol) VALUES
 ('Administración General',  'admin@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'ADMIN'),
 ('Patricia Organizadora',   'organizador1@plataforma.test', '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'ORGANIZADOR'),
 ('Ricardo Organizador',     'organizador2@plataforma.test', '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'ORGANIZADOR'),
 ('Ana Torres Vega',         'eva01@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Bruno Salas Medina',      'eva02@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Carla Mendoza Ríos',      'eva03@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Diego Ramírez Soto',      'eva04@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Elena Vargas Cruz',       'eva05@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Fernando Ortiz Lara',     'eva06@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Gabriela Luna Paz',       'eva07@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Héctor Mora Beltrán',     'eva08@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Irene Castillo Ávila',    'eva09@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Javier Núñez Rojas',      'eva10@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Karen Domínguez Olvera',  'eva11@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Luis Herrera Campos',     'eva12@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Mariana Pineda Gil',      'eva13@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR'),
 ('Nicolás Reyes Duarte',    'eva14@plataforma.test',        '$2a$10$lBggnvrjvRnfybhHSXJCMOcBrzAh2N6FfpinZb1szNa0hmJiEmagW', 'EVALUADOR')
ON CONFLICT DO NOTHING;

-- ---------- Evaluadores ----------
INSERT INTO evaluadores (usuario_id, institucion_id, categorias_preferidas, areas_preferidas, disponible, confirmado)
SELECT u.id, i.id, v.cats, v.areas, v.disp, v.conf
  FROM (VALUES
    ('eva01@plataforma.test', 'UV',    ARRAY['Superior','Media superior'],        ARRAY['TI','DS','CI'],       TRUE,  TRUE),
    ('eva02@plataforma.test', 'ITO',   ARRAY['Superior'],                         ARRAY['TI','CI'],            TRUE,  TRUE),
    ('eva03@plataforma.test', 'IPN',   ARRAY['Superior','Media superior'],        ARRAY['SA','CE','SP'],       TRUE,  TRUE),
    ('eva04@plataforma.test', 'UNAM',  ARRAY['Superior'],                         ARRAY['CE','CI','DS'],       TRUE,  TRUE),
    ('eva05@plataforma.test', 'BUAP',  ARRAY['Superior','Media superior'],        ARRAY['SP','SA'],            TRUE,  TRUE),
    ('eva06@plataforma.test', 'ITESM', ARRAY['Superior','Media superior','Junior'], ARRAY['TI','DS','CE'],     TRUE,  TRUE),
    ('eva07@plataforma.test', 'UV',    ARRAY['Kids','Junior','Media superior'],   ARRAY['SA','CE','SP','CI'],  TRUE,  TRUE),
    ('eva08@plataforma.test', 'UNAM',  ARRAY['Kids','Junior'],                    ARRAY['TI','CI','DS','SA'],  TRUE,  TRUE),
    ('eva09@plataforma.test', 'IPN',   ARRAY['Junior','Media superior'],          ARRAY['CE','SP','TI'],       TRUE,  TRUE),
    ('eva10@plataforma.test', 'ITO',   ARRAY['Kids','Junior','Media superior'],   ARRAY['DS','SA','CI'],       TRUE,  TRUE),
    ('eva11@plataforma.test', 'BUAP',  ARRAY['Kids','Junior'],                    ARRAY['CE','SP','SA','TI'],  TRUE,  TRUE),
    ('eva12@plataforma.test', 'ITESM', ARRAY['Superior','Media superior'],        ARRAY['SA','SP','CI'],       TRUE,  TRUE),
    ('eva13@plataforma.test', 'UV',    ARRAY['Superior'],                         ARRAY['TI'],                 FALSE, TRUE),
    ('eva14@plataforma.test', 'IPN',   ARRAY['Superior'],                         ARRAY['DS'],                 TRUE,  FALSE)
  ) AS v(email, siglas, cats, areas, disp, conf)
  JOIN usuarios u ON lower(u.email) = v.email
  JOIN instituciones i ON i.siglas = v.siglas
ON CONFLICT DO NOTHING;

-- ---------- Proyectos ----------
INSERT INTO proyectos (clave, titulo, resumen, categoria, area, institucion_id, estado)
SELECT v.clave, v.titulo, v.resumen, v.cat, v.area, i.id, v.estado
  FROM (VALUES
    ('26-TI-0001','Detección de fallas en turbinas con visión por computadora','Sistema de inspección automática que identifica grietas en álabes mediante redes convolucionales.','Superior','TI','UV','ACEPTADO'),
    ('26-TI-0002','Plataforma abierta de monitoreo de calidad del aire','Red de sensores de bajo costo con tablero público de partículas PM2.5 en zonas urbanas.','Superior','TI','ITO','ACEPTADO'),
    ('26-DS-0003','Modelo predictivo de deserción escolar con datos abiertos','Análisis de factores asociados al abandono escolar con aprendizaje automático interpretable.','Superior','DS','UNAM','ACEPTADO'),
    ('26-CI-0004','Nanopartículas de plata para recubrimientos antibacterianos','Síntesis verde de nanopartículas y evaluación de su efecto en superficies hospitalarias.','Superior','CI','IPN','ACEPTADO'),
    ('26-SA-0005','Bioensayo de extractos vegetales contra hongos del café','Evaluación de extractos locales como alternativa a fungicidas sintéticos.','Superior','SA','BUAP','ACEPTADO'),
    ('26-CE-0006','Captación de agua de lluvia con sensores de bajo costo','Prototipo de cisterna inteligente que mide nivel y calidad del agua captada.','Media superior','CE','CBTIS79','ACEPTADO'),
    ('26-TI-0007','Aplicación móvil para identificar aves de Veracruz','App que reconoce aves por su canto y fotografía y aporta datos a ciencia ciudadana.','Media superior','TI','CBTIS79','ACEPTADO'),
    ('26-SP-0008','Huertos escolares y hábitos de alimentación saludable','Intervención en tres escuelas para medir cambios en el consumo de verduras.','Junior','SP','ETI45','ACEPTADO'),
    ('26-CE-0009','Robot recolector de plástico para ríos','Prototipo flotante que recolecta residuos plásticos en cauces pequeños.','Junior','CE','ETI45','ACEPTADO'),
    ('26-SA-0010','Purificador solar de agua para comunidades rurales','Destilador solar de bajo costo y su efecto en la reducción de bacterias.','Media superior','SA','CBTIS79','ACEPTADO'),
    ('26-DS-0011','¿Cuántas abejas viven en mi escuela? Conteo ciudadano','Proyecto infantil de conteo de polinizadores y análisis de datos sencillos.','Kids','DS','EPBJ','ACEPTADO'),
    ('26-CI-0012','El volcán de bicarbonato y la lluvia ácida','Experimento para comprender reacciones ácido-base y su impacto ambiental.','Kids','CI','EPBJ','ACEPTADO'),
    ('26-SP-0013','Compostaje en casa: de residuos a vida','Seguimiento del compostaje doméstico y mejora de la salud del suelo.','Kids','SP','EPBJ','ACEPTADO'),
    ('26-TI-0014','Chatbot para orientación vocacional STEM','Asistente conversacional que recomienda carreras científicas a estudiantes de secundaria.','Junior','TI','ETI45','ACEPTADO'),
    ('26-CE-0015','Biocombustible a partir de residuos de caña','Producción de bioetanol de segunda generación con bagazo de caña.','Superior','CE','ITO','ACEPTADO'),
    ('26-SA-0016','Cartografía participativa de plantas medicinales','Mapa comunitario de plantas medicinales con validación etnobotánica.','Superior','SA','UV','ACEPTADO'),
    ('26-TI-0017','Gemelo digital de invernadero (en revisión)','Proyecto aún en dictamen; no debe ser asignable.','Superior','TI','UNAM','EN_REVISION')
  ) AS v(clave, titulo, resumen, cat, area, siglas, estado)
  JOIN instituciones i ON i.siglas = v.siglas
ON CONFLICT DO NOTHING;

-- ---------- Asignaciones (se omiten si ya existe cualquier asignación proyecto+evaluador) ----------
INSERT INTO asignaciones (proyecto_id, evaluador_id, estado, fecha_notificacion, asignado_por)
SELECT p.id, e.id, v.estado,
       CASE WHEN v.estado = 'NOTIFICADA' THEN now() - interval '5 days' END,
       (SELECT id FROM usuarios WHERE lower(email) = 'organizador1@plataforma.test')
  FROM (VALUES
    ('26-TI-0001','eva02@plataforma.test','NOTIFICADA'),
    ('26-TI-0001','eva04@plataforma.test','NOTIFICADA'),
    ('26-TI-0001','eva06@plataforma.test','NOTIFICADA'),
    ('26-TI-0002','eva01@plataforma.test','NOTIFICADA'),
    ('26-TI-0002','eva04@plataforma.test','NOTIFICADA'),
    ('26-TI-0002','eva06@plataforma.test','NOTIFICADA'),
    ('26-DS-0003','eva01@plataforma.test','NOTIFICADA'),
    ('26-DS-0003','eva02@plataforma.test','NOTIFICADA'),
    ('26-DS-0003','eva06@plataforma.test','NOTIFICADA'),
    ('26-CI-0004','eva01@plataforma.test','ASIGNADA'),
    ('26-CI-0004','eva04@plataforma.test','ASIGNADA'),
    ('26-SP-0008','eva07@plataforma.test','NOTIFICADA'),
    ('26-SP-0008','eva08@plataforma.test','NOTIFICADA'),
    ('26-CE-0009','eva07@plataforma.test','ASIGNADA'),
    ('26-CE-0009','eva08@plataforma.test','NOTIFICADA'),
    ('26-DS-0011','eva07@plataforma.test','ASIGNADA'),
    ('26-CI-0012','eva07@plataforma.test','ASIGNADA'),
    ('26-SP-0013','eva07@plataforma.test','ASIGNADA')
  ) AS v(clave, email, estado)
  JOIN proyectos p    ON p.clave = v.clave
  JOIN usuarios u     ON lower(u.email) = v.email
  JOIN evaluadores e  ON e.usuario_id = u.id
 WHERE NOT EXISTS (SELECT 1 FROM asignaciones a WHERE a.proyecto_id = p.id AND a.evaluador_id = e.id);

-- ---------- Evaluaciones ----------
INSERT INTO evaluaciones (asignacion_id, calificacion_promedio, observaciones, recomendaciones, estado, fecha_envio)
SELECT a.id, v.cal, v.obs, v.rec, v.est,
       CASE WHEN v.est = 'ENVIADA' THEN now() - make_interval(days => v.dias) END
  FROM (VALUES
    ('26-TI-0001','eva02@plataforma.test', 90.00::numeric, 'Metodología sólida y resultados reproducibles.', 'Ampliar el conjunto de pruebas con otros materiales.', 'ENVIADA', 3),
    ('26-TI-0001','eva04@plataforma.test', 92.50::numeric, 'Excelente claridad en la exposición del problema.', 'Incluir análisis de costos de implementación.',  'ENVIADA', 2),
    ('26-TI-0001','eva06@plataforma.test', 82.50::numeric, 'Buen prototipo; falta validación en campo.',       'Realizar pruebas piloto en planta.',               'ENVIADA', 1),
    ('26-TI-0002','eva01@plataforma.test', 85.00::numeric, 'Diseño del tablero accesible y bien documentado.',  'Calibrar sensores contra una estación oficial.',   'ENVIADA', 2),
    ('26-TI-0002','eva04@plataforma.test', 78.00::numeric, 'Borrador: pendiente revisar la sección de datos.',  NULL,                                               'BORRADOR', 0),
    ('26-SP-0008','eva07@plataforma.test', 75.00::numeric, 'Borrador inicial de observaciones.',               NULL,                                               'BORRADOR', 0)
  ) AS v(clave, email, cal, obs, rec, est, dias)
  JOIN proyectos p    ON p.clave = v.clave
  JOIN usuarios u     ON lower(u.email) = v.email
  JOIN evaluadores e  ON e.usuario_id = u.id
  JOIN asignaciones a ON a.proyecto_id = p.id AND a.evaluador_id = e.id AND a.estado IN ('ASIGNADA','NOTIFICADA')
ON CONFLICT DO NOTHING;

-- ---------- Auditoría (marca única de carga inicial) ----------
INSERT INTO auditoria_logs (actor_id, accion, recurso, recurso_id, detalle, resultado)
SELECT NULL, 'DATOS_SEMILLA_CARGADOS', 'sistema', NULL, 'Carga inicial de datos de prueba (perfil dev).', 'EXITO'
 WHERE NOT EXISTS (SELECT 1 FROM auditoria_logs WHERE accion = 'DATOS_SEMILLA_CARGADOS');
