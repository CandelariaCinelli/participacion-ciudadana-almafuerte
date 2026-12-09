/** Devuelve una clase visual fija para las categorías admitidas por las propuestas. */
export function claseCategoria(categoria?: string | null): string {
  const clases: Record<string, string> = {
    GENERAL: 'general',
    SALUD: 'salud',
    INFRAESTRUCTURA: 'infraestructura',
    MEDIO_AMBIENTE: 'medio-ambiente',
    EDUCACION: 'educacion',
  };
  return clases[categoria ?? ''] ?? 'sin-categoria';
}
