import { CheckCircle2, CircleDashed, Clock, FilePen, MailCheck, Repeat2, UserCheck, UserX, XCircle } from 'lucide-react';
import type { EstadoAsignacion, EstadoEvaluacion, Semaforo } from '../api/types';

function Chip({ clasesColor, Icono, texto }: { clasesColor: string; Icono: typeof Clock; texto: string }) {
  return (
    <span className={`inline-flex items-center gap-1.5 whitespace-nowrap rounded-full px-2.5 py-1 text-xs font-semibold ${clasesColor}`}>
      <Icono className="h-3.5 w-3.5" aria-hidden /> {texto}
    </span>
  );
}

/** Semáforo: texto + icono + color. */
export function SemaforoBadge({ valorSemaforo }: { valorSemaforo: Semaforo }) {
  if (valorSemaforo === 'COMPLETO') return <Chip clasesColor="bg-success-soft text-success" Icono={CheckCircle2} texto="Completo" />;
  if (valorSemaforo === 'PENDIENTE') return <Chip clasesColor="bg-warning-soft text-warning" Icono={Clock} texto="Pendiente" />;
  return <Chip clasesColor="bg-slate-200 text-slate-700" Icono={CircleDashed} texto="Sin iniciar" />;
}

export function EvaluacionBadge({ estadoEvaluacion }: { estadoEvaluacion: EstadoEvaluacion | null }) {
  if (estadoEvaluacion === 'ENVIADA') return <Chip clasesColor="bg-success-soft text-success" Icono={CheckCircle2} texto="Enviada" />;
  if (estadoEvaluacion === 'BORRADOR') return <Chip clasesColor="bg-warning-soft text-warning" Icono={FilePen} texto="Borrador" />;
  return <Chip clasesColor="bg-slate-200 text-slate-700" Icono={CircleDashed} texto="Sin iniciar" />;
}

export function AsignacionBadge({ estadoAsignacion }: { estadoAsignacion: EstadoAsignacion }) {
  switch (estadoAsignacion) {
    case 'NOTIFICADA': return <Chip clasesColor="bg-success-soft text-success" Icono={MailCheck} texto="Notificada" />;
    case 'ASIGNADA': return <Chip clasesColor="bg-primary-soft text-primary" Icono={UserCheck} texto="Asignada, sin notificar" />;
    case 'REASIGNADA': return <Chip clasesColor="bg-slate-200 text-slate-700" Icono={Repeat2} texto="Reasignada" />;
    default: return <Chip clasesColor="bg-danger-soft text-danger" Icono={UserX} texto="Retirada" />;
  }
}

export function ResultadoBadge({ valorResultado }: { valorResultado: 'EXITO' | 'DENEGADO' | 'ERROR' }) {
  if (valorResultado === 'EXITO') return <Chip clasesColor="bg-success-soft text-success" Icono={CheckCircle2} texto="Correcto" />;
  if (valorResultado === 'DENEGADO') return <Chip clasesColor="bg-warning-soft text-warning" Icono={Clock} texto="Denegado" />;
  return <Chip clasesColor="bg-danger-soft text-danger" Icono={XCircle} texto="Error" />;
}
