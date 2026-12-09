import { describe, expect, it } from 'vitest';
import { cumplePoliticaPassword } from './validaciones';

describe('cumplePoliticaPassword', () => {
  it('rechaza contraseñas de menos de 12 caracteres', () => {
    expect(cumplePoliticaPassword('a'.repeat(11))).toBe(false);
  });

  it('acepta exactamente 12 caracteres', () => {
    expect(cumplePoliticaPassword('a'.repeat(12))).toBe(true);
  });

  it('cuenta caracteres y no unidades de código UTF-16', () => {
    expect(cumplePoliticaPassword('ñ'.repeat(11))).toBe(false);
    expect(cumplePoliticaPassword('ñ'.repeat(12))).toBe(true);
  });

  it('acepta el máximo de 72 bytes UTF-8 y rechaza 73', () => {
    expect(cumplePoliticaPassword('ñ'.repeat(36))).toBe(true);
    expect(cumplePoliticaPassword('ñ'.repeat(36) + 'a')).toBe(false);
  });
});
