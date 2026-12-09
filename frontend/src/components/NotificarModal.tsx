import { useState } from 'react';
import { mensajeDe } from '../api/client';
import { OrganizadorApi } from '../api/endpoints';
import type { ProyectoAsignacionDetalle } from '../api/types';
import { ModalConfirmar } from './Modal';
import { Alerta } from './ui';

interface PropiedadesNotificarModal {
  proyectoId: number;
  claveProyecto: string;
  onCerrar: () => void;
  onNotificado: (detalleActualizado: ProyectoAsignacionDetalle) => void;
}

/** Paso 2: notifica a los 3 evaluadores (desde el panel o desde el detalle del proyecto). */
export default function NotificarModal({ proyectoId, claveProyecto, onCerrar, onNotificado }: PropiedadesNotificarModal) {
  const [enviando, setEnviando] = useState(false);
  const [mensajeError, setMensajeError] = useState<string | null>(null);

  async function confirmarNotificacion() {
    setEnviando(true);
    setMensajeError(null);
    try {
      onNotificado(await OrganizadorApi.notificar(proyectoId));
    } catch (errorOperacion) {
      setMensajeError(mensajeDe(errorOperacion));
      setEnviando(false);
    }
  }

  return (
    <ModalConfirmar titulo="Notificar asignación" textoConfirmar="Sí, notificar" enviando={enviando}
                    onConfirmar={confirmarNotificacion} onCerrar={onCerrar}>
      {mensajeError && <Alerta tipo="error">{mensajeError}</Alerta>}
      <p>Se notificará a los 3 evaluadores del proyecto <strong>{claveProyecto}</strong> y podrán verlo en «Mis proyectos asignados».</p>
      <Alerta tipo="aviso" titulo="Después de notificar">Cambiar o retirar a un evaluador exigirá escribir un motivo.</Alerta>
    </ModalConfirmar>
  );
}
