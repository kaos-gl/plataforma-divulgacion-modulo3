# Módulo 3 · Asignación y Evaluación de Proyectos

Plataforma segura para la gestión de eventos de divulgación científica desarrollada bajo una arquitectura de **monolito modular**, aplicando principios de seguridad desde el diseño (*Security by Design*) y defensa en profundidad (validaciones en interfaz, backend y base de datos).

**Stack:** Java 21 · Spring Boot 3.5.11 · Spring Security (JWT + RBAC) · Spring Data JPA · Flyway · PostgreSQL 17 · React 19.2.4 · TypeScript 5.9.3 · Vite · Tailwind CSS · lucide-react.

---

## 1. Requisitos previos

| Herramienta | Versión |
| :--- | :--- |
| JDK | 21 |
| Maven | 3.8.7 o superior |
| Node / npm | 22.12+ (recomendado 24.x) |
| Docker + Compose | Para PostgreSQL local y pruebas con Testcontainers |

---
## 2. Instalación y puesta en marcha

### Paso 1 · Levantar la base de datos (PostgreSQL 17.8)
```bash
./scripts/db-up.sh
```
*(Corre en segundo plano en Docker escuchando en `127.0.0.1:5433` para no interferir con instalaciones locales de PostgreSQL).*

## 2. Instalación y puesta en marcha

Todos los pasos parten de la carpeta raíz del proyecto (`plataforma/`).

### Paso 1 · Levantar la base de datos (PostgreSQL 17.8)
**Ubicación:** carpeta raíz `plataforma/`
```bash
./scripts/db-up.sh
```
*(Corre en segundo plano en Docker escuchando en `127.0.0.1:5433` para no interferir con instalaciones locales de PostgreSQL).*

### Paso 2 · Levantar el Backend (Terminal 1)
**Ubicación:** carpeta `plataforma/backend/`
Flyway aplica automáticamente el esquema (`V1__esquema_base.sql`) y carga los datos semilla (`data.sql`):
```bash
cd backend
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```
La API quedará disponible en `http://localhost:8080`.

### Paso 3 · Levantar el Frontend (Terminal 2)
**Ubicación:** carpeta `plataforma/frontend/` *(abre una nueva terminal en `plataforma/` y entra a `frontend/`)*
```bash
cd frontend
npm install
npm run dev
```
La aplicación web quedará disponible en `http://localhost:5173`. Vite redirige automáticamente `/api` al backend (`8080`), por lo que no se requiere configuración extra de CORS en desarrollo.

---

## 3. Credenciales de prueba (`dev`)

Contraseña para **todas** las cuentas: `Prueba#2026`

| Rol | Correo |
| :--- | :--- |
| **Organizador** | `organizador1@plataforma.test`, `organizador2@plataforma.test` |
| **Evaluador** | `eva01@plataforma.test` … `eva14@plataforma.test` |
| **Administrador** | `admin@plataforma.test` |

### Escenarios sembrados
| Escenario | Dónde probarlo |
| :--- | :--- |
| `26-TI-0001` **Completo** 3/3 enviadas (prom. 88.33) | Seguimiento |
| `26-TI-0002` **Pendiente** (1 enviada + 1 borrador) | Seguimiento |
| `26-DS-0003` **Sin iniciar**, 3 evaluadores notificados | Seguimiento, Reasignar (motivo obligatorio) |
| `26-CI-0004` solo 2/3 asignados, sin notificar | Panel → Asignar → Notificar |
| `eva07` tiene **5/5** proyectos | Asignarle un 6.º → rechazo (`409`) |
| `eva01` (UV) vs `26-SA-0016` (UV); `eva02` (ITO) vs `26-CE-0015` (ITO) | Conflicto institucional (`409`) |
| `eva13` no disponible · `eva14` no confirmado | No deben ofrecerse como candidatos |
| `26-TI-0017` en revisión | No aparece ni es asignable |
| `eva01` abre `/evaluacion/<id de 26-TI-0001>` | Anti-IDOR (`404` + registro en auditoría) |

---

## 4. Flujo de uso y controles de demo

### Flujo del Organizador
Cada proyecto avanza en 3 pasos visibles: **1. Seleccionar 3 evaluadores → 2. Notificar asignación → 3. Monitorear semáforo**. En *Seguimiento*, tres tarjetas (*Sin iniciar*, *Pendientes*, *Completos*) muestran el conteo en tiempo real y filtran la tabla al hacer clic.

### Controles de demo (solo en perfil `dev`)
Con el backend en perfil `dev` y sesión de **Organizador**, el menú lateral muestra dos botones con confirmación para facilitar demostraciones:

| Botón | Endpoint (`@Profile("dev")`) | Efecto |
| :--- | :--- | :--- |
| **Reiniciar a 0** | `POST /api/dev/reiniciar-cero` | Elimina asignaciones, evaluaciones y notificaciones para dejar todos los proyectos en `SIN_INICIAR` (conserva usuarios y proyectos). |
| **Cargar datos de prueba** | `POST /api/dev/cargar-datos-prueba` | Restaura de forma idempotente los escenarios precargados de `data.sql`. |

La auditoría nunca se borra (registra `DEMO_REINICIO_A_CERO` / `DEMO_DATOS_PRUEBA_CARGADOS`). Fuera del perfil `dev`, estos endpoints no existen (`404`).

---

## 5. Reglas de negocio y controles de seguridad

1. **3 evaluadores exactos:** Un proyecto solo puede notificarse cuando tiene exactamente 3 evaluadores distintos.
2. **Carga de 1 a 5 proyectos:** Asignar un 6.º proyecto a un evaluador se rechaza con HTTP `409`.
3. **Conflicto de interés:** La interfaz advierte y deshabilita; el backend y un *trigger* en PostgreSQL bloquean la operación.
4. **Confidencialidad y Anti-IDOR:** El evaluador se identifica exclusivamente mediante el token JWT. Intentar acceder a un recurso ajeno devuelve `404` genérico y registra `ACCESO_NO_AUTORIZADO` en auditoría. El juez nunca ve la institución ni los autores del proyecto.
5. **Integridad e inmutabilidad:** Una evaluación `ENVIADA` es inmutable (servicio + *trigger*). Retirar o reasignar una asignación notificada exige un motivo obligatorio (≥ 10 caracteres).
6. **Semáforo y promedio automático:** Calculados directamente en la vista `v_seguimiento_proyectos`.
7. **Errores controlados:** Formato uniforme `{timestamp, status, error, message}` en español, sin exponer trazas ni SQL.
8. **Auditoría *append-only*:** La base de datos impide `UPDATE`, `DELETE` y `TRUNCATE` sobre la bitácora.

**Seguridad transversal:** JWT HS256 (secreto ≥ 256 bits), rol y estado activo validados en BD en cada petición, contraseñas con BCrypt, bloqueo de cuenta tras 5 intentos fallidos (15 min), SQL 100% parametrizado y `open-in-view` desactivado.

**Separación de roles:**
* **ORGANIZADOR:** Asigna, notifica y monitorea el semáforo (no califica).
* **EVALUADOR:** Solo consulta y califica sus proyectos asignados y notificados.
* **ADMIN:** Consulta de auditoría y seguimiento en modo solo lectura (no opera ni califica).

---

## 6. Resumen de la API

| Método y ruta | Rol autorizado |
| :--- | :--- |
| `POST /api/auth/login` · `GET /api/auth/me` | Público · Autenticado |
| `GET /api/seguimiento?semaforo&categoria&area&q&asignacionCompleta` | ORGANIZADOR, ADMIN |
| `GET /api/proyectos/{id}/asignaciones` | ORGANIZADOR, ADMIN |
| `GET /api/proyectos/{id}/candidatos?soloAfines&soloDisponibles` | ORGANIZADOR |
| `POST /api/asignaciones` · `POST /api/proyectos/{id}/notificar` | ORGANIZADOR |
| `POST /api/asignaciones/{id}/retirar` · `…/reasignar` | ORGANIZADOR |
| `GET /api/evaluador/proyectos` · `GET /api/evaluador/proyectos/{id}` | EVALUADOR |
| `PUT /api/evaluador/proyectos/{id}/evaluacion` · `POST …/evaluacion/enviar` | EVALUADOR |
| `GET /api/evaluador/evaluaciones/{id}` | EVALUADOR (solo propia) |
| `GET /api/evaluaciones/resultados-finalizados` | ORGANIZADOR, ADMIN (salida para Módulo 4) |
| `POST /api/dev/reiniciar-cero` · `POST /api/dev/cargar-datos-prueba` | ORGANIZADOR (solo perfil `dev`) |
| `GET /api/auditoria?accion&resultado&page&size` | ADMIN |

---

## 7. Pruebas automatizadas y de seguridad

```bash
# 11 pruebas JUnit 5 + MockMvc contra PostgreSQL real (Testcontainers; requiere Docker)
cd backend && mvn test

# Casos negativos con curl contra el backend en ejecución
./scripts/pruebas-negativas.sh
```

Las pruebas validan: 6.º proyecto (`409`), conflicto institucional (`409`), 4.º evaluador (`409`), anti-IDOR (`404` + auditoría), edición de evaluación enviada (`409`), reasignación sin motivo (`400`), control de roles (`401`/`403`), exportación de resultados finalizados y controles de reinicio/recarga.

---

## 8. Estructura del proyecto

```text
plataforma/
├── backend/src/main/java/com/plataforma/divulgacion/
│   ├── shared/            # Seguridad JWT/RBAC, errores (@RestControllerAdvice) y auditoría
│   └── modules/
│       ├── identidad/     # Usuarios y login con bloqueo
│       ├── proyectos/     # Proyectos elegibles (solo lectura)
│       ├── evaluacion/    # Módulo 3 (domain, dto, query, service, web, dev)
│       └── modulo4/, modulo5/  # Reservados para integración
├── backend/src/main/resources/db/
│   ├── migration/V1__esquema_base.sql
│   └── seed/data.sql
├── frontend/src/{api, auth, components, demo, pages}
├── scripts/               # db-up, db-reset, db-psql, pruebas-negativas
└── docker-compose.yml
```

*(Opcional: para personalizar el logo del menú lateral y login, coloca `logo-planeta-sin-fondo.png` dentro de `frontend/public/`).*
