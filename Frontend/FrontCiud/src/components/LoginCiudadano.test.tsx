import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { Login } from './LoginCiudadano';

function tokenCon(payload: Record<string, unknown>): string {
  const codificar = (datos: object) => btoa(JSON.stringify(datos)).replace(/=+$/, '');
  return `${codificar({ alg: 'HS256' })}.${codificar(payload)}.firma-de-prueba`;
}

function completarYEnviar(correo: string, clave: string) {
  fireEvent.change(document.getElementById('correo-ciudadano') as HTMLInputElement, { target: { value: correo } });
  fireEvent.change(document.getElementById('contrasena-ciudadano') as HTMLInputElement, { target: { value: clave } });
  fireEvent.click(screen.getByRole('button', { name: 'Iniciar Sesión' }));
}

describe('Login ciudadano', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
  });

  it('no llama al servidor si el correo no tiene formato válido', () => {
    const fetchSimulado = vi.fn();
    vi.stubGlobal('fetch', fetchSimulado);
    render(<Login />);

    fireEvent.change(document.getElementById('correo-ciudadano') as HTMLInputElement, { target: { value: 'no-es-correo' } });
    fireEvent.change(document.getElementById('contrasena-ciudadano') as HTMLInputElement, { target: { value: 'clave-segura-12' } });
    fireEvent.submit(document.querySelector('form') as HTMLFormElement);

    expect(fetchSimulado).not.toHaveBeenCalled();
    expect(screen.getByText('El correo electrónico no tiene un formato válido.')).toBeTruthy();
  });

  it('muestra un mensaje genérico ante credenciales incorrectas (401)', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('', { status: 401 })));
    render(<Login />);

    completarYEnviar('ciudadana@example.test', 'clave-incorrecta-1');

    expect(await screen.findByText('El correo electrónico o la contraseña son incorrectos.')).toBeTruthy();
    expect(localStorage.getItem('almavota_token')).toBeNull();
  });

  it('informa el exceso de intentos cuando el servidor responde 429', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('', { status: 429 })));
    render(<Login />);

    completarYEnviar('ciudadana@example.test', 'clave-segura-12');

    expect(await screen.findByText(/Hiciste demasiados intentos/)).toBeTruthy();
  });

  it('no expone el texto técnico del navegador cuando no hay conexión', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));
    render(<Login />);

    completarYEnviar('ciudadana@example.test', 'clave-segura-12');

    expect(await screen.findByText(/No pudimos conectar con el servidor/)).toBeTruthy();
    expect(screen.queryByText(/Failed to fetch/)).toBeNull();
  });

  it('envía la contraseña sin recortar espacios, igual que el registro', async () => {
    const fetchSimulado = vi.fn().mockResolvedValue(new Response('', { status: 401 }));
    vi.stubGlobal('fetch', fetchSimulado);
    render(<Login />);

    completarYEnviar('ciudadana@example.test', ' clave con espacios  ');

    await waitFor(() => expect(fetchSimulado).toHaveBeenCalled());
    const cuerpo = JSON.parse(fetchSimulado.mock.calls[0][1].body as string);
    expect(cuerpo.password).toBe(' clave con espacios  ');
  });

  it('guarda el token vigente y notifica el rol al iniciar sesión correctamente', async () => {
    const exp = Math.floor(Date.now() / 1000) + 3600;
    const token = tokenCon({ sub: 'ciudadana@example.test', rol: 'CIUDADANO', exp });
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ token })));
    const alIniciar = vi.fn();
    render(<Login onLoginSuccess={alIniciar} />);

    completarYEnviar('ciudadana@example.test', 'clave-segura-12');

    await waitFor(() => expect(alIniciar).toHaveBeenCalledWith('CIUDADANO'));
    expect(localStorage.getItem('almavota_token')).toBe(token);
  });

  it('rechaza un token vencido y no lo conserva', async () => {
    const token = tokenCon({ sub: 'ciudadana@example.test', rol: 'CIUDADANO', exp: 1 });
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ token })));
    const alIniciar = vi.fn();
    render(<Login onLoginSuccess={alIniciar} />);

    completarYEnviar('ciudadana@example.test', 'clave-segura-12');

    expect(await screen.findByText(/no contiene un rol válido o ya expiró/)).toBeTruthy();
    expect(alIniciar).not.toHaveBeenCalled();
    expect(localStorage.getItem('almavota_token')).toBeNull();
  });
});
