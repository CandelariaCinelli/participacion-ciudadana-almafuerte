import { URL_API } from '../configuracion';
import { finalizarSesionExpirada } from './sesion';



/** Ejecuta una consulta y centraliza el cierre de sesión ante 401 sin cerrar ante 403. */
export async function solicitarAuditoria(ruta: string, signal?: AbortSignal): Promise<Response> {
  const token = localStorage.getItem('almavota_token');
  const respuesta = await fetch(`${URL_API}${ruta}`, {
    signal,
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (respuesta.status === 401 && token) finalizarSesionExpirada();
  if (respuesta.status === 403) {
    throw new Error('Tu cuenta no tiene permisos para consultar esta auditoría.');
  }
  return respuesta;
}
