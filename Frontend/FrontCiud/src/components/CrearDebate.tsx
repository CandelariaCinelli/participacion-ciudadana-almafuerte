import { useState } from 'react';
import type { FormEvent } from 'react';
import { cargarImagenes, crearDebate } from '../servicios/apiParticipacion';
import Icono from './Icono';
import SelectorImagenes from './SelectorImagenes';

/** Permite iniciar un debate ciudadano con una descripción e imágenes ilustrativas opcionales. */
export default function CrearDebate() {
  const [titulo, establecerTitulo] = useState('');
  const [descripcion, establecerDescripcion] = useState('');
  const [imagenes, establecerImagenes] = useState<File[]>([]);
  const [cargando, establecerCargando] = useState(false);
  const [error, establecerError] = useState('');
  const [mensaje, establecerMensaje] = useState('');

  /** Carga primero los adjuntos y crea después el debate para guardar sus referencias de imagen. */
  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    establecerCargando(true);
    establecerError('');
    establecerMensaje('');
    try {
      const rutasImagenes = await cargarImagenes(imagenes);
      await crearDebate({
        titulo: titulo.trim(),
        descripcion: descripcion.trim(),
        estado: 'PENDIENTE',
        imagenes: rutasImagenes,
      });
      establecerTitulo('');
      establecerDescripcion('');
      establecerImagenes([]);
      establecerMensaje('El debate se envió para revisión.');
    } catch (fallo) {
      establecerError(fallo instanceof Error ? fallo.message : 'No se pudo crear el debate.');
    } finally {
      establecerCargando(false);
    }
  }

  return (
    <form className="formulario formulario-iniciativa" onSubmit={enviar}>
      <h2>Iniciar un debate</h2>
      <label htmlFor="titulo-debate">Título</label>
      <input id="titulo-debate" value={titulo} onChange={(evento) => establecerTitulo(evento.target.value)} required maxLength={120} />
      <label htmlFor="descripcion-debate">Descripción</label>
      <textarea id="descripcion-debate" value={descripcion} onChange={(evento) => establecerDescripcion(evento.target.value)} required rows={5} maxLength={2000} />
      <SelectorImagenes archivos={imagenes} alCambiar={establecerImagenes} />
      {error && <p className="aviso aviso-error" role="alert">{error}</p>}
      {mensaje && <p className="aviso" role="status">{mensaje}</p>}
      <button className="boton" type="submit" disabled={cargando}>
        <Icono nombre="crear" /> {cargando ? 'Publicando…' : 'Crear debate'}
      </button>
    </form>
  );
}
