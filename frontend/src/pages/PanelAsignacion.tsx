import { CheckCircle2, Clock, Eye, MailCheck, Search, UserPlus, Activity } from 'lucide-react';
import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { OrganizadorApi } from '../api/endpoints';
import { AREAS, CATEGORIAS, type SeguimientoItem } from '../api/types';
import AsignarModal from '../components/AsignarModal';
import NotificarModal from '../components/NotificarModal';
import { determinarPasoActual, EVALUADORES_REQUERIDOS } from '../components/PasosAsignacion';
import { Alerta, Boton, Cargando, claseCabeceraTabla, claseCampo, Encabezado, Tarjeta, Vacio } from '../components/ui';
import { useCarga } from '../hooks';

type FiltroEstadoAsignacion = 'todos' | 'incompletos' | 'completos';
const ENCABEZADOS_TABLA = ['Clave', 'Proyecto', 'Categoría', 'Área', 'Avance', 'Siguiente paso'];

export default function PanelAsignacion() {
  const { datosRecibidos: proyectosAceptados, errorDeCarga, cargando, recargar } = useCarga(() => OrganizadorApi.seguimiento(), []);
  const [textoBusqueda, setTextoBusqueda] = useState('');
  const [filtroCategoria, setFiltroCategoria] = useState('');
  const [filtroArea, setFiltroArea] = useState('');
  const [filtroEstadoAsignacion, setFiltroEstadoAsignacion] = useState<FiltroEstadoAsignacion>('todos');
  const [proyectoParaAsignar, setProyectoParaAsignar] = useState<SeguimientoItem | null>(null);
  const [proyectoParaNotificar, setProyectoParaNotificar] = useState<SeguimientoItem | null>(null);

  const proyectosFiltrados = useMemo(() => (proyectosAceptados ?? []).filter((proyecto) =>
    (!filtroCategoria || proyecto.categoria === filtroCategoria)
    && (!filtroArea || proyecto.area === filtroArea)
    && (filtroEstadoAsignacion === 'todos' || (filtroEstadoAsignacion === 'completos') === proyecto.asignacionCompleta)
    && (!textoBusqueda || `${proyecto.clave} ${proyecto.titulo} ${proyecto.institucion}`.toLowerCase().includes(textoBusqueda.toLowerCase()))),
  [proyectosAceptados, textoBusqueda, filtroCategoria, filtroArea, filtroEstadoAsignacion]);

  const cantidadProyectosIncompletos = (proyectosAceptados ?? []).filter((proyecto) => !proyecto.asignacionCompleta).length;

  function renderizarSiguientePaso(proyecto: SeguimientoItem) {
    const pasoActual = determinarPasoActual(proyecto);
    if (pasoActual === 1) {
      return <Boton onClick={() => setProyectoParaAsignar(proyecto)} className="!px-3 !py-1.5"><UserPlus className="h-4 w-4" aria-hidden /> Seleccionar evaluadores</Boton>;
    }
    if (pasoActual === 2) {
      return <Boton onClick={() => setProyectoParaNotificar(proyecto)} className="!px-3 !py-1.5"><MailCheck className="h-4 w-4" aria-hidden /> Notificar asignación</Boton>;
    }
    return (
      <Link to="/seguimiento" className="inline-flex items-center gap-1.5 rounded-lg bg-success-soft px-3 py-1.5 text-sm font-medium text-success">
        <Activity className="h-4 w-4" aria-hidden /> {pasoActual === 3 ? 'Monitorear semáforo' : 'Proceso completo'}
      </Link>
    );
  }

  return (
    <>
      <Encabezado titulo="Panel de asignación"
                  descripcion="Cada proyecto avanza en 3 pasos: seleccionar 3 evaluadores, notificar la asignación y monitorear el semáforo. Los evaluadores deben ser de instituciones distintas a la del proyecto." />
      {errorDeCarga && <Alerta tipo="error">{errorDeCarga.mensaje}</Alerta>}
      {proyectosAceptados && (
        <p className="mb-4 flex items-center gap-2 text-sm text-muted">
          {cantidadProyectosIncompletos > 0
            ? <><Clock className="h-4 w-4 text-warning" aria-hidden /> <span><strong className="text-ink">{cantidadProyectosIncompletos}</strong> proyectos aún necesitan evaluadores.</span></>
            : <><CheckCircle2 className="h-4 w-4 text-success" aria-hidden /> Todos los proyectos tienen sus {EVALUADORES_REQUERIDOS} evaluadores.</>}
        </p>
      )}

      <Tarjeta className="mb-4 p-4">
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="relative sm:col-span-2 lg:col-span-1">
            <label htmlFor="buscar-proyecto" className="sr-only">Buscar proyecto</label>
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" aria-hidden />
            <input id="buscar-proyecto" className={`${claseCampo} pl-9`} placeholder="Buscar por clave, título o institución" value={textoBusqueda}
                   onChange={(eventoCambio) => setTextoBusqueda(eventoCambio.target.value)} />
          </div>
          <div>
            <label htmlFor="filtro-categoria" className="sr-only">Categoría</label>
            <select id="filtro-categoria" className={claseCampo} value={filtroCategoria} onChange={(eventoCambio) => setFiltroCategoria(eventoCambio.target.value)}>
              <option value="">Todas las categorías</option>{CATEGORIAS.map((categoria) => <option key={categoria}>{categoria}</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="filtro-area" className="sr-only">Área</label>
            <select id="filtro-area" className={claseCampo} value={filtroArea} onChange={(eventoCambio) => setFiltroArea(eventoCambio.target.value)}>
              <option value="">Todas las áreas</option>{AREAS.map((area) => <option key={area} value={area}>Área {area}</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="filtro-estado-asignacion" className="sr-only">Estado de la asignación</label>
            <select id="filtro-estado-asignacion" className={claseCampo} value={filtroEstadoAsignacion}
                    onChange={(eventoCambio) => setFiltroEstadoAsignacion(eventoCambio.target.value as FiltroEstadoAsignacion)}>
              <option value="todos">Toda asignación</option><option value="incompletos">Faltan evaluadores</option><option value="completos">Asignación completa</option>
            </select>
          </div>
        </div>
      </Tarjeta>

      <Tarjeta className="overflow-hidden">
        {cargando && !proyectosAceptados ? <Cargando texto="Cargando proyectos…" /> : proyectosFiltrados.length === 0 ? (
          <Vacio icono={<Search className="h-8 w-8" />} titulo="No hay proyectos con esos filtros" texto="Prueba cambiando la búsqueda o quitando algún filtro." />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[860px] text-left text-sm">
              <caption className="sr-only">Proyectos aceptados pendientes de asignación</caption>
              <thead className={claseCabeceraTabla}>
                <tr>{ENCABEZADOS_TABLA.map((encabezado) => <th key={encabezado} scope="col" className="px-4 py-3">{encabezado}</th>)}<th scope="col" className="px-4 py-3"><span className="sr-only">Detalle</span></th></tr>
              </thead>
              <tbody className="divide-y divide-line">
                {proyectosFiltrados.map((proyecto) => (
                  <tr key={proyecto.proyectoId} className="hover:bg-slate-50">
                    <td className="whitespace-nowrap px-4 py-3 font-mono text-xs">{proyecto.clave}</td>
                    <td className="px-4 py-3"><p className="font-medium text-navy">{proyecto.titulo}</p><p className="text-xs text-muted">{proyecto.institucion}</p></td>
                    <td className="px-4 py-3">{proyecto.categoria}</td>
                    <td className="px-4 py-3">{proyecto.area}</td>
                    <td className="px-4 py-3">
                      <span className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-semibold ${proyecto.asignacionCompleta ? 'bg-success-soft text-success' : 'bg-warning-soft text-warning'}`}>
                        {proyecto.asignacionCompleta ? <CheckCircle2 className="h-3.5 w-3.5" aria-hidden /> : <Clock className="h-3.5 w-3.5" aria-hidden />}
                        {proyecto.evaluadoresAsignados}/{EVALUADORES_REQUERIDOS} evaluadores
                      </span>
                    </td>
                    <td className="px-4 py-3">{renderizarSiguientePaso(proyecto)}</td>
                    <td className="px-4 py-3">
                      <Link to={`/asignaciones/${proyecto.proyectoId}`} className="inline-flex items-center gap-1.5 text-sm font-medium text-primary hover:underline"><Eye className="h-4 w-4" aria-hidden /> Gestionar</Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Tarjeta>

      {proyectoParaAsignar && (
        <AsignarModal proyecto={proyectoParaAsignar} onCerrar={() => setProyectoParaAsignar(null)} onAsignado={recargar}
                      onSolicitarNotificar={() => { setProyectoParaNotificar(proyectoParaAsignar); setProyectoParaAsignar(null); }} />
      )}
      {proyectoParaNotificar && (
        <NotificarModal proyectoId={proyectoParaNotificar.proyectoId} claveProyecto={proyectoParaNotificar.clave}
                        onCerrar={() => setProyectoParaNotificar(null)} onNotificado={() => { setProyectoParaNotificar(null); recargar(); }} />
      )}
    </>
  );
}
