import { Activity, ArrowLeft, History, MailCheck, Repeat2, UserMinus, UserPlus } from 'lucide-react';
import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { mensajeDe } from '../api/client';
import { OrganizadorApi } from '../api/endpoints';
import type { AsignacionItem, ProyectoAsignacionDetalle } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import AsignarModal from '../components/AsignarModal';
import { AsignacionBadge, EvaluacionBadge, SemaforoBadge } from '../components/Badges';
import CandidatoLista from '../components/CandidatoLista';
import Modal from '../components/Modal';
import NotificarModal from '../components/NotificarModal';
import PasosAsignacion, { determinarPasoActual, EVALUADORES_REQUERIDOS } from '../components/PasosAsignacion';
import { Alerta, AvisoSoloLectura, Boton, Cargando, claseCabeceraTabla, claseCampo, Encabezado, Tarjeta } from '../components/ui';
import { fecha, nota } from '../format';
import { useCarga } from '../hooks';

type AccionEnCurso =
  | { tipo: 'retirar' | 'reasignar'; asignacion: AsignacionItem }
  | { tipo: 'notificar' }
  | { tipo: 'asignar' }
  | null;

const LONGITUD_MINIMA_MOTIVO = 10;
const ENCABEZADOS_TABLA = ['Evaluador', 'Institución', 'Asignación', 'Evaluación', 'Notificado', ''];

export default function DetalleAsignacion() {
  const { proyectoId: proyectoIdDeLaRuta } = useParams();
  const proyectoId = Number(proyectoIdDeLaRuta);
  const { usuario } = useAuth();
  const puedeOperar = usuario?.rol === 'ORGANIZADOR';
  const { datosRecibidos: detalleProyecto, establecerDatosRecibidos: establecerDetalleProyecto, errorDeCarga, cargando, recargar } =
    useCarga(() => OrganizadorApi.detalle(proyectoId), [proyectoId]);
  const [accionEnCurso, setAccionEnCurso] = useState<AccionEnCurso>(null);
  const [mensajeExito, setMensajeExito] = useState<string | null>(null);

  if (cargando && !detalleProyecto) return <Cargando texto="Cargando asignación…" />;
  if (errorDeCarga || !detalleProyecto) {
    return (
      <Alerta tipo="error" titulo="No pudimos abrir este proyecto">
        {errorDeCarga?.mensaje ?? 'Inténtalo de nuevo.'} <Link to="/panel" className="font-semibold underline">Volver al panel</Link>
      </Alerta>
    );
  }

  const { proyecto, asignaciones } = detalleProyecto;
  const asignacionesActivas = asignaciones.filter((asignacion) => asignacion.activa);
  const asignacionesHistoricas = asignaciones.filter((asignacion) => !asignacion.activa);
  const hayAsignacionesPorNotificar = asignacionesActivas.some((asignacion) => asignacion.estado === 'ASIGNADA');
  const pasoActual = determinarPasoActual(proyecto);

  const registrarCambioExitoso = (detalleActualizado: ProyectoAsignacionDetalle, textoExito: string) => {
    establecerDetalleProyecto(detalleActualizado);
    setMensajeExito(textoExito);
    setAccionEnCurso(null);
  };

  function renderizarAccionDelPasoActual() {
    if (pasoActual === 1) {
      return <Boton onClick={() => setAccionEnCurso({ tipo: 'asignar' })}><UserPlus className="h-4 w-4" aria-hidden /> Seleccionar evaluadores ({proyecto.evaluadoresAsignados}/{EVALUADORES_REQUERIDOS})</Boton>;
    }
    if (pasoActual === 2) {
      return <Boton onClick={() => setAccionEnCurso({ tipo: 'notificar' })}><MailCheck className="h-4 w-4" aria-hidden /> Notificar a los 3 evaluadores</Boton>;
    }
    return (
      <Link to="/seguimiento" className="inline-flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:brightness-110">
        <Activity className="h-4 w-4" aria-hidden /> {pasoActual === 3 ? 'Monitorear en Seguimiento' : 'Ver en Seguimiento'}
      </Link>
    );
  }

  return (
    <>
      <Link to={puedeOperar ? '/panel' : '/seguimiento'} className="mb-4 inline-flex items-center gap-1.5 text-sm font-medium text-primary hover:underline">
        <ArrowLeft className="h-4 w-4" aria-hidden /> Volver
      </Link>
      <Encabezado titulo={`Proyecto ${proyecto.clave}`} descripcion={proyecto.titulo} acciones={<SemaforoBadge valorSemaforo={proyecto.semaforo} />} />
      {!puedeOperar && <AvisoSoloLectura />}
      {mensajeExito && <div className="mb-4"><Alerta tipo="exito">{mensajeExito}</Alerta></div>}

      <Tarjeta className="mb-6 space-y-4 p-5">
        <PasosAsignacion proyecto={proyecto} />
        {puedeOperar && <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-slate-50 px-4 py-3">
          <p className="text-sm text-muted">
            {pasoActual === 4 ? 'Las 3 evaluaciones ya fueron enviadas.' : <>Siguiente acción: <strong className="text-ink">{pasoActual === 1 ? 'completar los 3 evaluadores' : pasoActual === 2 ? 'notificar la asignación' : 'esperar las evaluaciones'}</strong></>}
          </p>
          {renderizarAccionDelPasoActual()}
        </div>}
      </Tarjeta>

      <Tarjeta className="mb-6 grid gap-4 p-5 sm:grid-cols-2 lg:grid-cols-4">
        <DatoDelProyecto etiqueta="Categoría" valor={proyecto.categoria} />
        <DatoDelProyecto etiqueta="Área" valor={proyecto.area} />
        <DatoDelProyecto etiqueta="Institución del proyecto" valor={proyecto.institucion} />
        <DatoDelProyecto etiqueta="Promedio general" valor={nota(proyecto.promedioGeneral)}
                         nota={proyecto.evaluacionesEnviadas < 3 && proyecto.evaluacionesEnviadas > 0 ? `Parcial: ${proyecto.evaluacionesEnviadas}/3 evaluaciones` : undefined} />
        {detalleProyecto.resumen && <p className="text-sm text-muted sm:col-span-2 lg:col-span-4">{detalleProyecto.resumen}</p>}
      </Tarjeta>

      <Tarjeta className="mb-6 overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-line px-5 py-3">
          <h2 className="font-semibold text-navy">Evaluadores asignados ({asignacionesActivas.length}/3)</h2>
          {puedeOperar && (
            <div className="flex gap-2">
              {asignacionesActivas.length < 3 && <Boton variante="secundario" onClick={() => setAccionEnCurso({ tipo: 'asignar' })}><UserPlus className="h-4 w-4" aria-hidden /> Asignar</Boton>}
              <Boton variante={pasoActual === 2 ? 'primario' : 'secundario'} disabled={asignacionesActivas.length !== 3 || !hayAsignacionesPorNotificar} onClick={() => setAccionEnCurso({ tipo: 'notificar' })}>
                <MailCheck className="h-4 w-4" aria-hidden /> Notificar a los evaluadores
              </Boton>
            </div>
          )}
        </div>
        {asignacionesActivas.length === 0 ? <p className="p-6 text-sm text-muted">Este proyecto todavía no tiene evaluadores.</p> : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[760px] text-left text-sm">
              <caption className="sr-only">Evaluadores asignados al proyecto</caption>
              <thead className={claseCabeceraTabla}>
                <tr>{ENCABEZADOS_TABLA.map((encabezado, posicion) => <th key={`${encabezado}-${posicion}`} scope="col" className="px-4 py-2.5">{encabezado}</th>)}</tr>
              </thead>
              <tbody className="divide-y divide-line">
                {asignacionesActivas.map((asignacion) => (
                  <tr key={asignacion.id}>
                    <td className="px-4 py-3 font-medium text-navy">{asignacion.evaluadorNombre}</td>
                    <td className="px-4 py-3">{asignacion.evaluadorInstitucion}</td>
                    <td className="px-4 py-3"><AsignacionBadge estadoAsignacion={asignacion.estado} /></td>
                    <td className="px-4 py-3"><EvaluacionBadge estadoEvaluacion={asignacion.evaluacionEstado} /></td>
                    <td className="px-4 py-3 text-muted">{fecha(asignacion.fechaNotificacion)}</td>
                    <td className="px-4 py-3">
                      {puedeOperar && (asignacion.modificable
                        ? (
                          <div className="flex justify-end gap-2">
                            <Boton variante="secundario" className="!px-3 !py-1.5" onClick={() => setAccionEnCurso({ tipo: 'reasignar', asignacion })}><Repeat2 className="h-4 w-4" aria-hidden /> Reasignar</Boton>
                            <Boton variante="fantasma" className="!px-3 !py-1.5 !text-danger" onClick={() => setAccionEnCurso({ tipo: 'retirar', asignacion })}><UserMinus className="h-4 w-4" aria-hidden /> Retirar</Boton>
                          </div>
                        )
                        : <p className="text-right text-xs text-muted">Evaluación enviada: ya no se puede cambiar</p>)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Tarjeta>

      {asignacionesHistoricas.length > 0 && (
        <Tarjeta className="p-5">
          <h2 className="mb-3 flex items-center gap-2 font-semibold text-navy"><History className="h-5 w-5" aria-hidden /> Historial de cambios</h2>
          <ul className="space-y-2 text-sm">
            {asignacionesHistoricas.map((asignacion) => (
              <li key={asignacion.id} className="rounded-xl bg-slate-50 p-3">
                <div className="flex flex-wrap items-center gap-2"><strong>{asignacion.evaluadorNombre}</strong><AsignacionBadge estadoAsignacion={asignacion.estado} /></div>
                <p className="mt-1 text-muted">Motivo: {asignacion.motivoReasignacion ?? 'No se indicó motivo (aún no estaba notificada).'}</p>
              </li>
            ))}
          </ul>
        </Tarjeta>
      )}

      {accionEnCurso?.tipo === 'asignar' && (
        <AsignarModal proyecto={proyecto} onCerrar={() => setAccionEnCurso(null)} onAsignado={recargar}
                      onSolicitarNotificar={() => setAccionEnCurso({ tipo: 'notificar' })} />
      )}
      {accionEnCurso?.tipo === 'notificar' && (
        <NotificarModal proyectoId={proyectoId} claveProyecto={proyecto.clave} onCerrar={() => setAccionEnCurso(null)}
                        onNotificado={(detalleActualizado) => registrarCambioExitoso(detalleActualizado, 'Los 3 evaluadores fueron notificados y ya pueden ver el proyecto.')} />
      )}
      {accionEnCurso?.tipo === 'retirar' && (
        <RetirarModal asignacion={accionEnCurso.asignacion} onCerrar={() => setAccionEnCurso(null)}
                      onRetirada={(detalleActualizado) => registrarCambioExitoso(detalleActualizado, 'La asignación fue retirada.')} />
      )}
      {accionEnCurso?.tipo === 'reasignar' && (
        <ReasignarModal asignacion={accionEnCurso.asignacion} proyectoId={proyectoId} onCerrar={() => setAccionEnCurso(null)}
                        onReasignada={(detalleActualizado) => registrarCambioExitoso(detalleActualizado, 'La reasignación se registró correctamente.')} />
      )}
    </>
  );
}

function DatoDelProyecto({ etiqueta, valor, nota: notaAdicional }: { etiqueta: string; valor: string; nota?: string }) {
  return (
    <div>
      <p className="text-xs font-medium uppercase tracking-wide text-muted">{etiqueta}</p>
      <p className="font-medium text-navy">{valor}</p>
      {notaAdicional && <p className="text-xs text-muted">{notaAdicional}</p>}
    </div>
  );
}

interface PropiedadesCampoMotivo { motivo: string; onCambioMotivo: (nuevoMotivo: string) => void; esObligatorio: boolean; idCampo: string }

function CampoMotivo({ motivo, onCambioMotivo, esObligatorio, idCampo }: PropiedadesCampoMotivo) {
  const motivoEsCorto = esObligatorio && motivo.trim().length < LONGITUD_MINIMA_MOTIVO;
  return (
    <div>
      <label htmlFor={idCampo} className="mb-1 block text-sm font-medium">
        Motivo {esObligatorio ? <span className="text-danger">(obligatorio)</span> : <span className="text-muted">(opcional)</span>}
      </label>
      <textarea id={idCampo} rows={3} maxLength={1000} className={claseCampo} value={motivo}
                onChange={(eventoCambio) => onCambioMotivo(eventoCambio.target.value)}
                placeholder="Explica brevemente por qué se hace este cambio" aria-invalid={motivoEsCorto && motivo.length > 0} />
      {esObligatorio && <p className={`mt-1 text-xs ${motivoEsCorto ? 'text-danger' : 'text-muted'}`}>Mínimo {LONGITUD_MINIMA_MOTIVO} caracteres ({motivo.trim().length}/{LONGITUD_MINIMA_MOTIVO}).</p>}
    </div>
  );
}

interface PropiedadesRetirarModal { asignacion: AsignacionItem; onCerrar: () => void; onRetirada: (detalleActualizado: ProyectoAsignacionDetalle) => void }

function RetirarModal({ asignacion, onCerrar, onRetirada }: PropiedadesRetirarModal) {
  const asignacionYaNotificada = asignacion.estado === 'NOTIFICADA';
  const [motivoCapturado, setMotivoCapturado] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [mensajeError, setMensajeError] = useState<string | null>(null);
  const motivoInvalido = asignacionYaNotificada && motivoCapturado.trim().length < LONGITUD_MINIMA_MOTIVO;

  async function confirmarRetiro() {
    setEnviando(true);
    setMensajeError(null);
    try {
      onRetirada(await OrganizadorApi.retirar(asignacion.id, motivoCapturado));
    } catch (errorOperacion) {
      setMensajeError(mensajeDe(errorOperacion));
      setEnviando(false);
    }
  }

  return (
    <Modal titulo="Retirar evaluador" onCerrar={onCerrar}
           pie={<>
             <Boton variante="secundario" onClick={onCerrar} disabled={enviando}>Cancelar</Boton>
             <Boton variante="peligro" disabled={motivoInvalido} cargando={enviando} onClick={confirmarRetiro}>Confirmar retiro</Boton>
           </>}>
      <div className="space-y-3 text-sm">
        {mensajeError && <Alerta tipo="error">{mensajeError}</Alerta>}
        <p>Vas a retirar a <strong>{asignacion.evaluadorNombre}</strong> de este proyecto. El proyecto quedará con menos de 3 evaluadores.</p>
        {asignacionYaNotificada && <Alerta tipo="aviso" titulo="Este evaluador ya fue notificado">Es obligatorio indicar el motivo del retiro.</Alerta>}
        <CampoMotivo idCampo="motivo-retiro" motivo={motivoCapturado} onCambioMotivo={setMotivoCapturado} esObligatorio={asignacionYaNotificada} />
      </div>
    </Modal>
  );
}

interface PropiedadesReasignarModal { asignacion: AsignacionItem; proyectoId: number; onCerrar: () => void; onReasignada: (detalleActualizado: ProyectoAsignacionDetalle) => void }

function ReasignarModal({ asignacion, proyectoId, onCerrar, onReasignada }: PropiedadesReasignarModal) {
  const asignacionYaNotificada = asignacion.estado === 'NOTIFICADA';
  const [soloAfines, setSoloAfines] = useState(true);
  const [evaluadorSeleccionadoId, setEvaluadorSeleccionadoId] = useState<number | null>(null);
  const [motivoCapturado, setMotivoCapturado] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [mensajeError, setMensajeError] = useState<string | null>(null);
  const cargaCandidatos = useCarga(() => OrganizadorApi.candidatos(proyectoId, soloAfines, true), [proyectoId, soloAfines]);
  const reasignacionInvalida = evaluadorSeleccionadoId === null || (asignacionYaNotificada && motivoCapturado.trim().length < LONGITUD_MINIMA_MOTIVO);
  const candidatosDisponibles = (cargaCandidatos.datosRecibidos ?? []).filter(
    (candidato) => candidato.evaluadorId !== asignacion.evaluadorId && !candidato.yaAsignado,
  );
  const evaluadorNuevo = candidatosDisponibles.find((candidato) => candidato.evaluadorId === evaluadorSeleccionadoId);

  async function confirmarReasignacion() {
    if (evaluadorSeleccionadoId === null) return;
    setEnviando(true);
    setMensajeError(null);
    try {
      onReasignada(await OrganizadorApi.reasignar(asignacion.id, evaluadorSeleccionadoId, motivoCapturado));
    } catch (errorOperacion) {
      setMensajeError(mensajeDe(errorOperacion));
      setEnviando(false);
      cargaCandidatos.recargar();
    }
  }

  return (
    <Modal titulo="Reasignar evaluador" ancho="xl" onCerrar={onCerrar}
           pie={<>
             <Boton variante="secundario" onClick={onCerrar} disabled={enviando}>Cancelar</Boton>
             <Boton disabled={reasignacionInvalida} cargando={enviando} onClick={confirmarReasignacion}><Repeat2 className="h-4 w-4" aria-hidden /> Confirmar reasignación</Boton>
           </>}>
      <div className="space-y-4 text-sm">
        {mensajeError && <Alerta tipo="error" titulo="No se pudo reasignar">{mensajeError}</Alerta>}
        <p>Se reemplazará a <strong>{asignacion.evaluadorNombre}</strong> ({asignacion.evaluadorInstitucion}) por otro evaluador.</p>
        {asignacionYaNotificada && <Alerta tipo="aviso" titulo="Asignación ya notificada">El motivo es obligatorio y quedará registrado en la auditoría.</Alerta>}
        <label className="inline-flex items-center gap-2">
          <input type="checkbox" className="h-4 w-4 accent-primary" checked={soloAfines}
                 onChange={(eventoCambio) => { setSoloAfines(eventoCambio.target.checked); setEvaluadorSeleccionadoId(null); }} />
          Solo afines a la categoría
        </label>
        {cargaCandidatos.cargando && !cargaCandidatos.datosRecibidos ? <Cargando texto="Buscando evaluadores…" /> : cargaCandidatos.errorDeCarga
          ? <Alerta tipo="error">{cargaCandidatos.errorDeCarga.mensaje}</Alerta>
          : <CandidatoLista candidatos={candidatosDisponibles} evaluadorSeleccionadoId={evaluadorSeleccionadoId} onSeleccionarEvaluador={setEvaluadorSeleccionadoId} />}
        <CampoMotivo idCampo="motivo-reasignacion" motivo={motivoCapturado} onCambioMotivo={setMotivoCapturado} esObligatorio={asignacionYaNotificada} />
        {evaluadorNuevo && <p className="rounded-xl bg-slate-50 p-3 text-muted">Resumen: <strong className="text-ink">{asignacion.evaluadorNombre}</strong> sale y entra <strong className="text-ink">{evaluadorNuevo.nombre}</strong>.</p>}
      </div>
    </Modal>
  );
}
