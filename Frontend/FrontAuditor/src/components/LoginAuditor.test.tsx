import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { Login } from './LoginAuditor';

function completarYEnviar(correo: string, clave: string) {
  fireEvent.change(document.getElementById('correo-auditor') as HTMLInputElement, { target: { value: correo } });
  fireEvent.change(document.getElementById('contrasena-auditor') as HTMLInputElement, { target: { value: clave } });
  fireEvent.click(screen.getByRole('button', { name: 'Iniciar Sesión' }));
}

describe('Login auditor', () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
  });

  it('informa credenciales incorrectas sin detalles técnicos (401)', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('', { status: 401 })));
    render(<Login />);

    completarYEnviar('auditor@example.test', 'clave-incorrecta-1');

    expect(await screen.findByText('El correo electrónico o la contraseña son incorrectos.')).toBeTruthy();
    expect(localStorage.getItem('almavota_token')).toBeNull();
  });

  it('informa el exceso de intentos cuando el servidor responde 429', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('', { status: 429 })));
    render(<Login />);

    completarYEnviar('auditor@example.test', 'clave-segura-12');

    expect(await screen.findByText(/Hiciste demasiados intentos/)).toBeTruthy();
  });

  it('no expone el error de red del navegador', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));
    render(<Login />);

    completarYEnviar('auditor@example.test', 'clave-segura-12');

    expect(await screen.findByText(/No pudimos conectar con el servidor/)).toBeTruthy();
    expect(screen.queryByText(/Failed to fetch/)).toBeNull();
  });
});