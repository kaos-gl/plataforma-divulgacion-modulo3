import type { LoginResponse, Usuario } from './types';

const URL_BASE_API = (import.meta.env.VITE_API_URL as string | undefined) ?? '';
const CLAVE_SESION_ALMACENADA = 'pdc.sesion';

export class ApiError extends Error {
  readonly codigoEstadoHttp: number;
  constructor(codigoEstadoHttp: number, mensajeParaUsuario: string) {
    super(mensajeParaUsuario);
    this.codigoEstadoHttp = codigoEstadoHttp;
  }
}

interface SesionAlmacenada { token: string; usuario: Usuario; expiraEn: number }

/** La sesión vive en sessionStorage (se borra al cerrar la pestaña). El token expira en el servidor. */
export function leerSesion(): SesionAlmacenada | null {
  try {
    const sesionSerializada = sessionStorage.getItem(CLAVE_SESION_ALMACENADA);
    if (!sesionSerializada) return null;
    const sesionLeida = JSON.parse(sesionSerializada) as SesionAlmacenada;
    if (!sesionLeida.token || Date.now() >= sesionLeida.expiraEn) {
      sessionStorage.removeItem(CLAVE_SESION_ALMACENADA);
      return null;
    }
    return sesionLeida;
  } catch {
    return null;
  }
}

export function guardarSesion(respuestaLogin: LoginResponse) {
  const sesionNueva: SesionAlmacenada = {
    token: respuestaLogin.token,
    usuario: respuestaLogin.usuario,
    expiraEn: Date.now() + respuestaLogin.expiraEnSegundos * 1000,
  };
  sessionStorage.setItem(CLAVE_SESION_ALMACENADA, JSON.stringify(sesionNueva));
}

export function borrarSesion() {
  sessionStorage.removeItem(CLAVE_SESION_ALMACENADA);
}

let accionAlExpirarSesion: (() => void) | null = null;
export function alSesionExpirada(nuevaAccionAlExpirar: (() => void) | null) {
  accionAlExpirarSesion = nuevaAccionAlExpirar;
}

const MENSAJES_POR_ESTADO_HTTP: Record<number, string> = {
  400: 'Revisa los datos capturados e inténtalo de nuevo.',
  401: 'Tu sesión no es válida o expiró. Inicia sesión de nuevo.',
  403: 'No tienes permiso para realizar esta acción.',
  404: 'No encontramos lo que buscabas.',
  409: 'La operación no cumple las reglas del proceso.',
  429: 'Demasiados intentos. Espera unos minutos.',
};

interface OpcionesPeticion { metodo?: string; cuerpo?: unknown; sinAuth?: boolean }

export async function api<TipoRespuesta>(ruta: string, opciones: OpcionesPeticion = {}): Promise<TipoRespuesta> {
  const cabecerasPeticion: Record<string, string> = { Accept: 'application/json' };
  const sesionActual = leerSesion();
  if (sesionActual && !opciones.sinAuth) cabecerasPeticion.Authorization = `Bearer ${sesionActual.token}`;
  if (opciones.cuerpo !== undefined) cabecerasPeticion['Content-Type'] = 'application/json';

  let respuestaHttp: Response;
  try {
    respuestaHttp = await fetch(`${URL_BASE_API}/api${ruta}`, {
      method: opciones.metodo ?? 'GET',
      headers: cabecerasPeticion,
      body: opciones.cuerpo !== undefined ? JSON.stringify(opciones.cuerpo) : undefined,
    });
  } catch {
    throw new ApiError(0, 'No pudimos conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.');
  }

  let cuerpoRespuesta: unknown = null;
  try {
    cuerpoRespuesta = await respuestaHttp.json();
  } catch {
    /* respuesta sin cuerpo */
  }

  if (!respuestaHttp.ok) {
    if (respuestaHttp.status === 401 && !opciones.sinAuth) accionAlExpirarSesion?.();
    const mensajeDelServidor = (cuerpoRespuesta as { message?: string } | null)?.message;
    throw new ApiError(
      respuestaHttp.status,
      mensajeDelServidor ?? MENSAJES_POR_ESTADO_HTTP[respuestaHttp.status] ?? 'Ocurrió un problema inesperado. Inténtalo más tarde.',
    );
  }
  return cuerpoRespuesta as TipoRespuesta;
}

export const mensajeDe = (errorCapturado: unknown) =>
  errorCapturado instanceof ApiError ? errorCapturado.message : 'Ocurrió un problema inesperado. Inténtalo más tarde.';
