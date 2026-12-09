import { X } from 'lucide-react';
import { useEffect, useId, useRef, type ReactNode } from 'react';
import { Boton } from './ui';

interface PropiedadesModal {
  titulo: string;
  onCerrar: () => void;
  children: ReactNode;
  pie?: ReactNode;
  ancho?: 'md' | 'lg' | 'xl';
}

const SELECTOR_ELEMENTOS_ENFOCABLES = 'button, [href], input, select, textarea, [tabindex]:not([tabindex="-1"])';

/** Diálogo accesible: Esc cierra, el foco entra al abrir y regresa al cerrar, el fondo no se desplaza. */
export default function Modal({ titulo, onCerrar, children, pie, ancho = 'md' }: PropiedadesModal) {
  const idDelTitulo = useId();
  const cajaDelDialogo = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const elementoConFocoPrevio = document.activeElement as HTMLElement | null;
    const desbordamientoPrevio = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    cajaDelDialogo.current?.focus();
    const manejarTecla = (eventoTeclado: KeyboardEvent) => {
      if (eventoTeclado.key === 'Escape') onCerrar();
      if (eventoTeclado.key === 'Tab' && cajaDelDialogo.current) {
        const elementosEnfocables = cajaDelDialogo.current.querySelectorAll<HTMLElement>(SELECTOR_ELEMENTOS_ENFOCABLES);
        const elementosActivos = Array.from(elementosEnfocables).filter((elementoEnfocable) => !elementoEnfocable.hasAttribute('disabled'));
        if (elementosActivos.length === 0) return;
        const primerElemento = elementosActivos[0];
        const ultimoElemento = elementosActivos[elementosActivos.length - 1];
        if (eventoTeclado.shiftKey && document.activeElement === primerElemento) {
          eventoTeclado.preventDefault();
          ultimoElemento.focus();
        } else if (!eventoTeclado.shiftKey && document.activeElement === ultimoElemento) {
          eventoTeclado.preventDefault();
          primerElemento.focus();
        }
      }
    };
    document.addEventListener('keydown', manejarTecla);
    return () => {
      document.removeEventListener('keydown', manejarTecla);
      document.body.style.overflow = desbordamientoPrevio;
      elementoConFocoPrevio?.focus();
    };
  }, [onCerrar]);

  const claseAnchoMaximo = ancho === 'xl' ? 'max-w-3xl' : ancho === 'lg' ? 'max-w-xl' : 'max-w-md';
  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-navy/50 p-0 sm:items-center sm:p-4"
      onMouseDown={(eventoRaton) => eventoRaton.target === eventoRaton.currentTarget && onCerrar()}
    >
      <div
        ref={cajaDelDialogo} tabIndex={-1} role="dialog" aria-modal="true" aria-labelledby={idDelTitulo}
        className={`flex max-h-[92vh] w-full flex-col rounded-t-2xl bg-card shadow-xl outline-none sm:rounded-2xl ${claseAnchoMaximo}`}
      >
        <header className="flex items-center justify-between rounded-t-2xl border-b border-line px-5 py-3">
          <h2 id={idDelTitulo} className="text-base font-semibold text-navy">{titulo}</h2>
          <button type="button" onClick={onCerrar} aria-label="Cerrar ventana" className="rounded p-1 text-muted hover:bg-slate-100">
            <X className="h-5 w-5" aria-hidden />
          </button>
        </header>
        <div className="overflow-y-auto p-5">{children}</div>
        {pie && <footer className="flex flex-wrap justify-end gap-2 border-t border-line p-4">{pie}</footer>}
      </div>
    </div>
  );
}

interface PropiedadesModalConfirmar {
  titulo: string;
  children: ReactNode;
  textoConfirmar: string;
  esAccionPeligrosa?: boolean;
  enviando?: boolean;
  onConfirmar: () => void;
  onCerrar: () => void;
}

export function ModalConfirmar({ titulo, children, textoConfirmar, esAccionPeligrosa, enviando, onConfirmar, onCerrar }: PropiedadesModalConfirmar) {
  return (
    <Modal
      titulo={titulo} onCerrar={onCerrar}
      pie={<>
        <Boton variante="secundario" onClick={onCerrar} disabled={enviando}>Cancelar</Boton>
        <Boton variante={esAccionPeligrosa ? 'peligro' : 'primario'} onClick={onConfirmar} cargando={enviando}>{textoConfirmar}</Boton>
      </>}
    >
      <div className="space-y-3 text-sm text-ink">{children}</div>
    </Modal>
  );
}
