import { api } from './client';
import type {
  AuditoriaItem, Candidato, EvaluacionDto, EvaluacionForm, LoginResponse, MiProyectoDetalle, MiProyectoItem,
  Pagina, ProyectoAsignacionDetalle, ResultadoFinalizado, ResumenOperacionDemo, SeguimientoItem,
} from './types';

type ParametrosConsulta = Record<string, string | number | boolean | undefined>;

const construirCadenaDeConsulta = (parametrosConsulta: ParametrosConsulta) => {
  const parametrosUrl = new URLSearchParams();
  Object.entries(parametrosConsulta).forEach(([nombreParametro, valorParametro]) => {
    if (valorParametro !== undefined && valorParametro !== '') parametrosUrl.set(nombreParametro, String(valorParametro));
  });
  const cadenaConsulta = parametrosUrl.toString();
  return cadenaConsulta ? `?${cadenaConsulta}` : '';
};

export const AuthApi = {
  login: (correoElectronico: string, contrasena: string) =>
    api<LoginResponse>('/auth/login', { metodo: 'POST', cuerpo: { email: correoElectronico, password: contrasena }, sinAuth: true }),
};

export const OrganizadorApi = {
  seguimiento: (filtros: { semaforo?: string; categoria?: string; area?: string; q?: string; asignacionCompleta?: boolean } = {}) =>
    api<SeguimientoItem[]>(`/seguimiento${construirCadenaDeConsulta(filtros)}`),
  detalle: (proyectoId: number) => api<ProyectoAsignacionDetalle>(`/proyectos/${proyectoId}/asignaciones`),
  candidatos: (proyectoId: number, soloAfines: boolean, soloDisponibles: boolean) =>
    api<Candidato[]>(`/proyectos/${proyectoId}/candidatos${construirCadenaDeConsulta({ soloAfines, soloDisponibles })}`),
  asignar: (proyectoId: number, evaluadorId: number) =>
    api<ProyectoAsignacionDetalle>('/asignaciones', { metodo: 'POST', cuerpo: { proyectoId, evaluadorId } }),
  notificar: (proyectoId: number) =>
    api<ProyectoAsignacionDetalle>(`/proyectos/${proyectoId}/notificar`, { metodo: 'POST' }),
  retirar: (asignacionId: number, motivo: string) =>
    api<ProyectoAsignacionDetalle>(`/asignaciones/${asignacionId}/retirar`, { metodo: 'POST', cuerpo: { motivo } }),
  reasignar: (asignacionId: number, nuevoEvaluadorId: number, motivo: string) =>
    api<ProyectoAsignacionDetalle>(`/asignaciones/${asignacionId}/reasignar`, { metodo: 'POST', cuerpo: { nuevoEvaluadorId, motivo } }),
  resultadosFinalizados: () => api<ResultadoFinalizado[]>('/evaluaciones/resultados-finalizados'),
};

export const EvaluadorApi = {
  misProyectos: () => api<MiProyectoItem[]>('/evaluador/proyectos'),
  detalle: (proyectoId: number) => api<MiProyectoDetalle>(`/evaluador/proyectos/${proyectoId}`),
  guardarBorrador: (proyectoId: number, formularioEvaluacion: EvaluacionForm) =>
    api<MiProyectoDetalle>(`/evaluador/proyectos/${proyectoId}/evaluacion`, { metodo: 'PUT', cuerpo: formularioEvaluacion }),
  enviar: (proyectoId: number, formularioEvaluacion: EvaluacionForm) =>
    api<MiProyectoDetalle>(`/evaluador/proyectos/${proyectoId}/evaluacion/enviar`, { metodo: 'POST', cuerpo: formularioEvaluacion }),
  evaluacion: (evaluacionId: number) => api<EvaluacionDto>(`/evaluador/evaluaciones/${evaluacionId}`),
};

export const AdminApi = {
  auditoria: (filtros: { accion?: string; resultado?: string; page?: number; size?: number }) =>
    api<Pagina<AuditoriaItem>>(`/auditoria${construirCadenaDeConsulta(filtros)}`),
};

/** Solo funciona con el backend en perfil "dev"; en otros perfiles las rutas no existen (404). */
export const DemoApi = {
  reiniciarACero: () => api<ResumenOperacionDemo>('/dev/reiniciar-cero', { metodo: 'POST' }),
  cargarDatosDePrueba: () => api<ResumenOperacionDemo>('/dev/cargar-datos-prueba', { metodo: 'POST' }),
};
