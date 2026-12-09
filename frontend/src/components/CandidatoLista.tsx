import { AlertTriangle, Ban, CheckCircle2, MinusCircle } from 'lucide-react';
import type { Candidato } from '../api/types';

interface PropiedadesCandidatoLista {
  candidatos: Candidato[];
  evaluadorSeleccionadoId: number | null;
  onSeleccionarEvaluador: (evaluadorId: number) => void;
}

/** Selector de evaluadores: muestra afinidad, carga x/5 y bloquea (con aviso visible) los no elegibles. */
export default function CandidatoLista({ candidatos, evaluadorSeleccionadoId, onSeleccionarEvaluador }: PropiedadesCandidatoLista) {
  if (candidatos.length === 0) {
    return <p className="rounded-xl bg-slate-100 p-4 text-sm text-muted">No hay evaluadores que coincidan con los filtros actuales.</p>;
  }
  return (
    <ul role="radiogroup" aria-label="Evaluadores disponibles" className="space-y-2">
      {candidatos.map((candidato) => {
        const estaSeleccionado = evaluadorSeleccionadoId === candidato.evaluadorId;
        const tieneCargaCompleta = candidato.cargaActual >= candidato.cargaMaxima;
        const claseCarga = tieneCargaCompleta ? 'text-danger' : candidato.cargaActual >= candidato.cargaMaxima - 1 ? 'text-warning' : 'text-success';
        return (
          <li key={candidato.evaluadorId}>
            <label className={`flex gap-3 rounded-xl border p-3 transition ${candidato.seleccionable ? 'cursor-pointer hover:border-primary' : 'cursor-not-allowed bg-slate-50 opacity-90'} ${estaSeleccionado ? 'border-primary bg-primary-soft ring-1 ring-primary' : 'border-line'}`}>
              <input
                type="radio" name="evaluador" className="mt-1 h-4 w-4 accent-primary" disabled={!candidato.seleccionable}
                checked={estaSeleccionado} onChange={() => onSeleccionarEvaluador(candidato.evaluadorId)}
              />
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <p className="font-medium text-navy">{candidato.nombre}</p>
                  <span className={`inline-flex items-center gap-1 text-xs font-semibold ${claseCarga}`}>
                    {tieneCargaCompleta ? <Ban className="h-3.5 w-3.5" aria-hidden /> : <CheckCircle2 className="h-3.5 w-3.5" aria-hidden />}
                    Carga actual {candidato.cargaActual}/{candidato.cargaMaxima}
                  </span>
                </div>
                <p className="text-xs text-muted">{candidato.institucion}</p>
                <div className="mt-1.5 flex flex-wrap gap-1.5 text-xs">
                  <span className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 ${candidato.afinCategoria ? 'bg-success-soft text-success' : 'bg-slate-200 text-slate-700'}`}>
                    {candidato.afinCategoria ? <CheckCircle2 className="h-3 w-3" aria-hidden /> : <MinusCircle className="h-3 w-3" aria-hidden />}
                    {candidato.afinCategoria ? 'Afín a la categoría' : 'Categoría no preferida'}
                  </span>
                  <span className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 ${candidato.afinArea ? 'bg-success-soft text-success' : 'bg-slate-200 text-slate-700'}`}>
                    {candidato.afinArea ? <CheckCircle2 className="h-3 w-3" aria-hidden /> : <MinusCircle className="h-3 w-3" aria-hidden />}
                    {candidato.afinArea ? 'Afín al área' : 'Área no preferida'}
                  </span>
                </div>
                {candidato.motivosBloqueo.length > 0 && (
                  <ul className="mt-2 space-y-1">
                    {candidato.motivosBloqueo.map((motivoBloqueo) => (
                      <li key={motivoBloqueo} className="flex items-start gap-1.5 rounded-md bg-danger-soft px-2 py-1 text-xs font-medium text-danger">
                        <AlertTriangle className="mt-0.5 h-3.5 w-3.5 shrink-0" aria-hidden /> {motivoBloqueo}
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </label>
          </li>
        );
      })}
    </ul>
  );
}
