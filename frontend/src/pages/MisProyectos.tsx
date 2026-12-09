import { ClipboardList, FileText, PenLine } from 'lucide-react';
import { Link } from 'react-router-dom';
import { EvaluadorApi } from '../api/endpoints';
import { EvaluacionBadge } from '../components/Badges';
import { Alerta, Cargando, Encabezado, Tarjeta, Vacio } from '../components/ui';
import { fecha, nota } from '../format';
import { useCarga } from '../hooks';

export default function MisProyectos() {
  const { datosRecibidos: proyectosAsignados, errorDeCarga, cargando } = useCarga(() => EvaluadorApi.misProyectos(), []);
  const cantidadEvaluacionesPorTerminar = (proyectosAsignados ?? []).filter((proyecto) => proyecto.evaluacionEstado !== 'ENVIADA').length;

  return (
    <>
      <Encabezado titulo="Mis proyectos asignados"
                  descripcion="Solo ves los proyectos que te asignó el comité organizador. Tus evaluaciones son confidenciales." />
      {errorDeCarga && <Alerta tipo="error">{errorDeCarga.mensaje}</Alerta>}
      {cargando && !proyectosAsignados ? <Cargando /> : (proyectosAsignados ?? []).length === 0 ? (
        <Tarjeta><Vacio icono={<ClipboardList className="h-10 w-10" />} titulo="Aún no tienes proyectos asignados"
                        texto="Cuando el comité te asigne proyectos, aparecerán aquí." /></Tarjeta>
      ) : (
        <>
          <p className="mb-4 text-sm text-muted">Tienes <strong className="text-ink">{cantidadEvaluacionesPorTerminar}</strong> evaluación(es) por terminar de {proyectosAsignados!.length}.</p>
          <ul className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {proyectosAsignados!.map((proyecto) => (
              <li key={proyecto.proyectoId}>
                <Tarjeta className="flex h-full flex-col gap-3 p-5">
                  <div className="flex items-start justify-between gap-2">
                    <span className="font-mono text-xs text-muted">{proyecto.clave}</span>
                    <EvaluacionBadge estadoEvaluacion={proyecto.evaluacionEstado} />
                  </div>
                  <h2 className="font-semibold text-navy">{proyecto.titulo}</h2>
                  <p className="text-sm text-muted">{proyecto.categoria} · Área {proyecto.area}</p>
                  {proyecto.evaluacionEstado === 'ENVIADA'
                    ? <p className="text-sm">Calificación enviada: <strong>{nota(proyecto.calificacionPromedio)}</strong> <span className="text-muted">({fecha(proyecto.fechaEnvio)})</span></p>
                    : <p className="text-sm text-muted">Asignado el {fecha(proyecto.fechaNotificacion)}</p>}
                  <Link to={`/evaluacion/${proyecto.proyectoId}`}
                        className={`mt-auto inline-flex items-center justify-center gap-2 rounded-lg px-4 py-2 text-sm font-medium ${proyecto.evaluacionEstado === 'ENVIADA' ? 'border border-slate-300 hover:bg-slate-50' : 'bg-primary text-white hover:brightness-110'}`}>
                    {proyecto.evaluacionEstado === 'ENVIADA' ? <><FileText className="h-4 w-4" aria-hidden /> Ver mi evaluación</>
                      : <><PenLine className="h-4 w-4" aria-hidden /> {proyecto.evaluacionEstado === 'BORRADOR' ? 'Continuar borrador' : 'Evaluar proyecto'}</>}
                  </Link>
                </Tarjeta>
              </li>
            ))}
          </ul>
        </>
      )}
    </>
  );
}
