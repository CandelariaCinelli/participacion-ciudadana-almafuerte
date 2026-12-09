import { useEffect, useMemo, useState } from 'react';
import type { ChangeEvent } from 'react';

interface Propiedades {
  archivos: File[];
  alCambiar: (archivos: File[]) => void;
}

/** Permite adjuntar como máximo cinco imágenes y muestra una vista previa antes de publicar. */
export default function SelectorImagenes({ archivos, alCambiar }: Propiedades) {
  const [aviso, establecerAviso] = useState('');
  const vistasPrevias = useMemo(
    () => archivos.map((archivo) => ({ archivo, url: URL.createObjectURL(archivo) })),
    [archivos],
  );

  useEffect(() => () => vistasPrevias.forEach((vista) => URL.revokeObjectURL(vista.url)), [vistasPrevias]);

  /** Acepta únicamente formatos de imagen admitidos y limita la selección total a cinco. */
  function seleccionar(evento: ChangeEvent<HTMLInputElement>) {
    const seleccionados = Array.from(evento.target.files ?? []);
    const disponibles = Math.max(0, 5 - archivos.length);
    const validos = seleccionados.filter((archivo) => (
      archivo.size <= 5 * 1024 * 1024
      && (!archivo.type || ['image/png', 'image/jpeg', 'image/webp'].includes(archivo.type))
    ));
    const superaCantidad = seleccionados.length > disponibles;
    establecerAviso(
      validos.length !== seleccionados.length
        ? 'Solo se aceptan imágenes PNG, JPEG o WebP de hasta 5 MB.'
        : superaCantidad
          ? 'Podés adjuntar hasta cinco imágenes.'
          : '',
    );
    alCambiar([...archivos, ...validos.slice(0, disponibles)]);
    evento.target.value = '';
  }

  return (
    <div className="selector-imagenes">
      <label htmlFor="imagenes-iniciativa">Imágenes (opcional, hasta 5)</label>
      <input
        id="imagenes-iniciativa"
        type="file"
        accept="image/png,image/jpeg,image/webp"
        multiple
        disabled={archivos.length >= 5}
        onChange={seleccionar}
      />
      <p className="ayuda">PNG, JPEG o WebP · hasta 5 MB por imagen.</p>
      {aviso && <p className="aviso aviso-error" role="alert">{aviso}</p>}
      {vistasPrevias.length > 0 && (
        <div className="previsualizaciones">
          {vistasPrevias.map(({ archivo, url }, indice) => (
            <figure key={`${archivo.name}-${indice}`}>
              <img src={url} alt={`Vista previa ${indice + 1}: ${archivo.name}`} />
              <button
                type="button"
                className="quitar-imagen"
                aria-label={`Quitar ${archivo.name}`}
                onClick={() => alCambiar(archivos.filter((_, posicion) => posicion !== indice))}
              >
                Quitar
              </button>
            </figure>
          ))}
        </div>
      )}
    </div>
  );
}
