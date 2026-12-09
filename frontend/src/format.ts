const formateadorFechaHora = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium', timeStyle: 'short' });
export const fecha = (fechaIso: string | null | undefined) => (fechaIso ? formateadorFechaHora.format(new Date(fechaIso)) : '—');
export const nota = (calificacion: number | null | undefined) =>
  calificacion === null || calificacion === undefined ? '—' : Number(calificacion).toFixed(2);
