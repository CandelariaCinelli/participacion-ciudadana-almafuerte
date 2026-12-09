import { URL_API as API_BASE } from '../configuracion';
import { useEffect, useState } from 'react';
import type { CambioPropuesta, ComentarioPublico, Debate, Propuesta } from '../tipos';
import { claseCategoria } from '../categorias';
import { api } from '../servicios/api';
import Icono from './Icono';
import HistorialCambios from './HistorialCambios';
import ResultadosVotacion from './ResultadosVotacion';

type Seleccion = { tipo: 'PROPUESTA'; iniciativa: Propuesta } | { tipo: 'DEBATE'; iniciativa: Debate };


/** Muestra una iniciativa, sus adjuntos y comentarios públicos para moderación administrativa. */
export default function DetallesIniciativa({
  seleccion,
  alCerrar,
}: {
  seleccion: Seleccion;
  alCerrar: () => void;
}) {
  const [comentarios, establecerComentarios] = useState<ComentarioPublico[]>([]);
  const [historial, establecerHistorial] = useState<CambioPropuesta[]>([]);
  const [errorHistorial, establecerErrorHistorial] = useState('');
  const [mostrarHistorial, establecerMostrarHistorial] = useState(false);
  const [error, establecerError] = useState('');
  const [errorEliminacion, establecerErrorEliminacion] = useState('');
  const [mensajeEliminacion, establecerMensajeEliminacion] = useState('');
  const [comentarioEnEliminacion, establecerComentarioEnEliminacion] = useState<number | null>(null);
  const id = seleccion.tipo === 'PROPUESTA'
    ? seleccion.iniciativa.idPropuesta ?? seleccion.iniciativa.id_propuesta ?? 0
    : seleccion.iniciativa.idDebate;

  useEffect(() => {
    let vigente = true;
    api.comentarios(seleccion.tipo, id)
      .then((lista) => {
        if (vigente) establecerComentarios(lista);
      })
      .catch((fallo: Error) => {
        if (vigente) establecerError(fallo.message);
      });
    return () => {
      vigente = false;
    };
  }, [id, seleccion.tipo]);

  useEffect(() => {
    let vigente = true;
    const cargar = seleccion.tipo === 'PROPUESTA' ? api.historialPropuesta : api.historialDebate;
    cargar(id)
      .then((registros) => {
        if (vigente) establecerHistorial(registros);
      })
      .catch((fallo: Error) => {
        if (vigente) establecerErrorHistorial(fallo.message);
      });
    return () => {
      vigente = false;
    };
  }, [id, seleccion.tipo]);

  /** Cierra el detalle al presionar Escape y administra el bloqueo del desplazamiento de fondo. */
  useEffect(() => {
    function cerrarConEscape(evento: KeyboardEvent) {
      if (evento.key === 'Escape') alCerrar();
    }
    document.addEventListener('keydown', cerrarConEscape);
    document.body.classList.add('modal-abierto');
    return () => {
      document.removeEventListener('keydown', cerrarConEscape);
      document.body.classList.remove('modal-abierto');
    };
  }, [alCerrar]);

  async function eliminarComentario(comentario: ComentarioPublico) {
    if (!window.confirm('¿Eliminar este comentario? Esta acción no se puede deshacer.')) return;
    establecerComentarioEnEliminacion(comentario.idComentario);
    establecerErrorEliminacion('');
    establecerMensajeEliminacion('');
    try {
      await api.eliminarComentario(comentario.idComentario);
      establecerComentarios((actuales) =>
        actuales.filter((actual) => actual.idComentario !== comentario.idComentario));
      establecerMensajeEliminacion('El comentario se eliminó correctamente.');
    } catch (fallo) {
      establecerErrorEliminacion(fallo instanceof Error ? fallo.message : 'No se pudo eliminar el comentario.');
    } finally {
      establecerComentarioEnEliminacion(null);
    }
  }

  const imagenes = seleccion.iniciativa.imagenes ?? [];
  const adjuntos = seleccion.tipo === 'PROPUESTA' ? seleccion.iniciativa.adjuntos ?? [] : [];
  return (
    <div className="modal-admin-fondo" onMouseDown={(evento) => {
      if (evento.target === evento.currentTarget) alCerrar();
    }}>
      <section className="modal-admin modal-detalle" role="dialog" aria-modal="true" aria-labelledby="titulo-detalle-iniciativa">
        <header className="section-heading">
          <div>
            <div className="etiquetas-iniciativa">
              <span className={`etiqueta-tipo tipo-${seleccion.tipo.toLowerCase()}`}>
                {seleccion.tipo === 'PROPUESTA' ? 'Propuesta' : 'Debate'}
              </span>
              {seleccion.tipo === 'PROPUESTA' && seleccion.iniciativa.categoria && (
                <span className={`etiqueta-categoria categoria-${claseCategoria(seleccion.iniciativa.categoria)}`}>
                  {etiquetaCategoria(seleccion.iniciativa.categoria)}
                </span>
              )}
              <span className={`estado estado-${normalizarEstado(seleccion.iniciativa.estado)}`}>
                {etiquetaEstado(seleccion.iniciativa.estado)}
              </span>
            </div>
            <h2 id="titulo-detalle-iniciativa">{seleccion.iniciativa.titulo}</h2>
          </div>
          <button className="boton-icono" type="button" aria-label="Cerrar detalle" onClick={alCerrar}><Icono nombre="cerrar" /></button>
        </header>
        <p>{seleccion.iniciativa.descripcion}</p>
        <section aria-label="Trazabilidad de la iniciativa">
            <p>Creada: {formatearFecha(seleccion.iniciativa.creadoEn ?? seleccion.iniciativa.fechaCreacion)}</p>
            <p>Creado por: {seleccion.iniciativa.creadoPor ?? 'Sin registro de autor'}</p>
            {seleccion.iniciativa.actualizadoEn && (
              <p>Última modificación: {formatearFecha(seleccion.iniciativa.actualizadoEn)} · {seleccion.iniciativa.actualizadoPor ?? 'Sin responsable'}</p>
            )}
            {seleccion.iniciativa.tieneVotos && (
              <p className="alert error">
                {seleccion.tipo === 'PROPUESTA'
                  ? 'La propuesta recibió votos. Su contenido y sus adjuntos están bloqueados para edición y eliminación.'
                  : 'El debate recibió votos. Su contenido está bloqueado para edición y eliminación; solo puede cambiarse su estado.'}
              </p>
            )}
            <button className="button small secondary boton-historial" type="button" aria-expanded={mostrarHistorial} onClick={() => establecerMostrarHistorial((visible) => !visible)}>
              <span aria-hidden="true">{mostrarHistorial ? '▲' : '▼'}</span>
              {mostrarHistorial ? 'Ocultar historial' : 'Ver historial'}
            </button>
            {mostrarHistorial && (
              <div aria-label="Historial de modificaciones">
                {errorHistorial && <p className="alert error" role="alert">{errorHistorial}</p>}
                <HistorialCambios registros={historial} />
                {!historial.length && !errorHistorial && <p>No hay modificaciones registradas.</p>}
              </div>
            )}
          </section>
        {!!imagenes.length && (
          <div className="mini-galeria">
            {imagenes.map((imagen) => <img key={imagen} src={new URL(imagen, `${API_BASE}/`).toString()} alt={`Imagen de ${seleccion.iniciativa.titulo}`} />)}
          </div>
        )}
        {!!adjuntos.length && (
          <section className="adjuntos-propuesta" aria-label="Archivos adjuntos de la propuesta">
            <h3>Archivos adjuntos</h3>
            <ul>
              {adjuntos.map((adjunto) => (
                <li key={adjunto.idAdjunto}>
                  <a href={api.urlAdjunto(adjunto)}>{adjunto.nombreArchivo}</a>
                  <span> ({(adjunto.tamanoBytes / (1024 * 1024)).toFixed(2)} MB)</span>
                </li>
              ))}
            </ul>
          </section>
        )}
        <ResultadosVotacion id={id} tipo={seleccion.tipo} />
        <section aria-labelledby="titulo-comentarios-admin">
          <h3 id="titulo-comentarios-admin">Comentarios públicos ({comentarios.length})</h3>
          {error && <p className="alert error" role="alert">{error}</p>}
          {errorEliminacion && <p className="alert error" role="alert">{errorEliminacion}</p>}
          {mensajeEliminacion && <p className="alert success" role="status">{mensajeEliminacion}</p>}
          <div className="comentarios-admin">
            {comentarios.map((comentario) => (
              <article key={comentario.idComentario}>
                <div><strong>{comentario.nombreAutor}</strong><time>{new Date(comentario.fecha).toLocaleString()}</time></div>
                <p>{comentario.contenido}</p>
                <button
                  className="danger-link"
                  type="button"
                  disabled={comentarioEnEliminacion !== null}
                  onClick={() => void eliminarComentario(comentario)}
                >
                  {comentarioEnEliminacion === comentario.idComentario ? 'Eliminando…' : 'Eliminar comentario'}
                </button>
              </article>
            ))}
            {!comentarios.length && !error && <p className="muted">Todavía no hay comentarios para esta iniciativa.</p>}
          </div>
        </section>
      </section>
    </div>
  );
}

function normalizarEstado(estado?: string): string {
  return (estado ?? 'EN_PROGRESO').toLowerCase().replaceAll('_', '-');
}

function etiquetaEstado(estado?: string): string {
  if (estado === 'PENDIENTE') return 'Pendiente';
  if (estado === 'TERMINADO') return 'Terminado';
  return 'En progreso';
}

function etiquetaCategoria(categoria?: string): string {
  const etiquetas: Record<string, string> = {
    GENERAL: 'General',
    SALUD: 'Salud',
    INFRAESTRUCTURA: 'Infraestructura',
    MEDIO_AMBIENTE: 'Medio ambiente',
    EDUCACION: 'Educación',
  };
  return categoria ? etiquetas[categoria] ?? categoria : 'Sin categoría';
}

function formatearFecha(fecha?: string): string {
  if (!fecha) return '—';
  const valor = new Date(fecha);
  return Number.isNaN(valor.getTime()) ? '—' : valor.toLocaleString();
}
