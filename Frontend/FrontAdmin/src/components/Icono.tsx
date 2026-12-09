import type { SVGProps } from 'react';

type NombreIcono = 'crear' | 'editar' | 'eliminar' | 'descargar' | 'cerrar' | 'documento' | 'actividad' | 'comentario' | 'usuarios';

/** Mantiene los iconos de acciones administrativas accesibles y coherentes en toda la interfaz. */
export default function Icono({ nombre, ...propiedades }: SVGProps<SVGSVGElement> & { nombre: NombreIcono }) {
  const trazos: Record<NombreIcono, string> = {
    crear: 'M12 5v14M5 12h14',
    editar: 'M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L8 18l-4 1 1-4Z',
    eliminar: 'M3 6h18M8 6V4h8v2m3 0-1 14H6L5 6m4 4v6m6-6v6',
    descargar: 'M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3',
    cerrar: 'M6 6l12 12M18 6 6 18',
    documento: 'M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8zM14 2v6h6M8 13h8M8 17h8',
    actividad: 'M22 12h-4l-3 9L9 3l-3 9H2',
    comentario: 'M21 11.5a8.4 8.4 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.4 8.4 0 0 1-3.8-.9L3 21l1.9-5.7a8.4 8.4 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.4 8.4 0 0 1 3.8-.9h.5a8.5 8.5 0 0 1 8 8v.5z',
    usuarios: 'M16 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2M10 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8M20 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75',
  };
  return (
    <svg
      aria-hidden="true"
      focusable="false"
      width="18"
      height="18"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      {...propiedades}
    >
      <path d={trazos[nombre]} />
    </svg>
  );
}
