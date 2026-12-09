import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { cerrarSesion, obtenerRolSesion, obtenerUrlFrontend } from './autenticacion';

function tokenCon(payload: Record<string, unknown>): string {
  const codificar = (datos: object) => btoa(JSON.stringify(datos)).replace(/=+$/, '');
  return `${codificar({ alg: 'HS256' })}.${codificar(payload)}.firma-de-prueba`;
}

describe('sesión del portal administrador', () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => localStorage.clear());

  it('reconoce el rol de un token vigente', () => {
    const exp = Math.floor(Date.now() / 1000) + 600;
    localStorage.setItem('almavota_token', tokenCon({ sub: 'admin@example.test', rol: 'ADMINISTRADOR', exp }));
    expect(obtenerRolSesion()).toBe('ADMINISTRADOR');
  });

  it('elimina un token vencido y no devuelve rol', () => {
    localStorage.setItem('almavota_token', tokenCon({ rol: 'ADMINISTRADOR', exp: 1 }));
    expect(obtenerRolSesion()).toBeNull();
    expect(localStorage.getItem('almavota_token')).toBeNull();
  });

  it('elimina un token con un rol desconocido', () => {
    const exp = Math.floor(Date.now() / 1000) + 600;
    localStorage.setItem('almavota_token', tokenCon({ rol: 'SUPERUSUARIO', exp }));
    expect(obtenerRolSesion()).toBeNull();
    expect(localStorage.getItem('almavota_token')).toBeNull();
  });

  it('no genera enlace externo para el administrador, que permanece en este portal', () => {
    expect(obtenerUrlFrontend('ADMINISTRADOR', 'token')).toBeNull();
  });

  it('transfiere el token solo en el fragmento del portal de destino', () => {
    const destino = obtenerUrlFrontend('CIUDADANO', 'token-de-prueba');
    expect(destino).not.toBeNull();
    const url = new URL(destino as string);
    expect(url.search).toBe('');
    expect(new URLSearchParams(url.hash.slice(1)).get('sesion')).toBe('token-de-prueba');
  });

  it('cierra la sesión eliminando el token local', () => {
    localStorage.setItem('almavota_token', 'token');
    cerrarSesion();
    expect(localStorage.getItem('almavota_token')).toBeNull();
  });
});
