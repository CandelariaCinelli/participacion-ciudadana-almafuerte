import { URLS_PORTALES } from '../configuracion';
export type RolAlmaVota = 'CIUDADANO' | 'ADMINISTRADOR' | 'AUDITOR';
export const CLAVE_ULTIMA_ACTIVIDAD = 'almavota_ultima_actividad_humana';

/** Notifica al portal para ocultar el contenido protegido cuando el backend responde 401. */
export function finalizarSesionExpirada(): void {
  window.dispatchEvent(new CustomEvent('almavota:sesion-expirada', { detail: { motivo: 'servidor' } }));
  localStorage.removeItem('almavota_token');
  localStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
}

/** Inicia el reloj local de inactividad al establecer una sesión nueva. */
export function registrarInicioSesion(): void {
  localStorage.setItem(CLAVE_ULTIMA_ACTIVIDAD, String(Date.now()));
}

/** Genera el enlace al portal autorizado y transfiere el JWT solo en el fragmento local. */
export function urlPortal(rol: RolAlmaVota, token: string): string {
  const urlBase = URLS_PORTALES[rol];
  const url = new URL(urlBase, window.location.origin);
  if (rol === 'ADMINISTRADOR') url.pathname = '/admin';
  url.hash = new URLSearchParams({ sesion: token }).toString();
  return url.toString();
}
