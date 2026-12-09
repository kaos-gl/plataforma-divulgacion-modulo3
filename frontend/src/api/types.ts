export type Rol = 'ORGANIZADOR' | 'EVALUADOR' | 'ADMIN';
export type Semaforo = 'SIN_INICIAR' | 'PENDIENTE' | 'COMPLETO';
export type EstadoAsignacion = 'ASIGNADA' | 'NOTIFICADA' | 'RETIRADA' | 'REASIGNADA';
export type EstadoEvaluacion = 'BORRADOR' | 'ENVIADA';

export const CATEGORIAS = ['Kids', 'Junior', 'Media superior', 'Superior'] as const;
export const AREAS = ['CE', 'CI', 'DS', 'SA', 'SP', 'TI'] as const;

export interface Usuario { id: number; nombre: string; email: string; rol: Rol }
export interface LoginResponse { token: string; tipo: string; expiraEnSegundos: number; usuario: Usuario }

export interface SeguimientoItem {
  proyectoId: number; clave: string; titulo: string; categoria: string; area: string; institucion: string;
  evaluadoresAsignados: number; evaluadoresNotificados: number; asignacionCompleta: boolean;
  evaluacionesEnviadas: number; semaforo: Semaforo; promedioGeneral: number | null;
}
export interface Candidato {
  evaluadorId: number; nombre: string; institucion: string; categorias: string[]; areas: string[];
  disponible: boolean; cargaActual: number; cargaMaxima: number; afinCategoria: boolean; afinArea: boolean;
  conflictoInstitucional: boolean; yaAsignado: boolean; seleccionable: boolean; motivosBloqueo: string[];
}
export interface AsignacionItem {
  id: number; evaluadorId: number; evaluadorNombre: string; evaluadorInstitucion: string;
  estado: EstadoAsignacion; evaluacionEstado: EstadoEvaluacion | null; fechaAsignacion: string;
  fechaNotificacion: string | null; motivoReasignacion: string | null; reemplazaA: number | null;
  activa: boolean; modificable: boolean;
}
export interface ProyectoAsignacionDetalle { proyecto: SeguimientoItem; resumen: string | null; asignaciones: AsignacionItem[] }

export interface MiProyectoItem {
  proyectoId: number; asignacionId: number; clave: string; titulo: string; categoria: string; area: string;
  fechaNotificacion: string | null; evaluacionId: number | null; evaluacionEstado: EstadoEvaluacion | null;
  calificacionPromedio: number | null; fechaActualizacion: string | null; fechaEnvio: string | null;
}
export interface ProyectoAutorizado { id: number; clave: string; titulo: string; categoria: string; area: string; resumen: string | null }
export interface EvaluacionDto {
  id: number; estado: EstadoEvaluacion; calificacionPromedio: number | null; observaciones: string | null;
  recomendaciones: string | null; fechaCreacion: string; fechaActualizacion: string; fechaEnvio: string | null;
}
export interface MiProyectoDetalle { asignacionId: number; proyecto: ProyectoAutorizado; evaluacion: EvaluacionDto | null; editable: boolean }
export interface EvaluacionForm { calificacionPromedio: number | null; observaciones: string; recomendaciones: string }

/** Proyecto con sus 3 evaluaciones ENVIADAS (exportación hacia el Módulo 4). */
export interface ResultadoFinalizado {
  proyectoId: number; clave: string; titulo: string; categoria: string; area: string; institucion: string;
  cantidadEvaluacionesEnviadas: number; promedioFinal: number; calificacionesIndividuales: number[];
  fechaUltimoEnvio: string | null;
}

/** Respuesta de las operaciones del modo demo (solo existe con el backend en perfil dev). */
export interface ResumenOperacionDemo {
  mensaje: string; asignacionesEliminadas: number; evaluacionesEliminadas: number;
  proyectosSinIniciar: number; asignacionesActuales: number;
}

export interface AuditoriaItem {
  id: number; actorId: number | null; actorNombre: string | null; accion: string; recurso: string;
  recursoId: string | null; detalle: string | null; resultado: 'EXITO' | 'DENEGADO' | 'ERROR';
  ipOrigen: string | null; timestamp: string;
}
export interface Pagina<T> { items: T[]; page: number; size: number; total: number }
