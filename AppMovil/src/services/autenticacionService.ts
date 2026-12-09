import * as SecureStore from 'expo-secure-store';
import { obtenerUrlApi } from './propuestasService';

const CLAVE_TOKEN = 'almavota_token';

interface DatosToken {
  sub?: string;
  rol?: string;
  exp?: number;
}

/** Respuesta real de POST /votos/propuesta: el backend solo devuelve un mensaje. */
export interface ConfirmacionVoto {
  mensaje: string;
}

/** Traduce el estado HTTP a un mensaje comprensible sin exponer el cuerpo técnico de la respuesta. */
function errorDeRespuesta(estado: number, contexto: 'login' | 'voto'): Error {
  const comunes: Record<number, string> = {
    400: 'Revisá los datos ingresados.',
    429: 'Hiciste demasiados intentos. Esperá unos minutos e intentá nuevamente.',
  };
  const especificos: Record<string, Record<number, string>> = {
    login: {
      401: 'Correo o contraseña incorrectos.',
    },
    voto: {
      401: 'Tu sesión venció. Volvé a iniciar sesión.',
      403: 'Tu cuenta debe estar verificada para votar.',
      404: 'La propuesta ya no está disponible.',
      409: 'Ya registraste tu participación en esta propuesta.',
      423: 'La votación de esta propuesta está cerrada.',
    },
  };
  return new Error(
    especificos[contexto][estado] ??
      comunes[estado] ??
      'No se pudo completar la operación. Intentá nuevamente más tarde.'
  );
}

function leerDatosToken(token: string): DatosToken {
  const segmento = token.split('.')[1];
  if (!segmento) throw new Error('El token recibido no tiene un contenido válido.');
  const base64 = segmento.replace(/-/g, '+').replace(/_/g, '/');
  return JSON.parse(
    atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '='))
  ) as DatosToken;
}

export async function iniciarSesionMovil(email: string, password: string): Promise<string> {
  const respuesta = await fetch(`${obtenerUrlApi()}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  });
  if (!respuesta.ok) {
    throw errorDeRespuesta(respuesta.status, 'login');
  }

  const datos = await respuesta.json() as { token?: string };
  if (!datos.token) throw new Error('No se recibió una sesión válida del servidor.');
  const contenido = leerDatosToken(datos.token);
  if (contenido.rol !== 'CIUDADANO' || !contenido.exp || contenido.exp * 1000 <= Date.now()) {
    throw new Error('La aplicación móvil permite ingresar únicamente a cuentas ciudadanas vigentes.');
  }

  await SecureStore.setItemAsync(CLAVE_TOKEN, datos.token);
  return contenido.sub ?? email;
}

export async function cerrarSesionMovil(): Promise<void> {
  await SecureStore.deleteItemAsync(CLAVE_TOKEN);
}

export async function obtenerSesionMovil(): Promise<{ email: string; token: string } | null> {
  const token = await SecureStore.getItemAsync(CLAVE_TOKEN);
  if (!token) return null;
  const contenido = leerDatosToken(token);
  if (!contenido.exp || contenido.exp * 1000 <= Date.now() || contenido.rol !== 'CIUDADANO') {
    await cerrarSesionMovil();
    return null;
  }
  return { email: contenido.sub ?? '', token };
}

export async function votarPropuestaMovil(
  idPropuesta: number,
  voto: 'A_FAVOR' | 'EN_CONTRA'
): Promise<ConfirmacionVoto> {
  const token = await SecureStore.getItemAsync(CLAVE_TOKEN);
  if (!token) throw new Error('Iniciá sesión para emitir tu voto.');

  const respuesta = await fetch(`${obtenerUrlApi()}/votos/propuesta`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${token}`,
    },
    body: JSON.stringify({ idPropuesta, voto }),
  });
  if (!respuesta.ok) {
    throw errorDeRespuesta(respuesta.status, 'voto');
  }
  return await respuesta.json() as ConfirmacionVoto;
}
