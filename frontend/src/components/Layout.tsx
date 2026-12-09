import { ClipboardCheck, ClipboardList, Globe2, LayoutDashboard, LogOut, Menu, ScrollText, ShieldCheck, X, type LucideIcon } from 'lucide-react';
import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router-dom';
import type { Rol } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import ControlesDemo from './ControlesDemo';
import { Boton } from './ui';

interface ElementoMenu { ruta: string; texto: string; Icono: LucideIcon }

const MENU_POR_ROL: Record<Rol, ElementoMenu[]> = {
  ORGANIZADOR: [
    { ruta: '/panel', texto: 'Panel de asignación', Icono: LayoutDashboard },
    { ruta: '/seguimiento', texto: 'Seguimiento', Icono: ClipboardCheck },
  ],
  EVALUADOR: [{ ruta: '/mis-proyectos', texto: 'Mis proyectos asignados', Icono: ClipboardList }],
  ADMIN: [
    { ruta: '/seguimiento', texto: 'Seguimiento (lectura)', Icono: ClipboardCheck },
    { ruta: '/auditoria', texto: 'Auditoría', Icono: ScrollText },
  ],
};

export const ETIQUETA_ROL: Record<Rol, string> = { ORGANIZADOR: 'Organizador', EVALUADOR: 'Evaluador', ADMIN: 'Administrador' };

/** Separación de roles siempre visible: qué puede hacer cada perfil. */
const PERMISOS_VISIBLES_POR_ROL: Record<Rol, { resumen: string; clases: string }> = {
  ORGANIZADOR: { resumen: 'Opera: asigna, notifica y monitorea', clases: 'bg-primary-soft text-primary' },
  EVALUADOR: { resumen: 'Solo califica sus proyectos asignados', clases: 'bg-success-soft text-success' },
  ADMIN: { resumen: 'Solo lectura + auditoría', clases: 'bg-slate-200 text-slate-700' },
};

export function Logo({ tamano = 'h-10 w-10' }: { tamano?: string }) {
  const [logoNoDisponible, setLogoNoDisponible] = useState(false);
  return logoNoDisponible
    ? <Globe2 className={`${tamano} text-primary`} aria-hidden />
    : <img src="/logo-planeta-sin-fondo.png" alt="Logotipo de la plataforma" className={`${tamano} object-contain`} onError={() => setLogoNoDisponible(true)} />;
}

export default function Layout() {
  const { usuario, cerrarSesion } = useAuth();
  const [menuMovilAbierto, setMenuMovilAbierto] = useState(false);
  const ubicacionActual = useLocation();
  useEffect(() => setMenuMovilAbierto(false), [ubicacionActual.pathname]);
  if (!usuario) return null;

  const permisosDelRol = PERMISOS_VISIBLES_POR_ROL[usuario.rol];
  const mostrarControlesDemo = import.meta.env.DEV && usuario.rol === 'ORGANIZADOR';

  const cabeceraMarca = (
    <div className="flex items-center gap-3">
      <Logo />
      <div className="leading-tight">
        <p className="text-sm font-semibold text-navy">Divulgación científica</p>
        <p className="text-xs text-muted">Módulo 3 · Evaluación</p>
      </div>
    </div>
  );

  const contenidoLateral = (
    <div className="flex h-full flex-col">
      {cabeceraMarca}
      <div className={`mt-5 rounded-xl px-3 py-2 text-xs ${permisosDelRol.clases}`}>
        <p className="font-semibold">{ETIQUETA_ROL[usuario.rol]}</p>
        <p>{permisosDelRol.resumen}</p>
      </div>
      <nav aria-label="Navegación principal" className="mt-4 flex flex-col gap-1">
        {MENU_POR_ROL[usuario.rol].map(({ ruta, texto, Icono }) => (
          <NavLink
            key={ruta} to={ruta}
            className={({ isActive }) => `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${isActive ? 'bg-primary-soft text-primary' : 'text-ink hover:bg-slate-100'}`}
          >
            <Icono className="h-5 w-5" aria-hidden /> {texto}
          </NavLink>
        ))}
      </nav>
      {mostrarControlesDemo && <div className="mt-auto pt-6"><ControlesDemo /></div>}
    </div>
  );

  return (
    <div className="flex min-h-full bg-surface">
      <aside className="hidden w-64 shrink-0 border-r border-line bg-white p-4 lg:block">{contenidoLateral}</aside>

      {menuMovilAbierto && (
        <div className="fixed inset-0 z-40 lg:hidden">
          <div className="absolute inset-0 bg-navy/40" onClick={() => setMenuMovilAbierto(false)} aria-hidden />
          <aside className="relative h-full w-72 max-w-[85%] bg-white p-4" aria-label="Menú lateral">
            <button type="button" onClick={() => setMenuMovilAbierto(false)} aria-label="Cerrar menú" className="absolute right-3 top-3 rounded p-1 text-muted hover:bg-slate-100">
              <X className="h-5 w-5" aria-hidden />
            </button>
            {contenidoLateral}
          </aside>
        </div>
      )}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center justify-between gap-3 border-b border-line bg-white px-4 py-3">
          <button type="button" onClick={() => setMenuMovilAbierto(true)} aria-label="Abrir menú" className="rounded p-1.5 text-navy hover:bg-slate-100 lg:hidden">
            <Menu className="h-6 w-6" aria-hidden />
          </button>
          <div className="ml-auto flex items-center gap-3">
            <div className="text-right leading-tight">
              <p className="text-sm font-medium text-ink">{usuario.nombre}</p>
              <p className="inline-flex items-center gap-1 text-xs text-muted"><ShieldCheck className="h-3.5 w-3.5" aria-hidden />{ETIQUETA_ROL[usuario.rol]}</p>
            </div>
            <Boton variante="secundario" onClick={cerrarSesion} className="!px-3 !py-1.5">
              <LogOut className="h-4 w-4" aria-hidden /> <span className="hidden sm:inline">Cerrar sesión</span>
            </Boton>
          </div>
        </header>
        <main className="flex-1 p-4 sm:p-6 lg:p-8"><Outlet /></main>
      </div>
    </div>
  );
}
