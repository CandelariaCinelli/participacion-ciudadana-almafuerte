import { URLS_PORTALES } from './configuracion';
import type { Rol } from './tipos';

export const CLAVE_ULTIMA_ACTIVIDAD = 'almavota_ultima_actividad_humana';

interface DatosToken { rol?: Rol; sub?: string; }

/** Lee y valida el rol del JWT local, eliminando tokens vencidos o malformados. */
export function obtenerRolSesion(): Rol | null {
  const token = localStorage.getItem('almavota_token');
  if (!token) return null;
  try {
    const segmento = token.split('.')[1];
    if (!segmento) throw new Error('El token no contiene datos de sesión.');
    const base64 = segmento.replace(/-/g, '+').replace(/_/g, '/');
    const payload = JSON.parse(atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '='))) as DatosToken & { exp?: number };
    const rolesPermitidos: Rol[] = ['CIUDADANO', 'ADMINISTRADOR', 'AUDITOR'];
    if (!payload.exp || payload.exp * 1000 <= Date.now() || !payload.rol || !rolesPermitidos.includes(payload.rol)) {
      cerrarSesion();
      return null;
    }
    return payload.rol;
  } catch {
    cerrarSesion();
    return null;
  }
}

/** Devuelve el token actual para transferirlo al frontend del rol correspondiente. */
export function obtenerTokenSesion(): string | null {
  return localStorage.getItem('almavota_token');
}

/** Construye la URL de destino para roles externos o indica que el administrador queda local. */
export function obtenerUrlFrontend(rol: Rol, token: string): string | null {
  if (rol === 'ADMINISTRADOR') return null;

  return obtenerUrlPortal(rol, token);
}

/** Construye el destino del portal del rol sin descartar la sesión válida. */
export function obtenerUrlPortal(rol: Rol, token: string): string {
  const urlBase = URLS_PORTALES[rol];
  const url = new URL(urlBase, window.location.origin);
  if (rol === 'ADMINISTRADOR') url.pathname = '/admin';
  url.hash = new URLSearchParams({ sesion: token }).toString();
  return url.toString();
}

/** Elimina el token de sesión local del navegador. */
export function cerrarSesion() {
  localStorage.removeItem('almavota_token');
  localStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
}

/** Limpia credenciales rechazadas por el servidor y avisa al contenedor para redirigir al login. */
export function finalizarSesionExpirada() {
  window.dispatchEvent(new CustomEvent('almavota:sesion-expirada', { detail: { motivo: 'servidor' } }));
  cerrarSesion();
}

/** Inicia el reloj local de inactividad al establecer una sesión nueva. */
export function registrarInicioSesion() {
  localStorage.setItem(CLAVE_ULTIMA_ACTIVIDAD, String(Date.now()));
}
