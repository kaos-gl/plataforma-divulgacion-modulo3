import { Link, Navigate, Route, Routes } from 'react-router-dom';
import { rutaInicial, useAuth } from './auth/AuthContext';
import ProtectedRoute from './auth/ProtectedRoute';
import Layout from './components/Layout';
import Auditoria from './pages/Auditoria';
import DetalleAsignacion from './pages/DetalleAsignacion';
import FormularioEvaluacion from './pages/FormularioEvaluacion';
import Login from './pages/Login';
import MisProyectos from './pages/MisProyectos';
import PanelAsignacion from './pages/PanelAsignacion';
import Seguimiento from './pages/Seguimiento';

function Inicio() {
  const { usuario } = useAuth();
  return <Navigate to={usuario ? rutaInicial(usuario.rol) : '/login'} replace />;
}

function NoEncontrada() {
  return (
    <div className="mx-auto mt-16 max-w-md rounded-2xl bg-card p-8 text-center shadow-sm ring-1 ring-line">
      <h1 className="text-lg font-semibold text-navy">Esta página no existe</h1>
      <p className="mt-1 text-sm text-muted">Revisa la dirección o regresa al inicio.</p>
      <Link to="/" className="mt-4 inline-block rounded-lg bg-primary px-4 py-2 text-sm font-medium text-white">Ir al inicio</Link>
    </div>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<Layout />}>
          <Route index element={<Inicio />} />
          <Route element={<ProtectedRoute rolesPermitidos={['ORGANIZADOR']} />}>
            <Route path="/panel" element={<PanelAsignacion />} />
          </Route>
          <Route element={<ProtectedRoute rolesPermitidos={['ORGANIZADOR', 'ADMIN']} />}>
            <Route path="/asignaciones/:proyectoId" element={<DetalleAsignacion />} />
            <Route path="/seguimiento" element={<Seguimiento />} />
          </Route>
          <Route element={<ProtectedRoute rolesPermitidos={['EVALUADOR']} />}>
            <Route path="/mis-proyectos" element={<MisProyectos />} />
            <Route path="/evaluacion/:proyectoId" element={<FormularioEvaluacion />} />
          </Route>
          <Route element={<ProtectedRoute rolesPermitidos={['ADMIN']} />}>
            <Route path="/auditoria" element={<Auditoria />} />
          </Route>
          <Route path="*" element={<NoEncontrada />} />
        </Route>
      </Route>
    </Routes>
  );
}
