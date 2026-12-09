import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError, mensajeDe } from './api/client';
import { useDatosDemo } from './demo/DemoContext';

export interface ErrorDeCarga { mensaje: string; codigoEstadoHttp: number }

/**
 * Carga de datos con estados de cargando / error. `recargar` vuelve a consultar sin parpadeo.
 * Se recarga sola cuando el modo demo reinicia o carga datos de prueba (versionDatosDemo).
 */
export function useCarga<TipoDatos>(funcionDeCarga: () => Promise<TipoDatos>, dependencias: unknown[]) {
  const [datosRecibidos, establecerDatosRecibidos] = useState<TipoDatos | null>(null);
  const [errorDeCarga, setErrorDeCarga] = useState<ErrorDeCarga | null>(null);
  const [cargando, setCargando] = useState(true);
  const numeroDeSolicitudVigente = useRef(0);
  const { versionDatosDemo } = useDatosDemo();

  const ejecutarCarga = useCallback(() => {
    const numeroDeSolicitudPropia = ++numeroDeSolicitudVigente.current;
    setCargando(true);
    funcionDeCarga()
      .then((resultadoCarga) => {
        if (numeroDeSolicitudPropia === numeroDeSolicitudVigente.current) {
          establecerDatosRecibidos(resultadoCarga);
          setErrorDeCarga(null);
        }
      })
      .catch((errorCapturado: unknown) => {
        if (numeroDeSolicitudPropia === numeroDeSolicitudVigente.current) {
          setErrorDeCarga({
            mensaje: mensajeDe(errorCapturado),
            codigoEstadoHttp: errorCapturado instanceof ApiError ? errorCapturado.codigoEstadoHttp : 0,
          });
        }
      })
      .finally(() => {
        if (numeroDeSolicitudPropia === numeroDeSolicitudVigente.current) setCargando(false);
      });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...dependencias, versionDatosDemo]);

  useEffect(() => { ejecutarCarga(); }, [ejecutarCarga]);
  return { datosRecibidos, establecerDatosRecibidos, errorDeCarga, cargando, recargar: ejecutarCarga };
}

export function useRetardo<TipoValor>(valorOriginal: TipoValor, milisegundosDeEspera = 350): TipoValor {
  const [valorConRetardo, setValorConRetardo] = useState(valorOriginal);
  useEffect(() => {
    const temporizadorDeEspera = setTimeout(() => setValorConRetardo(valorOriginal), milisegundosDeEspera);
    return () => clearTimeout(temporizadorDeEspera);
  }, [valorOriginal, milisegundosDeEspera]);
  return valorConRetardo;
}
