import { CheckCircle2, ChevronRight, Circle, CircleDot } from 'lucide-react';
import type { SeguimientoItem } from '../api/types';

export const EVALUADORES_REQUERIDOS = 3;

/** 1 = seleccionar evaluadores · 2 = notificar · 3 = monitorear semáforo · 4 = proceso completado. */
export function determinarPasoActual(proyecto: SeguimientoItem): 1 | 2 | 3 | 4 {
  if (proyecto.evaluadoresAsignados < EVALUADORES_REQUERIDOS) return 1;
  if (proyecto.evaluadoresNotificados < EVALUADORES_REQUERIDOS) return 2;
  if (proyecto.semaforo !== 'COMPLETO') return 3;
  return 4;
}

interface DefinicionPaso { numero: 1 | 2 | 3; titulo: string; descripcion: string }

function describirPasos(proyecto: SeguimientoItem): DefinicionPaso[] {
  const { evaluadoresAsignados, evaluadoresNotificados, evaluacionesEnviadas } = proyecto;
  const descripcionNotificar = evaluadoresNotificados >= EVALUADORES_REQUERIDOS
    ? 'Evaluadores notificados'
    : evaluadoresAsignados >= EVALUADORES_REQUERIDOS ? 'Listo para notificar' : 'Se habilita con el paso 1';
  const descripcionMonitoreo = evaluadoresNotificados >= EVALUADORES_REQUERIDOS
    ? `${evaluacionesEnviadas}/${EVALUADORES_REQUERIDOS} evaluaciones enviadas`
    : 'Se habilita con el paso 2';
  return [
    { numero: 1, titulo: '1. Seleccionar 3 evaluadores', descripcion: `${evaluadoresAsignados}/${EVALUADORES_REQUERIDOS} asignados` },
    { numero: 2, titulo: '2. Notificar asignación', descripcion: descripcionNotificar },
    { numero: 3, titulo: '3. Monitorear semáforo', descripcion: descripcionMonitoreo },
  ];
}

/** Barra visual de 3 pasos para la gestión de cada proyecto. */
export default function PasosAsignacion({ proyecto }: { proyecto: SeguimientoItem }) {
  const pasoActual = determinarPasoActual(proyecto);
  return (
    <nav aria-label="Pasos de la gestión del proyecto">
      <ol className="flex flex-col gap-2 sm:flex-row sm:items-stretch">
        {describirPasos(proyecto).map((paso, posicionDelPaso) => {
          const estaCompletado = paso.numero < pasoActual;
          const esPasoActual = paso.numero === pasoActual;
          const Icono = estaCompletado ? CheckCircle2 : esPasoActual ? CircleDot : Circle;
          const clasesPaso = estaCompletado
            ? 'border-success/30 bg-success-soft text-success'
            : esPasoActual ? 'border-primary bg-primary-soft text-primary ring-1 ring-primary' : 'border-line bg-white text-muted';
          return (
            <li key={paso.numero} className="flex flex-1 items-center gap-2" aria-current={esPasoActual ? 'step' : undefined}>
              <div className={`flex flex-1 items-start gap-3 rounded-xl border p-3 ${clasesPaso}`}>
                <Icono className="mt-0.5 h-5 w-5 shrink-0" aria-hidden />
                <div>
                  <p className="text-sm font-semibold">{paso.titulo}</p>
                  <p className="text-xs opacity-90">{paso.descripcion}</p>
                </div>
              </div>
              {posicionDelPaso < 2 && <ChevronRight className="hidden h-5 w-5 shrink-0 text-slate-400 sm:block" aria-hidden />}
            </li>
          );
        })}
      </ol>
    </nav>
  );
}
