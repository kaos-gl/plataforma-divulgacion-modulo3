import { AlertTriangle, CheckCircle2, Eye, Info, Loader2, XCircle } from 'lucide-react';
import type { ButtonHTMLAttributes, ReactNode } from 'react';

type VarianteBoton = 'primario' | 'secundario' | 'peligro' | 'fantasma';
const CLASES_POR_VARIANTE: Record<VarianteBoton, string> = {
  primario: 'bg-primary text-white shadow-sm hover:brightness-110 disabled:bg-primary/40 disabled:shadow-none',
  secundario: 'border border-slate-300 bg-white text-ink hover:bg-slate-50 disabled:text-muted disabled:hover:bg-white',
  peligro: 'bg-danger text-white shadow-sm hover:brightness-110 disabled:bg-danger/40',
  fantasma: 'text-primary hover:bg-primary-soft disabled:text-muted disabled:hover:bg-transparent',
};

export function Boton({ variante = 'primario', cargando, children, className = '', ...propiedadesBoton }:
  ButtonHTMLAttributes<HTMLButtonElement> & { variante?: VarianteBoton; cargando?: boolean }) {
  return (
    <button
      type="button"
      {...propiedadesBoton}
      disabled={propiedadesBoton.disabled || cargando}
      className={`inline-flex items-center justify-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition disabled:cursor-not-allowed ${CLASES_POR_VARIANTE[variante]} ${className}`}
    >
      {cargando && <Loader2 className="h-4 w-4 animate-spin" aria-hidden />}
      {children}
    </button>
  );
}

type TipoAlerta = 'error' | 'aviso' | 'exito' | 'info';
const ESTILOS_DE_ALERTA: Record<TipoAlerta, { clasesCaja: string; Icono: typeof Info; etiquetaPorDefecto: string }> = {
  error: { clasesCaja: 'border-danger/30 bg-danger-soft text-danger', Icono: XCircle, etiquetaPorDefecto: 'Error' },
  aviso: { clasesCaja: 'border-warning/30 bg-warning-soft text-warning', Icono: AlertTriangle, etiquetaPorDefecto: 'Atención' },
  exito: { clasesCaja: 'border-success/30 bg-success-soft text-success', Icono: CheckCircle2, etiquetaPorDefecto: 'Listo' },
  info: { clasesCaja: 'border-primary/20 bg-primary-soft text-navy', Icono: Info, etiquetaPorDefecto: 'Información' },
};

/** Estados siempre con icono + texto + color (accesibilidad). */
export function Alerta({ tipo, titulo, children }: { tipo: TipoAlerta; titulo?: string; children?: ReactNode }) {
  const { clasesCaja, Icono, etiquetaPorDefecto } = ESTILOS_DE_ALERTA[tipo];
  return (
    <div role={tipo === 'error' ? 'alert' : 'status'} className={`flex gap-3 rounded-xl border p-3 text-sm ${clasesCaja}`}>
      <Icono className="mt-0.5 h-5 w-5 shrink-0" aria-hidden />
      <div>
        <p className="font-semibold">{titulo ?? etiquetaPorDefecto}</p>
        {children && <div className="mt-0.5">{children}</div>}
      </div>
    </div>
  );
}

/** Aviso visible para el rol ADMIN: puede consultar pero no operar. */
export function AvisoSoloLectura() {
  return (
    <div className="mb-4 flex items-start gap-2 rounded-xl border border-slate-300 bg-slate-100 px-3 py-2 text-sm text-slate-700" role="note">
      <Eye className="mt-0.5 h-4 w-4 shrink-0" aria-hidden />
      <p><strong>Modo solo lectura.</strong> El administrador consulta y audita; las asignaciones y notificaciones las opera el organizador.</p>
    </div>
  );
}

export function Cargando({ texto = 'Cargando…' }: { texto?: string }) {
  return (
    <div className="flex items-center justify-center gap-2 p-10 text-sm text-muted" role="status">
      <Loader2 className="h-5 w-5 animate-spin" aria-hidden /> {texto}
    </div>
  );
}

export function Vacio({ icono, titulo, texto }: { icono: ReactNode; titulo: string; texto?: string }) {
  return (
    <div className="flex flex-col items-center gap-2 p-10 text-center">
      <div className="text-muted" aria-hidden>{icono}</div>
      <p className="font-medium text-navy">{titulo}</p>
      {texto && <p className="max-w-sm text-sm text-muted">{texto}</p>}
    </div>
  );
}

export function Encabezado({ titulo, descripcion, acciones }: { titulo: string; descripcion?: string; acciones?: ReactNode }) {
  return (
    <div className="mb-6 flex flex-wrap items-start justify-between gap-3">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-navy">{titulo}</h1>
        {descripcion && <p className="mt-1 max-w-3xl text-sm text-muted">{descripcion}</p>}
      </div>
      {acciones}
    </div>
  );
}

export const Tarjeta = ({ children, className = '' }: { children: ReactNode; className?: string }) => (
  <section className={`rounded-2xl bg-card shadow-sm ring-1 ring-line ${className}`}>{children}</section>
);

export const claseCampo =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-ink placeholder:text-muted disabled:bg-slate-100 disabled:text-muted';

/** Clase común para las cabeceras de tabla (clara, institucional). */
export const claseCabeceraTabla = 'border-b border-line bg-slate-50 text-left text-xs font-semibold uppercase tracking-wide text-muted';
