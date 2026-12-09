import { execFileSync } from 'node:child_process';
import path from 'node:path';
import { expect, type APIRequestContext } from '@playwright/test';

/** Sin mocks: todas las llamadas llegan al backend real del stack Docker Compose. */
export const API = process.env.E2E_API_URL ?? 'http://localhost:8080';
export const PORTAL = {
  ciudadano: process.env.E2E_CIUDADANO_URL ?? 'http://localhost:5174',
  auditor: process.env.E2E_AUDITOR_URL ?? 'http://localhost:5175',
  admin: process.env.E2E_ADMIN_URL ?? 'http://localhost:5173',
};

function requerido(nombre: string): string {
  const valor = process.env[nombre];
  if (!valor) throw new Error(`Falta la variable ${nombre}. Ver e2e-real/README de ejecución en docs/qa/E2E_REAL.md.`);
  return valor;
}

export const CUENTA_ADMIN = { email: requerido('E2E_ADMIN_EMAIL'), password: requerido('E2E_ADMIN_PASSWORD') };
export const CUENTA_AUDITOR = { email: requerido('E2E_AUDITOR_EMAIL'), password: requerido('E2E_AUDITOR_PASSWORD') };
export const CLAVE_CIUDADANO = 'ClaveSegura-E2E-2026';

export function unico(prefijo: string): string {
  return `${prefijo}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 7)}`;
}

export function cabecera(token?: string): Record<string, string> {
  return token ? { Authorization: `Bearer ${token}` } : {};
}

export interface Sesion {
  email: string;
  password: string;
  token: string;
}

export async function registrarCiudadano(api: APIRequestContext): Promise<Sesion> {
  const email = `${unico('ciudadano')}@example.test`;
  const dni = unico('D').slice(0, 20);
  const respuesta = await api.post(`${API}/auth/registro`, {
    data: { nombre: 'Ciudadano E2E', dni, email, password: CLAVE_CIUDADANO },
  });
  expect(respuesta.status()).toBe(200);
  const { token } = (await respuesta.json()) as { token: string };
  return { email, password: CLAVE_CIUDADANO, token };
}

export async function iniciarSesion(api: APIRequestContext, email: string, password: string): Promise<string> {
  const respuesta = await api.post(`${API}/auth/login`, { data: { email, password } });
  expect(respuesta.status()).toBe(200);
  return ((await respuesta.json()) as { token: string }).token;
}

export async function loginAdmin(api: APIRequestContext): Promise<string> {
  return iniciarSesion(api, CUENTA_ADMIN.email, CUENTA_ADMIN.password);
}

export async function loginAuditor(api: APIRequestContext): Promise<string> {
  return iniciarSesion(api, CUENTA_AUDITOR.email, CUENTA_AUDITOR.password);
}

/** El administrador resuelve la solicitud de verificación del ciudadano por su correo. */
export async function verificarCiudadano(api: APIRequestContext, tokenAdmin: string, email: string): Promise<void> {
  const pendientes = await api.get(`${API}/ciudadanos/verificaciones?estado=PENDIENTE`, { headers: cabecera(tokenAdmin) });
  expect(pendientes.status()).toBe(200);
  const solicitud = ((await pendientes.json()) as { idUsuario: number; email: string }[]).find((s) => s.email === email);
  expect(solicitud, `solicitud pendiente de ${email}`).toBeTruthy();
  const resolucion = await api.put(`${API}/ciudadanos/verificaciones/${solicitud!.idUsuario}/resolver`, {
    headers: cabecera(tokenAdmin),
    data: { estado: 'VERIFICADO', motivo: '' },
  });
  expect(resolucion.status()).toBe(200);
}

export async function ciudadanoVerificado(api: APIRequestContext, tokenAdmin: string): Promise<Sesion> {
  const ciudadano = await registrarCiudadano(api);
  await verificarCiudadano(api, tokenAdmin, ciudadano.email);
  return { ...ciudadano, token: await iniciarSesion(api, ciudadano.email, ciudadano.password) };
}

export async function crearPropuesta(api: APIRequestContext, tokenCiudadano: string, titulo: string): Promise<number> {
  const creacion = await api.post(`${API}/propuestas/crear`, {
    headers: cabecera(tokenCiudadano),
    data: { titulo, descripcion: 'Propuesta sintética para pruebas E2E', categoria: 'GENERAL' },
  });
  expect(creacion.status()).toBe(200);
  const lista = (await (await api.get(`${API}/propuestas/traer`)).json()) as { id_propuesta: number; titulo: string }[];
  const propuesta = lista.find((p) => p.titulo === titulo);
  expect(propuesta, `propuesta ${titulo} persistida`).toBeTruthy();
  return propuesta!.id_propuesta;
}

export async function cambiarEstado(api: APIRequestContext, tokenAdmin: string, id: number, estado: string): Promise<number> {
  const respuesta = await api.put(`${API}/propuestas/estado/${id}?estado=${estado}`, { headers: cabecera(tokenAdmin) });
  return respuesta.status();
}

export async function votar(api: APIRequestContext, token: string, idPropuesta: number, voto: string | null) {
  return api.post(`${API}/votos/propuesta`, { headers: cabecera(token), data: { idPropuesta, voto } });
}

/**
 * Consulta de persistencia directa en el PostgreSQL del stack Compose (solo contenedor de demostración).
 * Requiere Docker y el servicio "postgres" del proyecto en ejecución.
 */
export function contarEnBaseDeDatos(sql: string): number {
  const raiz = path.resolve(__dirname, '..', '..');
  const salida = execFileSync(
    'docker',
    ['compose', 'exec', '-T', 'postgres', 'psql', '-U', process.env.E2E_DB_USER ?? 'almavota',
      '-d', process.env.E2E_DB_NAME ?? 'almavota_demo', '-tAc', sql],
    { cwd: raiz, encoding: 'utf8' },
  );
  return Number(salida.trim());
}
