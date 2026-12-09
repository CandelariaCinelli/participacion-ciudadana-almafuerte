import { useState } from 'react';
import type { FormEvent } from 'react';
import { cargarImagenes, crearPropuesta } from '../servicios/apiParticipacion';
import SelectorImagenes from './SelectorImagenes';
import SelectorAdjuntos from './SelectorAdjuntos';
import Icono from './Icono';

/** Formulario ciudadano para crear una propuesta con imágenes y hasta dos documentos adjuntos. */
export default function CrearPropuesta() {
  const [titulo, establecerTitulo] = useState('');
  const [descripcion, establecerDescripcion] = useState('');
  const [categoria, establecerCategoria] = useState('GENERAL');
  const [imagenes, establecerImagenes] = useState<File[]>([]);
  const [adjuntos, establecerAdjuntos] = useState<File[]>([]);
  const [cargando, establecerCargando] = useState(false);
  const [error, establecerError] = useState('');
  const [mensaje, establecerMensaje] = useState('');

  /** Sube imágenes de forma segura y registra la propuesta solo cuando la carga termina bien. */
  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    establecerCargando(true);
    establecerError('');
    establecerMensaje('');
    try {
      const rutasImagenes = await cargarImagenes(imagenes);
      await crearPropuesta(
        { titulo: titulo.trim(), descripcion: descripcion.trim(), categoria, imagenes: rutasImagenes },
        adjuntos,
      );
      establecerTitulo('');
      establecerDescripcion('');
      establecerCategoria('GENERAL');
      establecerImagenes([]);
      establecerAdjuntos([]);
      establecerMensaje('La propuesta se envió para revisión.');
    } catch (fallo) {
      establecerError(fallo instanceof Error ? fallo.message : 'No se pudo enviar la propuesta.');
    } finally {
      establecerCargando(false);
    }
  }

  return (
    <form className="formulario formulario-iniciativa" onSubmit={enviar}>
      <h2>Presentar una propuesta</h2>
      <label htmlFor="titulo-propuesta">Título</label>
      <input id="titulo-propuesta" value={titulo} onChange={(evento) => establecerTitulo(evento.target.value)} required maxLength={120} />
      <label htmlFor="categoria-propuesta">Categoría</label>
      <select id="categoria-propuesta" value={categoria} onChange={(evento) => establecerCategoria(evento.target.value)}>
        <option value="GENERAL">General</option>
        <option value="SALUD">Salud</option>
        <option value="EDUCACION">Educación</option>
        <option value="MEDIO_AMBIENTE">Medio ambiente</option>
        <option value="INFRAESTRUCTURA">Infraestructura</option>
      </select>
      <label htmlFor="descripcion-propuesta">Descripción</label>
      <textarea id="descripcion-propuesta" value={descripcion} onChange={(evento) => establecerDescripcion(evento.target.value)} required rows={5} maxLength={2000} />
      <SelectorImagenes archivos={imagenes} alCambiar={establecerImagenes} />
      <SelectorAdjuntos archivos={adjuntos} alCambiar={establecerAdjuntos} />
      {error && <p className="aviso aviso-error" role="alert">{error}</p>}
      {mensaje && <p className="aviso" role="status">{mensaje}</p>}
      <button className="boton" type="submit" disabled={cargando}>
        <Icono nombre="crear" /> {cargando ? 'Enviando…' : 'Enviar para revisión'}
      </button>
    </form>
  );
}
