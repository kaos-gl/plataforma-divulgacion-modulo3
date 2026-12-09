import { ArrowLeft, LockKeyhole, Save, Send, ShieldAlert } from 'lucide-react';
import { useEffect, useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { mensajeDe } from '../api/client';
import { EvaluadorApi } from '../api/endpoints';
import type { EvaluacionForm } from '../api/types';
import { EvaluacionBadge } from '../components/Badges';
import { ModalConfirmar } from '../components/Modal';
import { Alerta, Boton, Cargando, claseCampo, Encabezado, Tarjeta } from '../components/ui';
import { fecha } from '../format';
import { useCarga } from '../hooks';

const claseEtiquetaDato = 'text-xs font-medium uppercase tracking-wide text-muted';

export default function FormularioEvaluacion() {
  const { proyectoId: proyectoIdDeLaRuta } = useParams();
  const proyectoId = Number(proyectoIdDeLaRuta);
  const { datosRecibidos: proyectoAsignado, establecerDatosRecibidos: establecerProyectoAsignado, errorDeCarga, cargando } =
    useCarga(() => EvaluadorApi.detalle(proyectoId), [proyectoId]);

  const [calificacionCapturada, setCalificacionCapturada] = useState('');
  const [observacionesCapturadas, setObservacionesCapturadas] = useState('');
  const [recomendacionesCapturadas, setRecomendacionesCapturadas] = useState('');
  const [erroresDeValidacion, setErroresDeValidacion] = useState<string[]>([]);
  const [avisoOperacion, setAvisoOperacion] = useState<{ tipo: 'exito' | 'error'; texto: string } | null>(null);
  const [guardando, setGuardando] = useState(false);
  const [confirmandoEnvio, setConfirmandoEnvio] = useState(false);

  useEffect(() => {
    const evaluacionGuardada = proyectoAsignado?.evaluacion;
    setCalificacionCapturada(
      evaluacionGuardada?.calificacionPromedio !== null && evaluacionGuardada?.calificacionPromedio !== undefined
        ? String(evaluacionGuardada.calificacionPromedio) : '',
    );
    setObservacionesCapturadas(evaluacionGuardada?.observaciones ?? '');
    setRecomendacionesCapturadas(evaluacionGuardada?.recomendaciones ?? '');
  }, [proyectoAsignado]);

  if (cargando && !proyectoAsignado) return <Cargando texto="Abriendo el proyecto…" />;
  if (errorDeCarga || !proyectoAsignado) {
    return (
      <Tarjeta className="mx-auto mt-10 max-w-lg p-8 text-center">
        <ShieldAlert className="mx-auto h-10 w-10 text-danger" aria-hidden />
        <h1 className="mt-3 text-lg font-semibold text-navy">{errorDeCarga?.codigoEstadoHttp === 404 ? 'No tienes acceso a este proyecto' : 'No pudimos abrir el proyecto'}</h1>
        <p className="mt-1 text-sm text-muted">{errorDeCarga?.mensaje}</p>
        <Link to="/mis-proyectos" className="mt-4 inline-block rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:brightness-110">Volver a mis proyectos</Link>
      </Tarjeta>
    );
  }

  const { proyecto, evaluacion, editable } = proyectoAsignado;

  function leerFormulario(esParaEnviar: boolean): EvaluacionForm | null {
    const problemasDetectados: string[] = [];
    let calificacionNumerica: number | null = null;
    if (calificacionCapturada.trim() !== '') {
      calificacionNumerica = Number(calificacionCapturada.replace(',', '.'));
      if (Number.isNaN(calificacionNumerica) || calificacionNumerica < 0 || calificacionNumerica > 100) {
        problemasDetectados.push('La calificación debe ser un número entre 0 y 100.');
      } else if (Math.round(calificacionNumerica * 100) !== calificacionNumerica * 100) {
        problemasDetectados.push('La calificación admite hasta 2 decimales.');
      }
    } else if (esParaEnviar) {
      problemasDetectados.push('Captura la calificación promedio (0 a 100).');
    }
    if (esParaEnviar && !observacionesCapturadas.trim()) problemasDetectados.push('Escribe tus observaciones antes de enviar.');
    setErroresDeValidacion(problemasDetectados);
    return problemasDetectados.length
      ? null
      : { calificacionPromedio: calificacionNumerica, observaciones: observacionesCapturadas, recomendaciones: recomendacionesCapturadas };
  }

  async function guardarBorrador(eventoFormulario?: FormEvent) {
    eventoFormulario?.preventDefault();
    setAvisoOperacion(null);
    const formularioEvaluacion = leerFormulario(false);
    if (!formularioEvaluacion) return;
    setGuardando(true);
    try {
      establecerProyectoAsignado(await EvaluadorApi.guardarBorrador(proyectoId, formularioEvaluacion));
      setAvisoOperacion({ tipo: 'exito', texto: `Borrador guardado a las ${new Date().toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })}.` });
    } catch (errorOperacion) {
      setAvisoOperacion({ tipo: 'error', texto: mensajeDe(errorOperacion) });
    } finally {
      setGuardando(false);
    }
  }

  function pedirConfirmacionDeEnvio() {
    setAvisoOperacion(null);
    if (leerFormulario(true)) setConfirmandoEnvio(true);
  }

  async function enviarEvaluacionDefinitiva() {
    const formularioEvaluacion = leerFormulario(true);
    if (!formularioEvaluacion) { setConfirmandoEnvio(false); return; }
    setGuardando(true);
    try {
      establecerProyectoAsignado(await EvaluadorApi.enviar(proyectoId, formularioEvaluacion));
      setConfirmandoEnvio(false);
      setAvisoOperacion({ tipo: 'exito', texto: 'Tu evaluación fue enviada. Gracias por tu participación.' });
    } catch (errorOperacion) {
      setConfirmandoEnvio(false);
      setAvisoOperacion({ tipo: 'error', texto: mensajeDe(errorOperacion) });
    } finally {
      setGuardando(false);
    }
  }

  return (
    <>
      <Link to="/mis-proyectos" className="mb-4 inline-flex items-center gap-1.5 text-sm font-medium text-primary hover:underline">
        <ArrowLeft className="h-4 w-4" aria-hidden /> Mis proyectos
      </Link>
      <Encabezado titulo={`Evaluación · ${proyecto.clave}`} descripcion={proyecto.titulo}
                  acciones={<EvaluacionBadge estadoEvaluacion={evaluacion?.estado ?? null} />} />

      <div className="grid gap-6 xl:grid-cols-3">
        <Tarjeta className="h-fit p-5 xl:col-span-1">
          <h2 className="mb-3 font-semibold text-navy">Datos del proyecto</h2>
          <dl className="space-y-3 text-sm">
            <div><dt className={claseEtiquetaDato}>Categoría</dt><dd>{proyecto.categoria}</dd></div>
            <div><dt className={claseEtiquetaDato}>Área</dt><dd>{proyecto.area}</dd></div>
            <div><dt className={claseEtiquetaDato}>Resumen</dt><dd className="text-muted">{proyecto.resumen ?? 'Sin resumen.'}</dd></div>
          </dl>
          <p className="mt-4 flex items-start gap-2 rounded-xl bg-slate-50 p-3 text-xs text-muted">
            <LockKeyhole className="mt-0.5 h-4 w-4 shrink-0" aria-hidden /> Por imparcialidad no se muestran institución ni autores. Tu evaluación es confidencial.
          </p>
        </Tarjeta>

        <Tarjeta className="p-5 xl:col-span-2">
          {!editable && (
            <div className="mb-4"><Alerta tipo="exito" titulo="Evaluación enviada">Se envió el {fecha(evaluacion?.fechaEnvio)}. Ya no puede modificarse.</Alerta></div>
          )}
          {avisoOperacion && <div className="mb-4"><Alerta tipo={avisoOperacion.tipo}>{avisoOperacion.texto}</Alerta></div>}
          {erroresDeValidacion.length > 0 && (
            <div className="mb-4"><Alerta tipo="error" titulo="Revisa estos puntos">
              <ul className="list-disc pl-5">{erroresDeValidacion.map((mensajeValidacion) => <li key={mensajeValidacion}>{mensajeValidacion}</li>)}</ul>
            </Alerta></div>
          )}

          <form onSubmit={guardarBorrador} className="space-y-5" noValidate>
            <div>
              <label htmlFor="calificacion" className="mb-1 block text-sm font-medium">Calificación promedio (0 a 100)</label>
              <input id="calificacion" type="number" inputMode="decimal" min={0} max={100} step={0.01} disabled={!editable}
                     className={`${claseCampo} max-w-[10rem]`} value={calificacionCapturada} onChange={(eventoCambio) => setCalificacionCapturada(eventoCambio.target.value)} />
            </div>
            <div>
              <label htmlFor="observaciones" className="mb-1 block text-sm font-medium">Observaciones <span className="text-danger">(obligatorias para enviar)</span></label>
              <textarea id="observaciones" rows={6} maxLength={5000} disabled={!editable} className={claseCampo} value={observacionesCapturadas}
                        onChange={(eventoCambio) => setObservacionesCapturadas(eventoCambio.target.value)} placeholder="Fortalezas, hallazgos y puntos a mejorar del proyecto" />
              <p className="mt-1 text-right text-xs text-muted">{observacionesCapturadas.length}/5000</p>
            </div>
            <div>
              <label htmlFor="recomendaciones" className="mb-1 block text-sm font-medium">Recomendaciones</label>
              <textarea id="recomendaciones" rows={4} maxLength={5000} disabled={!editable} className={claseCampo} value={recomendacionesCapturadas}
                        onChange={(eventoCambio) => setRecomendacionesCapturadas(eventoCambio.target.value)} placeholder="Sugerencias para los autores" />
              <p className="mt-1 text-right text-xs text-muted">{recomendacionesCapturadas.length}/5000</p>
            </div>
            {editable && (
              <div className="flex flex-wrap justify-end gap-3 border-t border-line pt-4">
                <Boton type="submit" variante="secundario" cargando={guardando && !confirmandoEnvio}><Save className="h-4 w-4" aria-hidden /> Guardar borrador</Boton>
                <Boton onClick={pedirConfirmacionDeEnvio} disabled={guardando}><Send className="h-4 w-4" aria-hidden /> Enviar evaluación definitiva</Boton>
              </div>
            )}
          </form>
        </Tarjeta>
      </div>

      {confirmandoEnvio && (
        <ModalConfirmar titulo="Enviar evaluación definitiva" textoConfirmar="Sí, enviar definitivamente" enviando={guardando}
                        onConfirmar={enviarEvaluacionDefinitiva} onCerrar={() => setConfirmandoEnvio(false)}>
          <p>Vas a enviar tu evaluación del proyecto <strong>{proyecto.clave}</strong> con una calificación de <strong>{calificacionCapturada}</strong>.</p>
          <Alerta tipo="aviso" titulo="Esta acción no se puede deshacer">Una vez enviada, no podrás modificarla ni eliminarla.</Alerta>
        </ModalConfirmar>
      )}
    </>
  );
}
