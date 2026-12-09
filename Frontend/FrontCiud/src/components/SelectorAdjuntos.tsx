import { useState } from 'react';
import type { ChangeEvent } from 'react';

interface Propiedades {
  archivos: File[];
  alCambiar: (archivos: File[]) => void;
  existentes?: number;
}

const MAXIMO_BYTES = 10 * 1024 * 1024;
const TIPOS_PERMITIDOS = [
  'application/pdf',
  'application/msword',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
];

/** Permite elegir y quitar hasta dos documentos PDF o Word antes de enviar una propuesta. */
export default function SelectorAdjuntos({ archivos, alCambiar, existentes = 0 }: Propiedades) {
  const [aviso, establecerAviso] = useState('');
  const disponibles = Math.max(0, 2 - existentes - archivos.length);

  function seleccionar(evento: ChangeEvent<HTMLInputElement>) {
    const seleccionados = Array.from(evento.target.files ?? []);
    const validos = seleccionados.filter((archivo) => {
      const extension = archivo.name.split('.').pop()?.toLowerCase();
      const tipoValido = !archivo.type
        || archivo.type === 'application/octet-stream'
        || (extension === 'docx' && archivo.type === 'application/zip')
        || TIPOS_PERMITIDOS.includes(archivo.type);
      return ['pdf', 'doc', 'docx'].includes(extension ?? '')
        && tipoValido
        && archivo.size > 0
        && archivo.size <= MAXIMO_BYTES;
    });
    const faltanPorTipoOTamano = validos.length !== seleccionados.length;
    const superaCantidad = validos.length > disponibles;
    const mensajes = [
      ...(faltanPorTipoOTamano ? ['Elegí archivos PDF o Word de hasta 10 MB cada uno.'] : []),
      ...(superaCantidad ? ['Podés adjuntar hasta dos archivos por propuesta.'] : []),
    ];
    establecerAviso(mensajes.join(' '));
    alCambiar([...archivos, ...validos.slice(0, disponibles)]);
    evento.target.value = '';
  }

  return (
    <div className="selector-adjuntos">
      <label htmlFor="adjuntos-propuesta">Adjuntos PDF o Word (opcional, hasta 2)</label>
      <input
        id="adjuntos-propuesta"
        type="file"
        accept=".pdf,.doc,.docx,application/pdf,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        multiple
        disabled={disponibles === 0}
        onChange={seleccionar}
      />
      <p className="ayuda">PDF, DOC o DOCX · hasta 10 MB por archivo.</p>
      {aviso && <p className="aviso aviso-error" role="alert">{aviso}</p>}
      {!!archivos.length && (
        <ul aria-label="Archivos seleccionados">
          {archivos.map((archivo, indice) => (
            <li key={`${archivo.name}-${indice}`}>
              {archivo.name} ({(archivo.size / (1024 * 1024)).toFixed(2)} MB){' '}
              <button
                type="button"
                className="enlace-login"
                onClick={() => alCambiar(archivos.filter((_, posicion) => posicion !== indice))}
              >
                Quitar
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
