import { Link, Navigate, Outlet, useLocation } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';
import type { Rol } from '../api/types';
import { rutaInicial, useAuth } from './AuthContext';

/** Exige sesión y, opcionalmente, uno de los roles indicados. La autorización real siempre se valida en el backend. */
export default function ProtectedRoute({ rolesPermitidos }: { rolesPermitidos?: Rol[] }) {
  const { usuario } = useAuth();
  const ubicacionActual = useLocation();
  if (!usuario) return <Navigate to="/login" replace state={{ desde: ubicacionActual.pathname }} />;
  if (rolesPermitidos && !rolesPermitidos.includes(usuario.rol)) {
    return (
      <div className="mx-auto mt-16 max-w-md rounded-2xl bg-card p-8 text-center shadow-sm ring-1 ring-line" role="alert">
        <ShieldAlert className="mx-auto h-10 w-10 text-danger" aria-hidden />
        <h1 className="mt-3 text-lg font-semibold text-navy">No tienes acceso a esta sección</h1>
        <p className="mt-1 text-sm text-muted">Tu perfil no incluye permisos para ver esta pantalla.</p>
        <Link to={rutaInicial(usuario.rol)} className="mt-4 inline-block rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white hover:brightness-110">
          Ir a mi inicio
        </Link>
      </div>
    );
  }
  return <Outlet />;
}
