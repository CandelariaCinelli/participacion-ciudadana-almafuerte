import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { CrearCiudadano } from './CrearCiudadano';

describe('Registro ciudadano: accesibilidad del formulario', () => {
  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
  });

  it('asocia cada etiqueta visible con su campo', () => {
    render(<CrearCiudadano />);

    expect(screen.getByLabelText('Nombre Completo:').tagName).toBe('INPUT');
    expect(screen.getByLabelText('Email:').tagName).toBe('INPUT');
    expect(screen.getByLabelText('DNI / Documento:').tagName).toBe('INPUT');
    expect(screen.getByLabelText('Contraseña').tagName).toBe('INPUT');
  });

  it('no llama al servidor con una contraseña que incumple la política', () => {
    const fetchSimulado = vi.fn();
    vi.stubGlobal('fetch', fetchSimulado);
    render(<CrearCiudadano />);

    fireEvent.change(screen.getByLabelText('Nombre Completo:'), { target: { value: 'Ana Pérez' } });
    fireEvent.change(screen.getByLabelText('Email:'), { target: { value: 'ana@example.test' } });
    fireEvent.change(screen.getByLabelText('DNI / Documento:'), { target: { value: '30111222' } });
    fireEvent.change(screen.getByLabelText('Contraseña'), { target: { value: 'corta-1' } });
    fireEvent.submit(document.querySelector('form') as HTMLFormElement);

    expect(fetchSimulado).not.toHaveBeenCalled();
    expect(screen.getByText(/al menos 12 caracteres/)).toBeTruthy();
  });
});
