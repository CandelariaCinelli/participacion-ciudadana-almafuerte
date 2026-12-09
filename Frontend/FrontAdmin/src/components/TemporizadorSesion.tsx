import { useEffect, useRef, useState } from 'react';
import { CLAVE_ULTIMA_ACTIVIDAD } from '../autenticacion';

const DURACION_SESION_MS = 15 * 60 * 1000;
const AVISO_MS = 14 * 60 * 1000;
const EVENTO_SESION_EXPIRADA = 'almavota:sesion-expirada';
const CLAVE_FIN_SESION = 'almavota_fin_sesion';
const CANAL_ACTIVIDAD = 'almavota_actividad_sesion';

/** Coordina el aviso y el cierre local con las demás pestañas del mismo origen. */
export default function TemporizadorSesion({ activo }: { activo: boolean }) {
  const [mostrarAviso, establecerMostrarAviso] = useState(false);
  const continuarRef = useRef<HTMLButtonElement>(null);
  const reiniciarRef = useRef<() => void>(() => undefined);

  useEffect(() => {
    if (!activo || !localStorage.getItem('almavota_token')) return;

    let terminado = false;
    let ultimaActividad = Number(localStorage.getItem(CLAVE_ULTIMA_ACTIVIDAD)) || Date.now();
    if (!localStorage.getItem(CLAVE_ULTIMA_ACTIVIDAD)) {
      localStorage.setItem(CLAVE_ULTIMA_ACTIVIDAD, String(ultimaActividad));
    }
    let temporizadorAviso = 0;
    let temporizadorCierre = 0;
    const canal = typeof BroadcastChannel === 'undefined'
      ? null
      : new BroadcastChannel(CANAL_ACTIVIDAD);

    function limpiarTemporizadores() {
      window.clearTimeout(temporizadorAviso);
      window.clearTimeout(temporizadorCierre);
    }

    function emitirCierre(motivo: string) {
      window.dispatchEvent(new CustomEvent(EVENTO_SESION_EXPIRADA, { detail: { motivo } }));
    }

    function finalizar(motivo: string, sincronizar: boolean, notificarAplicacion = true) {
      if (terminado) return;
      terminado = true;
      limpiarTemporizadores();
      establecerMostrarAviso(false);
      if (sincronizar) {
        localStorage.setItem(CLAVE_FIN_SESION, motivo);
        canal?.postMessage({ tipo: 'fin', motivo });
      }
      localStorage.removeItem('almavota_token');
      localStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
      if (notificarAplicacion) emitirCierre(motivo);
    }

    function programar() {
      limpiarTemporizadores();
      const transcurrido = Date.now() - ultimaActividad;
      if (transcurrido >= DURACION_SESION_MS) {
        finalizar('inactividad', true);
        return;
      }
      establecerMostrarAviso(transcurrido >= AVISO_MS);
      temporizadorAviso = window.setTimeout(
        () => establecerMostrarAviso(true),
        Math.max(0, AVISO_MS - transcurrido),
      );
      temporizadorCierre = window.setTimeout(
        () => finalizar('inactividad', true),
        Math.max(0, DURACION_SESION_MS - transcurrido),
      );
    }

    function registrarActividad(instante: number, sincronizar: boolean) {
      if (terminado || !Number.isFinite(instante) || instante > Date.now() + 2000) return;
      if (instante <= ultimaActividad) return;
      ultimaActividad = instante;
      establecerMostrarAviso(false);
      if (sincronizar) {
        localStorage.setItem(CLAVE_ULTIMA_ACTIVIDAD, String(instante));
        canal?.postMessage({ tipo: 'actividad', instante });
      }
      programar();
    }

    reiniciarRef.current = () => registrarActividad(Date.now(), true);

    function actividadHumana(evento: Event) {
      if (evento.isTrusted) registrarActividad(Date.now(), true);
    }

    function alCambiarAlmacenamiento(evento: StorageEvent) {
      if (evento.key === CLAVE_ULTIMA_ACTIVIDAD && evento.newValue) {
        registrarActividad(Number(evento.newValue), false);
      } else if (evento.key === CLAVE_FIN_SESION && evento.newValue) {
        finalizar(evento.newValue, false);
      } else if (evento.key === 'almavota_token' && evento.newValue === null) {
        finalizar('otra_pestana', false);
      }
    }

    function recibirMensaje(evento: MessageEvent<{ tipo?: string; instante?: number; motivo?: string }>) {
      if (evento.data.tipo === 'actividad') {
        registrarActividad(Number(evento.data.instante), false);
      } else if (evento.data.tipo === 'fin') {
        finalizar(evento.data.motivo ?? 'otra_pestana', false);
      }
    }

    function alExpirarSesion(evento: Event) {
      if (terminado) return;
      const motivo = (evento as CustomEvent<{ motivo?: string }>).detail?.motivo ?? 'servidor';
      finalizar(motivo, true, false);
    }

    function alVolverVisible() {
      if (document.visibilityState === 'visible') programar();
    }

    const eventosHumanos: Array<keyof DocumentEventMap> = ['pointerdown', 'keydown', 'touchstart', 'wheel'];
    eventosHumanos.forEach((nombre) => document.addEventListener(nombre, actividadHumana, { capture: true, passive: true }));
    window.addEventListener('storage', alCambiarAlmacenamiento);
    window.addEventListener(EVENTO_SESION_EXPIRADA, alExpirarSesion);
    document.addEventListener('visibilitychange', alVolverVisible);
    canal?.addEventListener('message', recibirMensaje);
    programar();

    return () => {
      limpiarTemporizadores();
      eventosHumanos.forEach((nombre) => document.removeEventListener(nombre, actividadHumana, true));
      window.removeEventListener('storage', alCambiarAlmacenamiento);
      window.removeEventListener(EVENTO_SESION_EXPIRADA, alExpirarSesion);
      document.removeEventListener('visibilitychange', alVolverVisible);
      canal?.removeEventListener('message', recibirMensaje);
      canal?.close();
      reiniciarRef.current = () => undefined;
    };
  }, [activo]);

  useEffect(() => {
    if (mostrarAviso) continuarRef.current?.focus();
  }, [mostrarAviso]);

  function continuarSesion() {
    reiniciarRef.current();
  }

  if (!activo || !mostrarAviso || !localStorage.getItem('almavota_token')) return null;

  return (
    <div style={{ position: 'fixed', inset: 0, zIndex: 1000, display: 'grid', placeItems: 'center', background: 'rgba(0, 0, 0, 0.55)' }}>
      <div
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="titulo-sesion-por-expirar"
        aria-describedby="descripcion-sesion-por-expirar"
        onKeyDown={(evento) => {
          if (evento.key === 'Tab') {
            evento.preventDefault();
            continuarRef.current?.focus();
          }
        }}
        style={{ maxWidth: 440, margin: 20, padding: 28, borderRadius: 12, background: '#fff', color: '#202124', boxShadow: '0 12px 40px rgba(0,0,0,.3)' }}
      >
        <h2 id="titulo-sesion-por-expirar">Tu sesión está por expirar</h2>
        <p id="descripcion-sesion-por-expirar">
          Se cerrará por inactividad en un minuto. Continuar reinicia este límite local; el vencimiento del token del servidor no cambia.
        </p>
        <button ref={continuarRef} className="button" type="button" onClick={continuarSesion}>
          Continuar sesión
        </button>
      </div>
    </div>
  );
}
