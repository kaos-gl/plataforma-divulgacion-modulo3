import { ChevronLeft, ChevronRight, ScrollText } from 'lucide-react';
import { useState } from 'react';
import { AdminApi } from '../api/endpoints';
import { ResultadoBadge } from '../components/Badges';
import { Alerta, Boton, Cargando, claseCabeceraTabla, claseCampo, Encabezado, Tarjeta, Vacio } from '../components/ui';
import { fecha } from '../format';
import { useCarga } from '../hooks';

const ETIQUETAS_DE_ACCION: Record<string, string> = {
  ASIGNACION_CREADA: 'Asignación creada', ASIGNACION_NOTIFICADA: 'Asignación notificada', ASIGNACION_RETIRADA: 'Asignación retirada',
  ASIGNACION_REASIGNADA: 'Asignación reasignada', ASIGNACION_RECHAZADA: 'Asignación rechazada', CONFLICTO_INTERES_BLOQUEADO: 'Conflicto de interés bloqueado',
  CARGA_MAXIMA_EXCEDIDA: 'Carga máxima excedida', EVALUACION_BORRADOR_GUARDADO: 'Borrador guardado', EVALUACION_ENVIADA: 'Evaluación enviada',
  EVALUACION_MODIFICACION_RECHAZADA: 'Edición de evaluación rechazada', ACCESO_NO_AUTORIZADO: 'Acceso no autorizado', ACCESO_DENEGADO: 'Acceso denegado',
  LOGIN_EXITOSO: 'Inicio de sesión', LOGIN_FALLIDO: 'Inicio de sesión fallido', LOGIN_BLOQUEADO: 'Cuenta bloqueada', CAMBIO_ASIGNACION_RECHAZADO: 'Cambio de asignación rechazado',
  RESULTADOS_FINALIZADOS_CONSULTADOS: 'Resultados finalizados consultados', DEMO_REINICIO_A_CERO: 'Demo: reinicio a cero', DEMO_DATOS_PRUEBA_CARGADOS: 'Demo: datos de prueba cargados',
  DATOS_SEMILLA_CARGADOS: 'Datos semilla cargados',
};
const ENCABEZADOS_TABLA = ['Fecha', 'Usuario', 'Acción', 'Recurso', 'Detalle', 'Resultado'];
const REGISTROS_POR_PAGINA = 20;

export default function Auditoria() {
  const [filtroAccion, setFiltroAccion] = useState('');
  const [filtroResultado, setFiltroResultado] = useState('');
  const [paginaActual, setPaginaActual] = useState(0);
  const { datosRecibidos: paginaDeRegistros, errorDeCarga, cargando } = useCarga(
    () => AdminApi.auditoria({ accion: filtroAccion, resultado: filtroResultado, page: paginaActual, size: REGISTROS_POR_PAGINA }),
    [filtroAccion, filtroResultado, paginaActual],
  );
  const totalDePaginas = paginaDeRegistros ? Math.max(1, Math.ceil(paginaDeRegistros.total / REGISTROS_POR_PAGINA)) : 1;

  return (
    <>
      <Encabezado titulo="Auditoría" descripcion="Bitácora de solo lectura: asignaciones, envíos de evaluación e intentos de acceso no autorizado." />
      <Tarjeta className="mb-4 grid gap-3 p-4 sm:grid-cols-2">
        <div>
          <label htmlFor="filtro-accion" className="sr-only">Acción</label>
          <select id="filtro-accion" className={claseCampo} value={filtroAccion} onChange={(eventoCambio) => { setFiltroAccion(eventoCambio.target.value); setPaginaActual(0); }}>
            <option value="">Todas las acciones</option>
            {Object.entries(ETIQUETAS_DE_ACCION).map(([codigoAccion, etiquetaAccion]) => <option key={codigoAccion} value={codigoAccion}>{etiquetaAccion}</option>)}
          </select>
        </div>
        <div>
          <label htmlFor="filtro-resultado" className="sr-only">Resultado</label>
          <select id="filtro-resultado" className={claseCampo} value={filtroResultado} onChange={(eventoCambio) => { setFiltroResultado(eventoCambio.target.value); setPaginaActual(0); }}>
            <option value="">Todos los resultados</option><option value="EXITO">Correcto</option><option value="DENEGADO">Denegado</option><option value="ERROR">Error</option>
          </select>
        </div>
      </Tarjeta>
      {errorDeCarga && <Alerta tipo="error">{errorDeCarga.mensaje}</Alerta>}
      <Tarjeta className="overflow-hidden">
        {cargando && !paginaDeRegistros ? <Cargando /> : (paginaDeRegistros?.items.length ?? 0) === 0 ? (
          <Vacio icono={<ScrollText className="h-8 w-8" />} titulo="Sin registros" texto="No hay eventos con esos filtros." />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[860px] text-left text-sm">
              <caption className="sr-only">Registros de auditoría</caption>
              <thead className={claseCabeceraTabla}>
                <tr>{ENCABEZADOS_TABLA.map((encabezado) => <th key={encabezado} scope="col" className="px-4 py-3">{encabezado}</th>)}</tr>
              </thead>
              <tbody className="divide-y divide-line">
                {paginaDeRegistros!.items.map((registroAuditoria) => (
                  <tr key={registroAuditoria.id} className="align-top">
                    <td className="whitespace-nowrap px-4 py-3 text-muted">{fecha(registroAuditoria.timestamp)}</td>
                    <td className="px-4 py-3">{registroAuditoria.actorNombre ?? <span className="text-muted">Anónimo</span>}</td>
                    <td className="px-4 py-3 font-medium text-navy">{ETIQUETAS_DE_ACCION[registroAuditoria.accion] ?? registroAuditoria.accion}</td>
                    <td className="px-4 py-3">{registroAuditoria.recurso}{registroAuditoria.recursoId ? ` #${registroAuditoria.recursoId}` : ''}</td>
                    <td className="max-w-xs px-4 py-3 text-muted">{registroAuditoria.detalle ?? '—'}</td>
                    <td className="px-4 py-3"><ResultadoBadge valorResultado={registroAuditoria.resultado} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {paginaDeRegistros && (
          <div className="flex items-center justify-between border-t border-line px-4 py-3 text-sm">
            <span className="text-muted">{paginaDeRegistros.total} registro(s) · Página {paginaActual + 1} de {totalDePaginas}</span>
            <div className="flex gap-2">
              <Boton variante="secundario" disabled={paginaActual === 0} onClick={() => setPaginaActual(paginaActual - 1)}><ChevronLeft className="h-4 w-4" aria-hidden /> Anterior</Boton>
              <Boton variante="secundario" disabled={paginaActual + 1 >= totalDePaginas} onClick={() => setPaginaActual(paginaActual + 1)}>Siguiente <ChevronRight className="h-4 w-4" aria-hidden /></Boton>
            </div>
          </div>
        )}
      </Tarjeta>
    </>
  );
}
