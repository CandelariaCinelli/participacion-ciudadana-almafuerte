import { beforeEach, describe, expect, it, vi } from 'vitest';
import * as SecureStore from 'expo-secure-store';
import {
  cerrarSesionMovil,
  iniciarSesionMovil,
  obtenerSesionMovil,
  votarPropuestaMovil,
} from './autenticacionService';

vi.hoisted(() => {
  process.env.EXPO_PUBLIC_API_URL = 'http://api.test/';
});

const almacen = vi.hoisted(() => new Map<string, string>());

vi.mock('expo-secure-store', () => ({
  getItemAsync: vi.fn(async (clave: string) => almacen.get(clave) ?? null),
  setItemAsync: vi.fn(async (clave: string, valor: string) => {
    almacen.set(clave, valor);
  }),
  deleteItemAsync: vi.fn(async (clave: string) => {
    almacen.delete(clave);
  }),
}));


function tokenCon(payload: Record<string, unknown>): string {
  const codificar = (datos: object) => btoa(JSON.stringify(datos)).replace(/=+$/, '');
  return `${codificar({ alg: 'HS256' })}.${codificar(payload)}.firma-de-prueba`;
}

function respuesta(estado: number, cuerpo: unknown = ''): Response {
  return typeof cuerpo === 'string'
    ? new Response(cuerpo, { status: estado })
    : Response.json(cuerpo, { status: estado });
}

const exp = () => Math.floor(Date.now() / 1000) + 3600;

describe('autenticacionService (app móvil)', () => {
  beforeEach(() => {
    almacen.clear();
    vi.mocked(SecureStore.getItemAsync).mockClear();
    vi.unstubAllGlobals();
  });

  describe('votarPropuestaMovil', () => {
    it('devuelve el mensaje real del backend sin inventar comprobante', async () => {
      almacen.set('almavota_token', tokenCon({ sub: 'c@example.test', rol: 'CIUDADANO', exp: exp() }));
      vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respuesta(200, { mensaje: 'Tu participación fue registrada.' })));

      const confirmacion = await votarPropuestaMovil(7, 'A_FAVOR');

      expect(confirmacion).toEqual({ mensaje: 'Tu participación fue registrada.' });
      expect(Object.keys(confirmacion)).not.toContain('comprobante');
    });

    it('envía el voto con el token en el encabezado Authorization', async () => {
      const token = tokenCon({ sub: 'c@example.test', rol: 'CIUDADANO', exp: exp() });
      almacen.set('almavota_token', token);
      const fetchSimulado = vi.fn().mockResolvedValue(respuesta(200, { mensaje: 'ok' }));
      vi.stubGlobal('fetch', fetchSimulado);

      await votarPropuestaMovil(7, 'EN_CONTRA');

      const [url, opciones] = fetchSimulado.mock.calls[0];
      expect(url).toBe('http://api.test/votos/propuesta');
      expect(opciones.headers.Authorization).toBe(`Bearer ${token}`);
      expect(JSON.parse(opciones.body)).toEqual({ idPropuesta: 7, voto: 'EN_CONTRA' });
    });

    it('traduce el voto duplicado (409) sin mostrar el cuerpo técnico', async () => {
      almacen.set('almavota_token', tokenCon({ rol: 'CIUDADANO', exp: exp() }));
      vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respuesta(409, '{"status":409,"path":"/votos/propuesta"}')));

      await expect(votarPropuestaMovil(7, 'A_FAVOR')).rejects.toThrow('Ya registraste tu participación en esta propuesta.');
    });

    it('informa votación cerrada (423)', async () => {
      almacen.set('almavota_token', tokenCon({ rol: 'CIUDADANO', exp: exp() }));
      vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respuesta(423)));

      await expect(votarPropuestaMovil(7, 'A_FAVOR')).rejects.toThrow('La votación de esta propuesta está cerrada.');
    });

    it('informa cuenta no verificada (403)', async () => {
      almacen.set('almavota_token', tokenCon({ rol: 'CIUDADANO', exp: exp() }));
      vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respuesta(403)));

      await expect(votarPropuestaMovil(7, 'A_FAVOR')).rejects.toThrow('Tu cuenta debe estar verificada para votar.');
    });

    it('no llama al servidor si no hay sesión', async () => {
      const fetchSimulado = vi.fn();
      vi.stubGlobal('fetch', fetchSimulado);

      await expect(votarPropuestaMovil(7, 'A_FAVOR')).rejects.toThrow('Iniciá sesión para emitir tu voto.');
      expect(fetchSimulado).not.toHaveBeenCalled();
    });

    it('informa exceso de intentos (429) con un mensaje comprensible', async () => {
      almacen.set('almavota_token', tokenCon({ rol: 'CIUDADANO', exp: exp() }));
      vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respuesta(429)));

      await expect(votarPropuestaMovil(7, 'A_FAVOR')).rejects.toThrow(/demasiados intentos/);
    });
  });

  describe('iniciarSesionMovil', () => {
    it('muestra un mensaje genérico ante credenciales incorrectas (401)', async () => {
      vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respuesta(401)));

      await expect(iniciarSesionMovil('c@example.test', 'clave-incorrecta-1'))
        .rejects.toThrow('Correo o contraseña incorrectos.');
      expect(almacen.has('almavota_token')).toBe(false);
    });

    it('rechaza cuentas que no son ciudadanas y no guarda el token', async () => {
      const token = tokenCon({ sub: 'admin@example.test', rol: 'ADMINISTRADOR', exp: exp() });
      vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ token })));

      await expect(iniciarSesionMovil('admin@example.test', 'clave-segura-12'))
        .rejects.toThrow('únicamente a cuentas ciudadanas');
      expect(almacen.has('almavota_token')).toBe(false);
    });

    it('guarda el token de un ciudadano vigente en SecureStore', async () => {
      const token = tokenCon({ sub: 'c@example.test', rol: 'CIUDADANO', exp: exp() });
      vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ token })));

      const correo = await iniciarSesionMovil('c@example.test', 'clave-segura-12');

      expect(correo).toBe('c@example.test');
      expect(almacen.get('almavota_token')).toBe(token);
    });
  });

  describe('obtenerSesionMovil', () => {
    it('elimina un token vencido y devuelve null', async () => {
      almacen.set('almavota_token', tokenCon({ sub: 'c@example.test', rol: 'CIUDADANO', exp: 1 }));

      await expect(obtenerSesionMovil()).resolves.toBeNull();
      expect(almacen.has('almavota_token')).toBe(false);
    });

    it('cerrarSesionMovil borra el token', async () => {
      almacen.set('almavota_token', 'token');
      await cerrarSesionMovil();
      expect(almacen.has('almavota_token')).toBe(false);
    });
  });
});
