import { Database, RotateCcw } from 'lucide-react';
import { useState } from 'react';
import { mensajeDe } from '../api/client';
import { DemoApi } from '../api/endpoints';
import { useDatosDemo } from '../demo/DemoContext';
import { ModalConfirmar } from './Modal';
import { Alerta } from './ui';

type OperacionDemo = 'reiniciar' | 'cargar';

const TEXTOS_POR_OPERACION: Record<OperacionDemo, { titulo: string; confirmar: string; explicacion: string }> = {
  reiniciar: {
    titulo: 'Reiniciar a 0',
    confirmar: 'Sí, reiniciar',
    explicacion: 'Se eliminarán todas las asignaciones, evaluaciones y notificaciones. Los proyectos quedarán en 0 / Sin iniciar. Usuarios y proyectos se conservan.',
  },
  cargar: {
    titulo: 'Cargar datos de prueba',
    confirmar: 'Sí, cargar',
    explicacion: 'Se restablecen los escenarios de prueba (completo, pendiente, sin iniciar, conflictos y cargas). Se reemplaza el avance actual.',
  },
};

/** Controles de demo. Solo se renderizan en desarrollo (import.meta.env.DEV) y únicamente para el Organizador. */
export default function ControlesDemo() {
  const { notificarCambioDeDatosDemo } = useDatosDemo();
  const [operacionPorConfirmar, setOperacionPorConfirmar] = useState<OperacionDemo | null>(null);
  const [operacionEnCurso, setOperacionEnCurso] = useState(false);
  const [resultadoOperacion, setResultadoOperacion] = useState<{ tipo: 'exito' | 'error'; texto: string } | null>(null);

  async function ejecutarOperacionConfirmada() {
    if (!operacionPorConfirmar) return;
    setOperacionEnCurso(true);
    try {
      const resumenOperacion = operacionPorConfirmar === 'reiniciar'
        ? await DemoApi.reiniciarACero()
        : await DemoApi.cargarDatosDePrueba();
      setResultadoOperacion({ tipo: 'exito', texto: resumenOperacion.mensaje });
      notificarCambioDeDatosDemo();
    } catch (errorOperacion) {
      setResultadoOperacion({ tipo: 'error', texto: mensajeDe(errorOperacion) });
    } finally {
      setOperacionEnCurso(false);
      setOperacionPorConfirmar(null);
    }
  }

  const claseBotonDiscreto = 'flex w-full items-center gap-2 rounded-lg px-2.5 py-1.5 text-left text-xs font-medium text-muted hover:bg-slate-100 hover:text-ink';

  return (
    <div className="rounded-xl border border-dashed border-slate-300 p-2" aria-label="Controles de demostración">
      <p className="px-2.5 pb-1 text-[11px] font-semibold uppercase tracking-wide text-muted">Modo demo · solo desarrollo</p>
      <button type="button" className={claseBotonDiscreto} onClick={() => setOperacionPorConfirmar('reiniciar')}>
        <RotateCcw className="h-3.5 w-3.5" aria-hidden /> Reiniciar a 0
      </button>
      <button type="button" className={claseBotonDiscreto} onClick={() => setOperacionPorConfirmar('cargar')}>
        <Database className="h-3.5 w-3.5" aria-hidden /> Cargar datos de prueba
      </button>
      {resultadoOperacion && (
        <div className="mt-2"><Alerta tipo={resultadoOperacion.tipo === 'exito' ? 'exito' : 'error'}>{resultadoOperacion.texto}</Alerta></div>
      )}

      {operacionPorConfirmar && (
        <ModalConfirmar titulo={TEXTOS_POR_OPERACION[operacionPorConfirmar].titulo}
                        textoConfirmar={TEXTOS_POR_OPERACION[operacionPorConfirmar].confirmar}
                        esAccionPeligrosa={operacionPorConfirmar === 'reiniciar'} enviando={operacionEnCurso}
                        onConfirmar={ejecutarOperacionConfirmada} onCerrar={() => setOperacionPorConfirmar(null)}>
          <p>{TEXTOS_POR_OPERACION[operacionPorConfirmar].explicacion}</p>
          <Alerta tipo="aviso" titulo="Solo para demostración">La bitácora de auditoría no se borra: queda constancia de esta acción.</Alerta>
        </ModalConfirmar>
      )}
    </div>
  );
}
