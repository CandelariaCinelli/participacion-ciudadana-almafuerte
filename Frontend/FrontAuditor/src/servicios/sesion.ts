import { URLS_PORTALES } from '../configuracion';
export type RolAlmaVota = 'CIUDADANO' | 'ADMINISTRADOR' | 'AUDITOR';
export const CLAVE_ULTIMA_ACTIVIDAD = 'almavota_ultima_actividad_humana';

/** Limpia credenciales rechazadas por el backend y notifica al portal para cerrar vistas privadas. */
export function finalizarSesionExpirada(): void {
  window.dispatchEvent(new CustomEvent('almavota:sesion-expirada', { detail: { motivo: 'servidor' } }));
  localStorage.removeItem('almavota_token');
  localStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
}

/** Inicia el reloj local de inactividad al establecer una sesión nueva. */
export function registrarInicioSesion(): void {
  localStorage.setItem(CLAVE_ULTIMA_ACTIVIDAD, String(Date.now()));
}

/** Abre el portal correspondiente sin terminar la sesión válida del usuario. */
export function urlPortal(rol: RolAlmaVota, token: string): string {
  const urlBase = URLS_PORTALES[rol];
  const url = new URL(urlBase, window.location.origin);
  if (rol === 'ADMINISTRADOR') url.pathname = '/admin';
  url.hash = new URLSearchParams({ sesion: token }).toString();
  return url.toString();
}
