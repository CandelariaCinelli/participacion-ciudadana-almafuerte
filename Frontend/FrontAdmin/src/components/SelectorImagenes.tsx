import { useEffect, useMemo, useState } from 'react';
import type { ChangeEvent } from 'react';

interface Propiedades {
  archivos: File[];
  alCambiar: (archivos: File[]) => void;
  existentes?: number;
}

/** Ofrece selección y previsualización local de hasta cinco imágenes para una iniciativa. */
export default function SelectorImagenes({ archivos, alCambiar, existentes = 0 }: Propiedades) {
  const [aviso, establecerAviso] = useState('');
  const disponibles = Math.max(0, 5 - existentes - archivos.length);
  const vistas = useMemo(
    () => archivos.map((archivo) => ({ archivo, url: URL.createObjectURL(archivo) })),
    [archivos],
  );
  useEffect(() => () => vistas.forEach((vista) => URL.revokeObjectURL(vista.url)), [vistas]);

  /** Agrega solo los archivos que caben en el límite permitido. */
  function seleccionar(evento: ChangeEvent<HTMLInputElement>) {
    const archivosNuevos = Array.from(evento.target.files ?? []);
    const validos = archivosNuevos.filter((archivo) => (
      archivo.size <= 5 * 1024 * 1024
      && (!archivo.type || ['image/png', 'image/jpeg', 'image/webp'].includes(archivo.type))
    ));
    establecerAviso(
      validos.length !== archivosNuevos.length
        ? 'Solo se aceptan imágenes PNG, JPEG o WebP de hasta 5 MB.'
        : archivosNuevos.length > disponibles
          ? 'Podés adjuntar hasta cinco imágenes en total.'
          : '',
    );
    alCambiar([...archivos, ...validos.slice(0, disponibles)]);
    evento.target.value = '';
  }

  return (
    <div className="selector-imagenes">
      <label htmlFor="imagenes-propuesta">Imágenes (opcional, hasta 5)</label>
      <input
        id="imagenes-propuesta"
        type="file"
        accept="image/png,image/jpeg,image/webp"
        multiple
        disabled={disponibles === 0}
        onChange={seleccionar}
      />
      <small>PNG, JPEG o WebP · hasta 5 MB por archivo.</small>
      {aviso && <small className="aviso-seleccion" role="alert">{aviso}</small>}
      <div className="previsualizaciones">
        {vistas.map(({ archivo, url }, indice) => (
          <figure key={`${archivo.name}-${indice}`}>
            <img src={url} alt={`Vista previa ${indice + 1}: ${archivo.name}`} />
            <button type="button" onClick={() => alCambiar(archivos.filter((_, posicion) => posicion !== indice))}>
              Quitar {archivo.name}
            </button>
          </figure>
        ))}
      </div>
    </div>
  );
}
