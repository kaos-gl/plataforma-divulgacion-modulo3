import { CheckCircle2, CircleDashed, Clock, Download, Eye, Search, type LucideIcon } from 'lucide-react';
import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { mensajeDe } from '../api/client';
import { OrganizadorApi } from '../api/endpoints';
import { AREAS, CATEGORIAS, type Semaforo } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { SemaforoBadge } from '../components/Badges';
import { Alerta, AvisoSoloLectura, Boton, Cargando, claseCabeceraTabla, claseCampo, Encabezado, Tarjeta, Vacio } from '../components/ui';
import { nota } from '../format';
import { useCarga } from '../hooks';

type FiltroEstadoSemaforo = '' | Semaforo;

interface DefinicionTarjetaSemaforo {
  semaforo: Semaforo; titulo: string; descripcion: string; Icono: LucideIcon; clasesIcono: string; clasesActiva: string;
}

const TARJETAS_SEMAFORO: DefinicionTarjetaSemaforo[] = [
  { semaforo: 'SIN_INICIAR', titulo: 'Sin iniciar', descripcion: '0 de 3 evaluaciones enviadas', Icono: CircleDashed, clasesIcono: 'text-slate-500', clasesActiva: 'border-slate-500 bg-slate-100 ring-2 ring-slate-400' },
  { semaforo: 'PENDIENTE', titulo: 'Pendientes', descripcion: '1 o 2 de 3 evaluaciones enviadas', Icono: Clock, clasesIcono: 'text-warning', clasesActiva: 'border-warning bg-warning-soft ring-2 ring-warning/50' },
  { semaforo: 'COMPLETO', titulo: 'Completos', descripcion: '3 de 3 evaluaciones enviadas', Icono: CheckCircle2, clasesIcono: 'text-success', clasesActiva: 'border-success bg-success-soft ring-2 ring-success/50' },
];
const ENCABEZADOS_TABLA = ['Clave', 'Proyecto', 'Categoría', 'Área', 'Evaluaciones', 'Estado', 'Promedio', ''];

export default function Seguimiento() {
  const { usuario } = useAuth();
  const esSoloLectura = usuario?.rol === 'ADMIN';
  const [filtroEstadoSemaforo, setFiltroEstadoSemaforo] = useState<FiltroEstadoSemaforo>('');
  const [filtroCategoria, setFiltroCategoria] = useState('');
  const [filtroArea, setFiltroArea] = useState('');
  const [textoBusqueda, setTextoBusqueda] = useState('');
  const [exportando, setExportando] = useState(false);
  const [mensajeExportacion, setMensajeExportacion] = useState<{ tipo: 'exito' | 'error'; texto: string } | null>(null);

  // Se carga la lista completa una vez: así las tarjetas muestran el conteo real y filtran sin nuevas consultas.
  const { datosRecibidos: proyectosEnSeguimiento, errorDeCarga, cargando } = useCarga(() => OrganizadorApi.seguimiento(), []);

  const conteoPorSemaforo = useMemo(() => {
    const conteo: Record<Semaforo, number> = { SIN_INICIAR: 0, PENDIENTE: 0, COMPLETO: 0 };
    (proyectosEnSeguimiento ?? []).forEach((proyecto) => { conteo[proyecto.semaforo] += 1; });
    return conteo;
  }, [proyectosEnSeguimiento]);

  const proyectosVisibles = useMemo(() => (proyectosEnSeguimiento ?? []).filter((proyecto) =>
    (!filtroEstadoSemaforo || proyecto.semaforo === filtroEstadoSemaforo)
    && (!filtroCategoria || proyecto.categoria === filtroCategoria)
    && (!filtroArea || proyecto.area === filtroArea)
    && (!textoBusqueda.trim() || `${proyecto.clave} ${proyecto.titulo}`.toLowerCase().includes(textoBusqueda.trim().toLowerCase()))),
  [proyectosEnSeguimiento, filtroEstadoSemaforo, filtroCategoria, filtroArea, textoBusqueda]);

  async function exportarResultadosFinalizados() {
    setExportando(true);
    setMensajeExportacion(null);
    try {
      const resultadosFinalizados = await OrganizadorApi.resultadosFinalizados();
      const archivoJson = new Blob([JSON.stringify(resultadosFinalizados, null, 2)], { type: 'application/json' });
      const direccionDescarga = URL.createObjectURL(archivoJson);
      const enlaceDescarga = document.createElement('a');
      enlaceDescarga.href = direccionDescarga;
      enlaceDescarga.download = 'resultados-finalizados-modulo3.json';
      enlaceDescarga.click();
      URL.revokeObjectURL(direccionDescarga);
      setMensajeExportacion({ tipo: 'exito', texto: `Se exportaron ${resultadosFinalizados.length} proyecto(s) con sus 3 evaluaciones enviadas.` });
    } catch (errorOperacion) {
      setMensajeExportacion({ tipo: 'error', texto: mensajeDe(errorOperacion) });
    } finally {
      setExportando(false);
    }
  }

  return (
    <>
      <Encabezado titulo="Seguimiento de evaluaciones"
                  descripcion="Haz clic en una tarjeta para filtrar la tabla. El promedio se calcula automáticamente con las evaluaciones enviadas."
                  acciones={(
                    <Boton variante="secundario" onClick={exportarResultadosFinalizados} cargando={exportando} disabled={conteoPorSemaforo.COMPLETO === 0}>
                      <Download className="h-4 w-4" aria-hidden /> Exportar resultados finalizados
                    </Boton>
                  )} />
      {esSoloLectura && <AvisoSoloLectura />}
      {mensajeExportacion && <div className="mb-4"><Alerta tipo={mensajeExportacion.tipo}>{mensajeExportacion.texto}</Alerta></div>}

      <div role="group" aria-label="Filtrar por estado del semáforo" className="mb-4 grid gap-3 sm:grid-cols-3">
        {TARJETAS_SEMAFORO.map(({ semaforo, titulo, descripcion, Icono, clasesIcono, clasesActiva }) => {
          const estaActiva = filtroEstadoSemaforo === semaforo;
          return (
            <button
              key={semaforo} type="button" aria-pressed={estaActiva}
              onClick={() => setFiltroEstadoSemaforo(estaActiva ? '' : semaforo)}
              className={`flex items-center gap-4 rounded-2xl border p-5 text-left shadow-sm transition hover:shadow-md ${estaActiva ? clasesActiva : 'border-line bg-card hover:border-primary/40'}`}
            >
              <Icono className={`h-10 w-10 shrink-0 ${clasesIcono}`} aria-hidden />
              <div>
                <p className="text-3xl font-semibold leading-none text-navy">{conteoPorSemaforo[semaforo]}</p>
                <p className="mt-1 text-sm font-semibold text-ink">{titulo}</p>
                <p className="text-xs text-muted">{descripcion}</p>
              </div>
            </button>
          );
        })}
      </div>
      {filtroEstadoSemaforo && (
        <p className="mb-3 text-sm text-muted">
          Mostrando solo «{TARJETAS_SEMAFORO.find((tarjeta) => tarjeta.semaforo === filtroEstadoSemaforo)?.titulo}».{' '}
          <button type="button" className="font-semibold text-primary underline" onClick={() => setFiltroEstadoSemaforo('')}>Ver todos</button>
        </p>
      )}

      <Tarjeta className="mb-4 p-4">
        <div className="grid gap-3 sm:grid-cols-3">
          <div className="relative">
            <label htmlFor="buscar-seguimiento" className="sr-only">Buscar</label>
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" aria-hidden />
            <input id="buscar-seguimiento" className={`${claseCampo} pl-9`} placeholder="Buscar por clave o título" value={textoBusqueda} maxLength={100}
                   onChange={(eventoCambio) => setTextoBusqueda(eventoCambio.target.value)} />
          </div>
          <div>
            <label htmlFor="seguimiento-categoria" className="sr-only">Categoría</label>
            <select id="seguimiento-categoria" className={claseCampo} value={filtroCategoria} onChange={(eventoCambio) => setFiltroCategoria(eventoCambio.target.value)}>
              <option value="">Todas las categorías</option>{CATEGORIAS.map((categoria) => <option key={categoria}>{categoria}</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="seguimiento-area" className="sr-only">Área</label>
            <select id="seguimiento-area" className={claseCampo} value={filtroArea} onChange={(eventoCambio) => setFiltroArea(eventoCambio.target.value)}>
              <option value="">Todas las áreas</option>{AREAS.map((area) => <option key={area} value={area}>Área {area}</option>)}
            </select>
          </div>
        </div>
      </Tarjeta>

      {errorDeCarga && <Alerta tipo="error">{errorDeCarga.mensaje}</Alerta>}
      <Tarjeta className="overflow-hidden">
        {cargando && !proyectosEnSeguimiento ? <Cargando /> : proyectosVisibles.length === 0 ? (
          <Vacio icono={<Search className="h-8 w-8" />} titulo="Sin resultados" texto="No hay proyectos que coincidan con los filtros." />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[820px] text-left text-sm">
              <caption className="sr-only">Seguimiento de evaluaciones por proyecto</caption>
              <thead className={claseCabeceraTabla}>
                <tr>{ENCABEZADOS_TABLA.map((encabezado, posicion) => <th key={`${encabezado}-${posicion}`} scope="col" className="px-4 py-3">{encabezado}</th>)}</tr>
              </thead>
              <tbody className="divide-y divide-line">
                {proyectosVisibles.map((proyecto) => (
                  <tr key={proyecto.proyectoId} className="hover:bg-slate-50">
                    <td className="whitespace-nowrap px-4 py-3 font-mono text-xs">{proyecto.clave}</td>
                    <td className="px-4 py-3 font-medium text-navy">{proyecto.titulo}</td>
                    <td className="px-4 py-3">{proyecto.categoria}</td>
                    <td className="px-4 py-3">{proyecto.area}</td>
                    <td className="px-4 py-3">{proyecto.evaluacionesEnviadas}/3 enviadas{!proyecto.asignacionCompleta && <span className="block text-xs text-warning">Faltan evaluadores ({proyecto.evaluadoresAsignados}/3)</span>}</td>
                    <td className="px-4 py-3"><SemaforoBadge valorSemaforo={proyecto.semaforo} /></td>
                    <td className="px-4 py-3 font-semibold">{nota(proyecto.promedioGeneral)}{typeof proyecto.promedioGeneral === 'number' && proyecto.evaluacionesEnviadas < 3 && <span className="block text-xs font-normal text-muted">parcial</span>}</td>
                    <td className="px-4 py-3"><Link to={`/asignaciones/${proyecto.proyectoId}`} className="inline-flex items-center gap-1.5 text-sm font-medium text-primary hover:underline"><Eye className="h-4 w-4" aria-hidden /> Detalle</Link></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Tarjeta>
    </>
  );
}
