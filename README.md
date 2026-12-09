# Módulo 3 · Asignación y Evaluación de Proyectos
Plataforma segura para la gestión de eventos de divulgación científica (monolito modular).

**Stack:** Java 21 · Spring Boot 3.5.11 · Spring Security (JWT + RBAC) · Spring Data JPA · Flyway · PostgreSQL 17 · React 19.2.4 · TypeScript 5.9.3 · Vite · Tailwind CSS · lucide-react.

## 1. Requisitos
| Herramienta | Versión |
|---|---|
| JDK | 21 |
| Maven | 3.8.7 o superior |
| Node / npm | 24.x / 11.x (funciona desde Node 22.12) |
| Docker + Compose | para PostgreSQL local y para los tests con Testcontainers |

## 2. Puesta en marcha (3 terminales)
```bash
# Terminal 1 · Base de datos (PostgreSQL 17.8, solo en 127.0.0.1:5432)
./scripts/db-up.sh

# Terminal 2 · Backend (Flyway crea el esquema y data.sql carga los datos de prueba; usa 127.0.0.1:5432)
cd backend
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run        # http://localhost:8080

# Terminal 3 · Frontend
cd frontend
cp /ruta/a/logo-planeta-sin-fondo.png public/         # ver sección 6
npm install
npm run dev                                           # http://localhost:5173
```
Vite redirige `/api` al backend (puerto 8080), por lo que no hace falta configurar CORS en desarrollo.

> Si ya habías aplicado un esquema anterior (Fase 1 sola), ejecuta `./scripts/db-reset.sh`: el esquema se ajustó (`proyectos.area` ahora es `VARCHAR(2)`) y Flyway detectaría un checksum distinto.

## 3. Credenciales de prueba
Contraseña de **todas** las cuentas: `Prueba#2026`

| Rol | Correo |
|---|---|
| Organizador | `organizador1@plataforma.test`, `organizador2@plataforma.test` |
| Evaluador | `eva01@plataforma.test` … `eva14@plataforma.test` |
| Administrador | `admin@plataforma.test` |

### Escenarios sembrados
| Escenario | Dónde probarlo |
|---|---|
| `26-TI-0001` **Completo** 3/3 enviadas (prom. 88.33) | Seguimiento |
| `26-TI-0002` **Pendiente** (1 enviada + 1 borrador) | Seguimiento |
| `26-DS-0003` **Sin iniciar**, 3 evaluadores notificados | Seguimiento, Reasignar (motivo obligatorio) |
| `26-CI-0004` solo 2/3 asignados, sin notificar | Panel → Asignar → Notificar |
| `eva07` tiene **5/5** proyectos | Asignarle un 6.º → rechazo |
| `eva01` (UV) vs `26-SA-0016` (UV); `eva02` (ITO) vs `26-CE-0015` (ITO) | Conflicto institucional |
| `eva13` no disponible · `eva14` no confirmado | No deben ofrecerse |
| `26-TI-0017` en revisión | No aparece ni es asignable |
| `eva01` abre `/evaluacion/<id de 26-TI-0001>` | Anti-IDOR (404 + auditoría) |

## 3b. Modo demo (solo desarrollo)
Con el backend en perfil `dev` y sesión de **Organizador**, el menú lateral muestra dos botones discretos con confirmación:

| Botón | Endpoint (`@Profile("dev")`) | Efecto |
|---|---|---|
| **Reiniciar a 0** | `POST /api/dev/reiniciar-cero` | Elimina asignaciones, evaluaciones y notificaciones (la notificación vive en la asignación). Todos los proyectos quedan en 0 / SIN_INICIAR; usuarios y proyectos se conservan. |
| **Cargar datos de prueba** | `POST /api/dev/cargar-datos-prueba` | Deja el módulo en cero y vuelve a ejecutar `data.sql`: cada llamada produce el mismo estado (idempotente). |

Las pantallas se refrescan solas. Los triggers que protegen el historial se desactivan **solo dentro de la transacción del reinicio** y se reactivan antes de confirmar; la auditoría nunca se borra (queda `DEMO_REINICIO_A_CERO` / `DEMO_DATOS_PRUEBA_CARGADOS`). Fuera del perfil `dev` estas rutas no existen (404) y los botones no se compilan. Solo el ORGANIZADOR puede usarlas.

## 3c. Flujo del Organizador
Cada proyecto avanza en 3 pasos: **1. Seleccionar 3 evaluadores → 2. Notificar asignación → 3. Monitorear semáforo**. El panel muestra el siguiente paso de cada proyecto con un solo botón. En *Seguimiento*, tres tarjetas (*Sin iniciar*, *Pendientes*, *Completos*) muestran el conteo real y filtran la tabla al hacer clic.

## 4. Reglas implementadas (backend + UI + BD)
1. **3 evaluadores exactos**: un proyecto solo se puede notificar con exactamente 3 distintos.
2. **Carga 1–5**: el 6.º proyecto se rechaza con HTTP 409. (El mínimo de 1 se reporta en `v_carga_evaluadores`; no se puede imponer como restricción.)
3. **Conflicto de interés**: UI advierte y deshabilita; backend y trigger de BD bloquean.
4. **Anti-IDOR**: el evaluador se identifica por el token, nunca por parámetros; recurso ajeno ⇒ 404 genérico + registro `ACCESO_NO_AUTORIZADO`.
5. **Integridad**: evaluación `ENVIADA` inmutable (servicio + trigger); reasignar/retirar una asignación notificada exige motivo (≥10 caracteres) y modal de confirmación.
6. **Semáforo y promedio** calculados en la vista `v_seguimiento_proyectos`.
7. **Errores** siempre `{timestamp, status, error, message}` en español, sin trazas ni SQL.
8. **Auditoría append-only** (la BD impide UPDATE/DELETE/TRUNCATE): asignación, notificación, retiro, reasignación, envío, rechazos e intentos no autorizados, login.

Seguridad adicional: JWT HS256 firmado (secreto ≥ 256 bits obligatorio), rol y estado activo leídos de la BD en cada petición, BCrypt, bloqueo de cuenta tras 5 intentos fallidos (15 min), mensajes de login que no revelan si el correo existe, CORS por lista blanca, cabeceras de seguridad, SQL 100 % parametrizado, validación de entrada, `open-in-view` desactivado.
Roles: **ORGANIZADOR** asigna y ve seguimiento (no califica) · **EVALUADOR** solo lo suyo · **ADMIN** lectura y auditoría (no opera ni califica).

## 5. API (resumen)
| Método y ruta | Rol |
|---|---|
| `POST /api/auth/login` · `GET /api/auth/me` | público · autenticado |
| `GET /api/seguimiento?semaforo&categoria&area&q&asignacionCompleta` | ORGANIZADOR, ADMIN |
| `GET /api/proyectos/{id}/asignaciones` | ORGANIZADOR, ADMIN |
| `GET /api/proyectos/{id}/candidatos?soloAfines&soloDisponibles` | ORGANIZADOR |
| `POST /api/asignaciones` · `POST /api/proyectos/{id}/notificar` | ORGANIZADOR |
| `POST /api/asignaciones/{id}/retirar` · `…/reasignar` | ORGANIZADOR |
| `GET /api/evaluador/proyectos` · `GET /api/evaluador/proyectos/{id}` | EVALUADOR |
| `PUT /api/evaluador/proyectos/{id}/evaluacion` (borrador) · `POST …/evaluacion/enviar` | EVALUADOR |
| `GET /api/evaluador/evaluaciones/{id}` | EVALUADOR (solo propia) |
| `GET /api/evaluaciones/resultados-finalizados` | ORGANIZADOR, ADMIN (solo proyectos con 3 evaluaciones ENVIADAS + promedio final, para el Módulo 4) |
| `POST /api/dev/reiniciar-cero` · `POST /api/dev/cargar-datos-prueba` | ORGANIZADOR, solo perfil `dev` |
| `GET /api/auditoria?accion&resultado&page&size` | ADMIN |

El evaluador solo ve un proyecto cuando el organizador **notifica** la asignación completa. No se le muestran institución ni autores.

## 6. Logo
Copia `logo-planeta-sin-fondo.png` en `frontend/public/`. Se usa en el menú lateral, el login y el favicon. Si falta, se muestra un icono de respaldo.

## 7. Pruebas
```bash
# JUnit + MockMvc contra PostgreSQL real (Testcontainers; requiere Docker)
cd backend && mvn test

# Casos negativos con curl contra el backend en ejecución
./scripts/pruebas-negativas.sh            # opcional: ./scripts/pruebas-negativas.sh http://localhost:8080
```
Cubren: (1) 6.º proyecto → 409, (2) conflicto institucional → 409, (3) 4.º evaluador → 409, (4) anti-IDOR → 404 + auditoría, (5) editar evaluación enviada → 409, (6) reasignar sin motivo → 400, (7) roles y sesión (401/403, ADMIN sin escritura) y un flujo válido de reasignación con motivo.

## 8. Estructura
```
backend/src/main/java/com/plataforma/divulgacion
├── shared/            seguridad JWT/RBAC, errores (@RestControllerAdvice), auditoría, configuración
└── modules/
    ├── identidad/     (Módulo 1) usuarios, login con bloqueo
    ├── proyectos/     (Módulo 2) proyectos (solo lectura aquí)
    ├── evaluacion/    (Módulo 3) domain · dto · query · service · web
    └── modulo4/, modulo5/   reservados
backend/src/main/resources/db/{migration/V1__esquema_base.sql, seed/data.sql}
frontend/src/{api, auth, components, pages}
scripts/               db-up · db-reset · db-psql · pruebas-negativas
```

## 9. Producción
Sin el perfil `dev` no hay datos semilla ni secretos por defecto. Define `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 48`) y `CORS_ALLOWED_ORIGINS`; sirve el frontend (`npm run build` → `dist/`) detrás de HTTPS y de un proxy que enrute `/api` al backend. Usa un usuario de BD con permisos mínimos para la aplicación distinto del que ejecuta Flyway.

## 10. Nomenclatura
Todo el código (Java, TypeScript, scripts) usa nombres descriptivos del dominio (`evaluacionProyecto`, `proyectoSeleccionado`, `filtroEstadoSemaforo`…). No se usan nombres genéricos (`x`, `i`, `e`, `res`, `data`, `item`, `temp`, `val`, `obj`), tampoco en lambdas, `.map()`, `.filter()` ni `catch`.

## 11. Estado de verificación
- **Frontend**: `tsc --noEmit` y `vite build` sin errores.
- **SQL**: esquema V1, `data.sql` (dos cargas seguidas), reinicio a cero con triggers y consulta de resultados finalizados probados en PostgreSQL real.
- **Backend Java**: sintaxis validada con `javac`; **no se pudo ejecutar `mvn test`** en el entorno de generación (sin acceso a Maven Central). Se agregaron 3 pruebas a `ReglasNegocioTest` (casos 9–11: resultados finalizados, reinicio a cero, recarga idempotente) que se ejecutan al final del orden. Si Maven reporta algo al primer intento, es lo primero a revisar.
