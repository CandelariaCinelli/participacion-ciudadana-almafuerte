/** Espejo de PoliticaPassword del backend: 12 caracteres como mínimo y 72 bytes UTF-8 como máximo. */
export function cumplePoliticaPassword(password: string): boolean {
  const bytes = new TextEncoder().encode(password).length;
  return Array.from(password).length >= 12 && bytes <= 72;
}
