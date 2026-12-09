import { MailCheck, UserPlus } from 'lucide-react';
import { useState } from 'react';
import { mensajeDe } from '../api/client';
import { OrganizadorApi } from '../api/endpoints';
import type { Candidato, SeguimientoItem } from '../api/types';
import { useCarga } from '../hooks';
import CandidatoLista from './CandidatoLista';
import Modal, { ModalConfirmar } from './Modal';
import { Alerta, Boton, Cargando } from './ui';

interface PropiedadesAsignarModal {
  proyecto: SeguimientoItem;
  onCerrar: () => void;
  /** Se llama después de asignar con éxito para refrescar la pantalla que abrió el modal. */
  onAsignado: () => void;
  /** Paso 2 directo: cuando ya hay 3 evaluadores, permite pasar a notificar sin buscar otro botón. */
  onSolicitarNotificar?: () => void;
}

export default function AsignarModal({ proyecto, onCerrar, onAsignado, onSolicitarNotificar }: PropiedadesAsignarModal) {
  const [soloAfines, setSoloAfines] = useState(true);
  const [soloDisponibles, setSoloDisponibles] = useState(true);
  const [evaluadorSeleccionadoId, setEvaluadorSeleccionadoId] = useState<number | null>(null);
  const [confirmandoAsignacion, setConfirmandoAsignacion] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [mensajeError, setMensajeError] = useState<string | null>(null);

  const cargaDetalle = useCarga(() => OrganizadorApi.detalle(proyecto.proyectoId), [proyecto.proyectoId]);
  const cargaCandidatos = useCarga(
    () => OrganizadorApi.candidatos(proyecto.proyectoId, soloAfines, soloDisponibles),
    [proyecto.proyectoId, soloAfines, soloDisponibles],
  );

  const asignacionesActivas = cargaDetalle.datosRecibidos?.asignaciones.filter((asignacion) => asignacion.activa) ?? [];
  const cantidadEvaluadoresAsignados = asignacionesActivas.length;
  const asignacionCompleta = cantidadEvaluadoresAsignados >= 3;
  const candidatoElegido: Candidato | undefined = cargaCandidatos.datosRecibidos?.find(
    (candidato) => candidato.evaluadorId === evaluadorSeleccionadoId,
  );

  async function asignarEvaluadorElegido() {
    if (evaluadorSeleccionadoId === null) return;
    setEnviando(true);
    setMensajeError(null);
    try {
      await OrganizadorApi.asignar(proyecto.proyectoId, evaluadorSeleccionadoId);
      setConfirmandoAsignacion(false);
      setEvaluadorSeleccionadoId(null);
      cargaDetalle.recargar();
      cargaCandidatos.recargar();
      onAsignado();
    } catch (errorOperacion) {
      setConfirmandoAsignacion(false);
      setMensajeError(mensajeDe(errorOperacion));
      cargaCandidatos.recargar();
    } finally {
      setEnviando(false);
    }
  }

  const hayAsignacionesSinNotificar = asignacionesActivas.some((asignacion) => asignacion.estado === 'ASIGNADA');

  return (
    <>
      <Modal
        titulo={`Paso 1 · Seleccionar evaluadores · ${proyecto.clave}`} ancho="xl" onCerrar={onCerrar}
        pie={<>
          <Boton variante="secundario" onClick={onCerrar}>Cerrar</Boton>
          {!asignacionCompleta && (
            <Boton disabled={evaluadorSeleccionadoId === null} onClick={() => setConfirmandoAsignacion(true)}>
              <UserPlus className="h-4 w-4" aria-hidden /> Asignar evaluador
            </Boton>
          )}
          {asignacionCompleta && hayAsignacionesSinNotificar && onSolicitarNotificar && (
            <Boton onClick={onSolicitarNotificar}><MailCheck className="h-4 w-4" aria-hidden /> Continuar: notificar</Boton>
          )}
        </>}
      >
        <div className="space-y-4">
          <div>
            <p className="font-medium text-navy">{proyecto.titulo}</p>
            <p className="text-sm text-muted">{proyecto.categoria} · Área {proyecto.area} · {proyecto.institucion}</p>
          </div>

          {mensajeError && <Alerta tipo="error" titulo="No se pudo asignar">{mensajeError}</Alerta>}

          <div className="rounded-xl bg-slate-50 p-3 text-sm">
            <p className="font-semibold text-navy">Evaluadores asignados: {cantidadEvaluadoresAsignados}/3</p>
            {asignacionesActivas.length === 0
              ? <p className="text-muted">Aún no hay evaluadores asignados.</p>
              : (
                <ul className="mt-1 list-disc pl-5">
                  {asignacionesActivas.map((asignacion) => (
                    <li key={asignacion.id}>{asignacion.evaluadorNombre} <span className="text-muted">({asignacion.evaluadorInstitucion})</span></li>
                  ))}
                </ul>
              )}
          </div>

          {asignacionCompleta ? (
            <Alerta tipo="exito" titulo="Paso 1 completo">
              Ya están los 3 evaluadores. {hayAsignacionesSinNotificar ? 'Sigue con el paso 2: notificar la asignación.' : 'La asignación ya fue notificada.'}
            </Alerta>
          ) : (
            <>
              <div className="flex flex-wrap gap-x-6 gap-y-2 text-sm">
                <label className="inline-flex items-center gap-2">
                  <input type="checkbox" className="h-4 w-4 accent-primary" checked={soloAfines}
                         onChange={(eventoCambio) => { setSoloAfines(eventoCambio.target.checked); setEvaluadorSeleccionadoId(null); }} />
                  Solo afines a la categoría
                </label>
                <label className="inline-flex items-center gap-2">
                  <input type="checkbox" className="h-4 w-4 accent-primary" checked={soloDisponibles}
                         onChange={(eventoCambio) => { setSoloDisponibles(eventoCambio.target.checked); setEvaluadorSeleccionadoId(null); }} />
                  Solo disponibles
                </label>
              </div>
              {cargaCandidatos.cargando && !cargaCandidatos.datosRecibidos ? <Cargando texto="Buscando evaluadores…" /> : cargaCandidatos.errorDeCarga
                ? <Alerta tipo="error">{cargaCandidatos.errorDeCarga.mensaje}</Alerta>
                : <CandidatoLista candidatos={cargaCandidatos.datosRecibidos ?? []} evaluadorSeleccionadoId={evaluadorSeleccionadoId}
                                  onSeleccionarEvaluador={setEvaluadorSeleccionadoId} />}
            </>
          )}
        </div>
      </Modal>

      {confirmandoAsignacion && candidatoElegido && (
        <ModalConfirmar titulo="Confirmar asignación" textoConfirmar="Sí, asignar" enviando={enviando}
                        onConfirmar={asignarEvaluadorElegido} onCerrar={() => setConfirmandoAsignacion(false)}>
          <p>¿Asignar a <strong>{candidatoElegido.nombre}</strong> ({candidatoElegido.institucion}) para evaluar el proyecto <strong>{proyecto.clave}</strong>?</p>
          <p className="text-muted">Su carga pasará de {candidatoElegido.cargaActual}/{candidatoElegido.cargaMaxima} a {candidatoElegido.cargaActual + 1}/{candidatoElegido.cargaMaxima}. El evaluador no verá el proyecto hasta que notifiques la asignación completa.</p>
        </ModalConfirmar>
      )}
    </>
  );
}
