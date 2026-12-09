import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { AuthApi } from '../api/endpoints';
import { alSesionExpirada, borrarSesion, guardarSesion, leerSesion } from '../api/client';
import type { Rol, Usuario } from '../api/types';

interface ContextoAutenticacion {
  usuario: Usuario | null;
  iniciarSesion: (correoElectronico: string, contrasena: string) => Promise<Usuario>;
  cerrarSesion: () => void;
  sesionExpirada: boolean;
}

const ContextoAuth = createContext<ContextoAutenticacion | null>(null);

export const rutaInicial = (rolUsuario: Rol) =>
  rolUsuario === 'ORGANIZADOR' ? '/panel' : rolUsuario === 'EVALUADOR' ? '/mis-proyectos' : '/seguimiento';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(() => leerSesion()?.usuario ?? null);
  const [sesionExpirada, setSesionExpirada] = useState(false);

  const cerrarSesion = useCallback(() => { borrarSesion(); setUsuario(null); }, []);

  useEffect(() => {
    alSesionExpirada(() => { borrarSesion(); setUsuario(null); setSesionExpirada(true); });
    return () => alSesionExpirada(null);
  }, []);

  const iniciarSesion = useCallback(async (correoElectronico: string, contrasena: string) => {
    const respuestaLogin = await AuthApi.login(correoElectronico.trim(), contrasena);
    guardarSesion(respuestaLogin);
    setSesionExpirada(false);
    setUsuario(respuestaLogin.usuario);
    return respuestaLogin.usuario;
  }, []);

  const valorContexto = useMemo(
    () => ({ usuario, iniciarSesion, cerrarSesion, sesionExpirada }),
    [usuario, iniciarSesion, cerrarSesion, sesionExpirada],
  );
  return <ContextoAuth.Provider value={valorContexto}>{children}</ContextoAuth.Provider>;
}

export function useAuth(): ContextoAutenticacion {
  const contextoAutenticacion = useContext(ContextoAuth);
  if (!contextoAutenticacion) throw new Error('useAuth debe usarse dentro de AuthProvider');
  return contextoAutenticacion;
}
