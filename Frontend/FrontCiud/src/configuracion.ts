/** Valores de entorno del portal. Se definen en .env.local (ver .env.example); no contienen secretos. */

function leerUrl(valor: string | undefined, porDefecto: string): string {
  return (valor?.trim() || porDefecto).replace(/\/+$/, '');
}

/** URL base del backend Spring Boot. */
export const URL_API = leerUrl(import.meta.env.VITE_API_URL, 'http://localhost:8080');

/** Destinos de los portales por rol, usados para la redirección tras iniciar sesión. */
export const URLS_PORTALES = {
  ADMINISTRADOR: leerUrl(import.meta.env.VITE_FRONTEND_ADMIN_URL, 'http://localhost:5173'),
  CIUDADANO: leerUrl(import.meta.env.VITE_FRONTEND_CIUDADANO_URL, 'http://localhost:5174'),
  AUDITOR: leerUrl(import.meta.env.VITE_FRONTEND_AUDITOR_URL, 'http://localhost:5175'),
} as const;
