import { Eye, EyeOff, LogIn } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { mensajeDe } from '../api/client';
import { rutaInicial, useAuth } from '../auth/AuthContext';
import { Logo } from '../components/Layout';
import { Alerta, Boton, claseCampo } from '../components/ui';

const CUENTAS_DE_PRUEBA = [
  ['Organizador', 'organizador1@plataforma.test'],
  ['Evaluador', 'eva01@plataforma.test'],
  ['Administrador', 'admin@plataforma.test'],
];

export default function Login() {
  const { usuario, iniciarSesion, sesionExpirada } = useAuth();
  const navegar = useNavigate();
  const ubicacionActual = useLocation();
  const [correoElectronico, setCorreoElectronico] = useState('');
  const [contrasena, setContrasena] = useState('');
  const [contrasenaVisible, setContrasenaVisible] = useState(false);
  const [mensajeError, setMensajeError] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  if (usuario) return <Navigate to={rutaInicial(usuario.rol)} replace />;

  async function enviarCredenciales(eventoFormulario: FormEvent) {
    eventoFormulario.preventDefault();
    setMensajeError(null);
    if (!correoElectronico.trim() || !contrasena) {
      setMensajeError('Escribe tu correo electrónico y tu contraseña.');
      return;
    }
    setEnviando(true);
    try {
      const usuarioAutenticado = await iniciarSesion(correoElectronico, contrasena);
      const rutaDeOrigen = (ubicacionActual.state as { desde?: string } | null)?.desde;
      navegar(rutaDeOrigen && rutaDeOrigen !== '/login' ? rutaDeOrigen : rutaInicial(usuarioAutenticado.rol), { replace: true });
    } catch (errorOperacion) {
      setMensajeError(mensajeDe(errorOperacion));
      setEnviando(false);
    }
  }

  return (
    <div className="flex min-h-full items-center justify-center bg-surface p-4">
      <div className="w-full max-w-md overflow-hidden rounded-2xl bg-card shadow-lg ring-1 ring-line">
        <div className="flex flex-col items-center border-b-4 border-primary px-6 py-8 text-center">
          <Logo tamano="h-20 w-20" />
          <h1 className="mt-3 text-xl font-semibold text-navy">Divulgación científica</h1>
          <p className="text-sm text-muted">Asignación y evaluación de proyectos</p>
        </div>
        <form onSubmit={enviarCredenciales} className="space-y-4 p-6" noValidate>
          {sesionExpirada && <Alerta tipo="aviso" titulo="Tu sesión terminó">Por seguridad, vuelve a iniciar sesión para continuar.</Alerta>}
          {mensajeError && <Alerta tipo="error" titulo="No pudimos iniciar tu sesión">{mensajeError}</Alerta>}
          <div>
            <label htmlFor="correo" className="mb-1 block text-sm font-medium">Correo electrónico</label>
            <input id="correo" type="email" autoComplete="username" className={claseCampo} value={correoElectronico} maxLength={254}
                   onChange={(eventoCambio) => setCorreoElectronico(eventoCambio.target.value)} placeholder="nombre@institucion.mx" />
          </div>
          <div>
            <label htmlFor="contrasena" className="mb-1 block text-sm font-medium">Contraseña</label>
            <div className="relative">
              <input id="contrasena" type={contrasenaVisible ? 'text' : 'password'} autoComplete="current-password" className={`${claseCampo} pr-11`}
                     value={contrasena} maxLength={100} onChange={(eventoCambio) => setContrasena(eventoCambio.target.value)} />
              <button type="button" onClick={() => setContrasenaVisible(!contrasenaVisible)} aria-label={contrasenaVisible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                      className="absolute right-1 top-1/2 -translate-y-1/2 rounded p-2 text-muted hover:text-ink">
                {contrasenaVisible ? <EyeOff className="h-4 w-4" aria-hidden /> : <Eye className="h-4 w-4" aria-hidden />}
              </button>
            </div>
          </div>
          <Boton type="submit" cargando={enviando} className="w-full">
            <LogIn className="h-4 w-4" aria-hidden /> Iniciar sesión
          </Boton>

          {import.meta.env.DEV && (
            <div className="rounded-xl border border-dashed border-slate-300 p-3 text-xs text-muted">
              <p className="mb-1 font-semibold text-ink">Cuentas de prueba (solo desarrollo)</p>
              <p className="mb-2">Contraseña: <code>Prueba#2026</code></p>
              <div className="flex flex-wrap gap-2">
                {CUENTAS_DE_PRUEBA.map(([etiquetaRol, correoDePrueba]) => (
                  <button key={correoDePrueba} type="button" onClick={() => { setCorreoElectronico(correoDePrueba); setContrasena('Prueba#2026'); }}
                          className="rounded-full border border-slate-300 px-2.5 py-1 hover:bg-slate-100">{etiquetaRol}</button>
                ))}
              </div>
            </div>
          )}
        </form>
      </div>
    </div>
  );
}
