#!/usr/bin/env bash
# Casos negativos contra el backend EN EJECUCIÓN (perfil dev). No modifica datos: puede repetirse.
# Uso:  ./scripts/pruebas-negativas.sh [http://localhost:8080]
# Requiere: curl y python3. Si ya cambiaste datos de prueba desde la UI, usa antes "Cargar datos de prueba" en la app.
set -uo pipefail
URL_BASE="${1:-http://localhost:8080}"
CONTRASENA_DE_PRUEBA='Prueba#2026'
ARCHIVO_RESPUESTA="$(mktemp)"
CORRECTAS=0; FALLIDAS=0

extraer_json() { python3 -c "import sys,json; documento=json.load(sys.stdin); print(eval(sys.argv[1]))" "$1"; }
iniciar_sesion() {
  curl -s -X POST "$URL_BASE/api/auth/login" -H 'Content-Type: application/json' \
       -d "{\"email\":\"$1\",\"password\":\"$CONTRASENA_DE_PRUEBA\"}" | extraer_json "documento['token']"
}
llamar() { # llamar METODO RUTA TOKEN [cuerpo]  -> imprime el código HTTP
  local metodo="$1" ruta="$2" token="$3" cuerpo="${4:-}"
  if [ -n "$cuerpo" ]; then
    curl -s -o "$ARCHIVO_RESPUESTA" -w '%{http_code}' -X "$metodo" "$URL_BASE$ruta" -H "Authorization: Bearer $token" -H 'Content-Type: application/json' -d "$cuerpo"
  else
    curl -s -o "$ARCHIVO_RESPUESTA" -w '%{http_code}' -X "$metodo" "$URL_BASE$ruta" -H "Authorization: Bearer $token"
  fi
}
verificar() { # verificar "descripcion" esperado obtenido [texto_en_mensaje]
  local contenido_respuesta; contenido_respuesta=$(cat "$ARCHIVO_RESPUESTA")
  if [ "$2" = "$3" ] && { [ -z "${4:-}" ] || grep -q "$4" "$ARCHIVO_RESPUESTA"; }; then
    echo "  ✔ $1 (HTTP $3)"; CORRECTAS=$((CORRECTAS+1))
  else
    echo "  ✘ $1 — esperado $2, obtenido $3: $contenido_respuesta"; FALLIDAS=$((FALLIDAS+1))
  fi
}

echo "Iniciando sesión..."
TOKEN_ORGANIZADOR=$(iniciar_sesion organizador1@plataforma.test); TOKEN_EVALUADOR_UNO=$(iniciar_sesion eva01@plataforma.test)
TOKEN_EVALUADOR_DOS=$(iniciar_sesion eva02@plataforma.test);      TOKEN_ADMINISTRADOR=$(iniciar_sesion admin@plataforma.test)
[ -n "$TOKEN_ORGANIZADOR" ] && [ -n "$TOKEN_EVALUADOR_UNO" ] || { echo "No se pudo iniciar sesión. ¿Está el backend en $URL_BASE?"; exit 1; }

id_de_proyecto() { curl -s "$URL_BASE/api/seguimiento?q=$1" -H "Authorization: Bearer $TOKEN_ORGANIZADOR" | extraer_json "documento[0]['proyectoId']"; }
id_de_evaluador() { curl -s "$URL_BASE/api/proyectos/$(id_de_proyecto 26-DS-0011)/candidatos?soloAfines=false&soloDisponibles=false" \
        -H "Authorization: Bearer $TOKEN_ORGANIZADOR" | extraer_json "[candidato['evaluadorId'] for candidato in documento if candidato['nombre']=='$1'][0]"; }
PROYECTO_TI14=$(id_de_proyecto 26-TI-0014); PROYECTO_SA16=$(id_de_proyecto 26-SA-0016)
PROYECTO_TI01=$(id_de_proyecto 26-TI-0001); PROYECTO_DS03=$(id_de_proyecto 26-DS-0003)
EVALUADOR_07=$(id_de_evaluador 'Gabriela Luna Paz'); EVALUADOR_01=$(id_de_evaluador 'Ana Torres Vega')
EVALUADOR_03=$(id_de_evaluador 'Carla Mendoza Ríos'); EVALUADOR_05=$(id_de_evaluador 'Elena Vargas Cruz')

echo; echo "1) Carga máxima: 6.º proyecto para un evaluador con 5/5"
codigo=$(llamar POST /api/asignaciones "$TOKEN_ORGANIZADOR" "{\"proyectoId\":$PROYECTO_TI14,\"evaluadorId\":$EVALUADOR_07}"); verificar "Rechaza el 6.º proyecto" 409 "$codigo" "máximo de 5"
echo "2) Conflicto de interés institucional (evaluador UV → proyecto UV)"
codigo=$(llamar POST /api/asignaciones "$TOKEN_ORGANIZADOR" "{\"proyectoId\":$PROYECTO_SA16,\"evaluadorId\":$EVALUADOR_01}"); verificar "Bloquea mismo-institución" 409 "$codigo" "Conflicto de interés"
echo "3) Cuarto evaluador en un proyecto con 3/3"
codigo=$(llamar POST /api/asignaciones "$TOKEN_ORGANIZADOR" "{\"proyectoId\":$PROYECTO_TI01,\"evaluadorId\":$EVALUADOR_03}"); verificar "Rechaza el 4.º evaluador" 409 "$codigo" "3 evaluadores"
echo "4) Anti-IDOR: evaluador consulta/modifica un proyecto que no es suyo"
codigo=$(llamar GET "/api/evaluador/proyectos/$PROYECTO_TI01" "$TOKEN_EVALUADOR_UNO"); verificar "GET proyecto ajeno → 404 sin datos" 404 "$codigo" "No encontramos"
codigo=$(llamar PUT "/api/evaluador/proyectos/$PROYECTO_TI01/evaluacion" "$TOKEN_EVALUADOR_UNO" '{"calificacionPromedio":10,"observaciones":"intento"}'); verificar "PUT evaluación ajena → 404" 404 "$codigo"
codigo=$(llamar GET "/api/auditoria?accion=ACCESO_NO_AUTORIZADO" "$TOKEN_ADMINISTRADOR"); verificar "Quedó registrado en auditoría" 200 "$codigo" "ACCESO_NO_AUTORIZADO"
echo "5) Evaluación ENVIADA es inmutable"
codigo=$(llamar PUT "/api/evaluador/proyectos/$PROYECTO_TI01/evaluacion" "$TOKEN_EVALUADOR_DOS" '{"calificacionPromedio":100,"observaciones":"cambio no permitido"}'); verificar "No permite editar una evaluación enviada" 409 "$codigo" "ya fue enviada"
echo "6) Reasignar una asignación notificada sin motivo"
ASIGNACION_BRUNO=$(curl -s "$URL_BASE/api/proyectos/$PROYECTO_DS03/asignaciones" -H "Authorization: Bearer $TOKEN_ORGANIZADOR" | extraer_json "[asignacion['id'] for asignacion in documento['asignaciones'] if asignacion['evaluadorNombre']=='Bruno Salas Medina'][0]")
codigo=$(llamar POST "/api/asignaciones/$ASIGNACION_BRUNO/reasignar" "$TOKEN_ORGANIZADOR" "{\"nuevoEvaluadorId\":$EVALUADOR_05}"); verificar "Exige motivo" 400 "$codigo" "motivo"
echo "7) Roles"
codigo=$(llamar GET /api/seguimiento "$TOKEN_EVALUADOR_UNO"); verificar "Evaluador no accede al seguimiento" 403 "$codigo"
codigo=$(llamar POST /api/asignaciones "$TOKEN_ADMINISTRADOR" "{\"proyectoId\":$PROYECTO_TI14,\"evaluadorId\":$EVALUADOR_05}"); verificar "Admin no puede asignar (solo lectura)" 403 "$codigo"
echo "8) Exportación al Módulo 4 y modo demo"
codigo=$(llamar GET /api/evaluaciones/resultados-finalizados "$TOKEN_EVALUADOR_UNO"); verificar "Evaluador no accede a resultados finalizados" 403 "$codigo"
codigo=$(llamar GET /api/evaluaciones/resultados-finalizados "$TOKEN_ORGANIZADOR"); verificar "Organizador ve solo proyectos con 3 evaluaciones enviadas" 200 "$codigo" "26-TI-0001"
codigo=$(llamar POST /api/dev/reiniciar-cero "$TOKEN_ADMINISTRADOR"); verificar "Admin no puede reiniciar la demo" 403 "$codigo"

echo; echo "Resultado: $CORRECTAS correctas, $FALLIDAS con fallo."; rm -f "$ARCHIVO_RESPUESTA"; [ "$FALLIDAS" -eq 0 ]
