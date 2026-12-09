import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react';

interface ContextoDatosDemo {
  /** Se incrementa cada vez que el modo demo cambia los datos; las pantallas lo usan para recargarse solas. */
  versionDatosDemo: number;
  notificarCambioDeDatosDemo: () => void;
}

const ContextoDemo = createContext<ContextoDatosDemo>({ versionDatosDemo: 0, notificarCambioDeDatosDemo: () => undefined });

export function DemoProvider({ children }: { children: ReactNode }) {
  const [versionDatosDemo, setVersionDatosDemo] = useState(0);
  const notificarCambioDeDatosDemo = useCallback(() => setVersionDatosDemo((versionAnterior) => versionAnterior + 1), []);
  const valorContexto = useMemo(() => ({ versionDatosDemo, notificarCambioDeDatosDemo }), [versionDatosDemo, notificarCambioDeDatosDemo]);
  return <ContextoDemo.Provider value={valorContexto}>{children}</ContextoDemo.Provider>;
}

export const useDatosDemo = () => useContext(ContextoDemo);
