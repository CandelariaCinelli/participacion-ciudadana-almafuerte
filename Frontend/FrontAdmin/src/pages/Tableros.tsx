import { URL_API as API_BASE } from '../configuracion';
import { useEffect, useState } from 'react';
import type { FormEvent, ReactNode } from 'react';
import { api } from '../servicios/api';
import type { Ciudadano, Debate, Propuesta } from '../tipos';
import type { EstadoPropuesta } from '../tipos';
import { GestionUsuariosAdministrativos } from '../components/GestionUsuariosAdministrativos';
import DetallesIniciativa from '../components/DetallesIniciativa';
import Icono from '../components/Icono';
import SelectorImagenes from '../components/SelectorImagenes';
import SelectorAdjuntos from '../components/SelectorAdjuntos';
import GestionVerificaciones from '../components/GestionVerificaciones';
import { claseCategoria } from '../categorias';

type Aviso = { texto: string; tipo: 'success' | 'error' } | null;
type TipoIniciativa = 'PROPUESTA' | 'DEBATE';
type CategoriaPropuesta = 'TODAS' | 'GENERAL' | 'SALUD' | 'EDUCACION' | 'MEDIO_AMBIENTE' | 'INFRAESTRUCTURA';


const CATEGORIAS_PROPUESTA: { valor: Exclude<CategoriaPropuesta, 'TODAS'>; etiqueta: string }[] = [
  { valor: 'GENERAL', etiqueta: 'General' },
  { valor: 'SALUD', etiqueta: 'Salud' },
  { valor: 'EDUCACION', etiqueta: 'Educación' },
  { valor: 'MEDIO_AMBIENTE', etiqueta: 'Medio ambiente' },
  { valor: 'INFRAESTRUCTURA', etiqueta: 'Infraestructura' },
];

/** Convierte las rutas de imágenes que devuelve Spring en direcciones completas para el navegador. */
function urlImagen(ruta: string): string {
  return new URL(ruta, `${API_BASE}/`).toString();
}

/** Administra ciudadanos, propuestas y debates con datos reales del backend y mensajes controlados. */
export function PanelAdministrador() {
  const [propuestas, establecerPropuestas] = useState<Propuesta[]>([]);
  const [debates, establecerDebates] = useState<Debate[]>([]);
  const [ciudadanos, establecerCiudadanos] = useState<Ciudadano[]>([]);
  const [errorCarga, establecerErrorCarga] = useState('');
  const [cargando, establecerCargando] = useState(true);
  const [aviso, establecerAviso] = useState<Aviso>(null);
  const [ciudadanoEnEdicion, establecerCiudadanoEnEdicion] = useState<Ciudadano | null>(null);
  const [propuestaEnEdicion, establecerPropuestaEnEdicion] = useState<Propuesta | null>(null);
  const [debateEnEdicion, establecerDebateEnEdicion] = useState<Debate | null>(null);
  const [detalleSeleccionado, establecerDetalleSeleccionado] = useState<
    { tipo: 'PROPUESTA'; iniciativa: Propuesta } | { tipo: 'DEBATE'; iniciativa: Debate } | null
  >(null);
  const [tipoNuevaIniciativa, establecerTipoNuevaIniciativa] = useState<TipoIniciativa | null>(null);
  const [titulo, establecerTitulo] = useState('');
  const [descripcion, establecerDescripcion] = useState('');
  const [estado, establecerEstado] = useState<EstadoPropuesta>('PENDIENTE');
  const [categoriaPropuesta, establecerCategoriaPropuesta] = useState<CategoriaPropuesta>('TODAS');
  const [estadoFiltroPropuesta, establecerEstadoFiltroPropuesta] = useState<'TODOS' | EstadoPropuesta>('TODOS');
  const [busquedaPropuestas, establecerBusquedaPropuestas] = useState('');
  const [categoriaNuevaPropuesta, establecerCategoriaNuevaPropuesta] = useState<Exclude<CategoriaPropuesta, 'TODAS'>>('GENERAL');
  const [archivos, establecerArchivos] = useState<File[]>([]);
  const [imagenesEdicion, establecerImagenesEdicion] = useState<File[]>([]);
  const [adjuntosPropuesta, establecerAdjuntosPropuesta] = useState<File[]>([]);
  const [adjuntosEdicion, establecerAdjuntosEdicion] = useState<File[]>([]);
  const propuestasFiltradas = propuestas.filter((propuesta) =>
    (categoriaPropuesta === 'TODAS' || propuesta.categoria === categoriaPropuesta)
      && (estadoFiltroPropuesta === 'TODOS' || propuesta.estado === estadoFiltroPropuesta)
      && propuesta.titulo.toLocaleLowerCase().includes(busquedaPropuestas.trim().toLocaleLowerCase()));

  /** Recupera conjuntamente las listas para evitar que el panel muestre métricas parciales. */
  async function cargarDatos() {
    try {
      const [listaPropuestas, listaDebates, listaCiudadanos] = await Promise.all([
        api.propuestas(),
        api.debates(),
        api.ciudadanos(),
      ]);
      establecerPropuestas(listaPropuestas);
      establecerDebates(listaDebates);
      establecerCiudadanos(listaCiudadanos);
      establecerErrorCarga('');
    } catch (fallo) {
      establecerErrorCarga(fallo instanceof Error ? fallo.message : 'No se pudo cargar la información administrativa.');
    } finally {
      establecerCargando(false);
    }
  }

  useEffect(() => {
    let vigente = true;
    Promise.all([api.propuestas(), api.debates(), api.ciudadanos()])
      .then(([listaPropuestas, listaDebates, listaCiudadanos]) => {
        if (!vigente) return;
        establecerPropuestas(listaPropuestas);
        establecerDebates(listaDebates);
        establecerCiudadanos(listaCiudadanos);
        establecerErrorCarga('');
      })
      .catch((fallo: Error) => {
        if (vigente) establecerErrorCarga(fallo.message);
      })
      .finally(() => {
        if (vigente) establecerCargando(false);
      });
    return () => {
      vigente = false;
    };
  }, []);

  /** Limpia el formulario y abre la ventana de creación para el tipo de iniciativa elegido. */
  function abrirCreacion(tipo: TipoIniciativa) {
    establecerTipoNuevaIniciativa(tipo);
    establecerTitulo('');
    establecerDescripcion('');
    establecerArchivos([]);
    establecerImagenesEdicion([]);
    establecerAdjuntosPropuesta([]);
    establecerAdjuntosEdicion([]);
    establecerEstado(tipo === 'PROPUESTA' ? 'PENDIENTE' : 'EN_PROGRESO');
    establecerCategoriaNuevaPropuesta('GENERAL');
    establecerAviso(null);
  }

  /** Crea una propuesta o un debate después de cargar sus imágenes opcionales. */
  async function crearIniciativa(evento: FormEvent) {
    evento.preventDefault();
    if (!tipoNuevaIniciativa) return;
    try {
      const imagenes = archivos.length ? await api.cargarImagenes(archivos) : [];
      if (tipoNuevaIniciativa === 'PROPUESTA') {
        await api.crearPropuesta(
          { titulo, descripcion, estado, categoria: categoriaNuevaPropuesta, imagenes },
          adjuntosPropuesta,
        );
      } else {
        await api.crearDebate({ titulo, descripcion, estado, imagenes });
      }
      establecerTipoNuevaIniciativa(null);
      establecerAviso({ texto: 'La iniciativa se creó correctamente.', tipo: 'success' });
      await cargarDatos();
    } catch (fallo) {
      establecerAviso({ texto: fallo instanceof Error ? fallo.message : 'No se pudo crear la iniciativa.', tipo: 'error' });
    }
  }

  /** Actualiza el perfil básico del ciudadano y refresca la lista de administración. */
  async function guardarCiudadano(evento: FormEvent) {
    evento.preventDefault();
    if (!ciudadanoEnEdicion) return;
    const id = ciudadanoEnEdicion.id_usuario ?? ciudadanoEnEdicion.idUsuario;
    if (!id) return;
    try {
      await api.actualizarCiudadano(id, ciudadanoEnEdicion);
      establecerCiudadanoEnEdicion(null);
      establecerAviso({ texto: 'El ciudadano se actualizó correctamente.', tipo: 'success' });
      await cargarDatos();
    } catch (fallo) {
      establecerAviso({ texto: fallo instanceof Error ? fallo.message : 'No se pudo actualizar el ciudadano.', tipo: 'error' });
    }
  }

  /** Solicita confirmación antes de eliminar una cuenta ciudadana. */
  async function eliminarCiudadano(id?: number) {
    if (!id || !window.confirm('¿Querés eliminar este ciudadano?')) return;
    try {
      await api.eliminarCiudadano(id);
      establecerAviso({ texto: 'El ciudadano se eliminó correctamente.', tipo: 'success' });
      await cargarDatos();
    } catch (fallo) {
      establecerAviso({ texto: fallo instanceof Error ? fallo.message : 'No se pudo eliminar el ciudadano.', tipo: 'error' });
    }
  }

  /** Persiste los cambios en una propuesta y sus imágenes y adjuntos asociados. */
  async function guardarPropuesta(evento: FormEvent) {
    evento.preventDefault();
    if (!propuestaEnEdicion) return;
    const id = propuestaEnEdicion.idPropuesta ?? propuestaEnEdicion.id_propuesta;
    if (!id) return;
    try {
      let imagenes = propuestaEnEdicion.imagenes ?? [];
      if (imagenesEdicion.length) {
        imagenes = [...imagenes, ...await api.cargarImagenes(imagenesEdicion)];
        establecerPropuestaEnEdicion({ ...propuestaEnEdicion, imagenes });
        establecerImagenesEdicion([]);
      }
      const propuesta = {
        titulo: propuestaEnEdicion.titulo,
        descripcion: propuestaEnEdicion.descripcion,
        fechaCreacion: propuestaEnEdicion.fechaCreacion,
        estado: propuestaEnEdicion.estado,
        categoria: propuestaEnEdicion.categoria,
        imagenes,
      };
      await api.actualizarPropuesta(id, propuesta, adjuntosEdicion);
      establecerPropuestaEnEdicion(null);
      establecerImagenesEdicion([]);
      establecerAdjuntosEdicion([]);
      establecerAviso({ texto: 'La propuesta se actualizó correctamente.', tipo: 'success' });
      await cargarDatos();
    } catch (fallo) {
      establecerAviso({ texto: fallo instanceof Error ? fallo.message : 'No se pudo actualizar la propuesta.', tipo: 'error' });
    }
  }

  /** Cierra la edición sin conservar archivos que solo estaban seleccionados localmente. */
  function cancelarEdicionPropuesta() {
    establecerPropuestaEnEdicion(null);
    establecerImagenesEdicion([]);
    establecerAdjuntosEdicion([]);
  }

  /** Guarda los cambios administrativos de título, descripción o estado del debate. */
  async function guardarDebate(evento: FormEvent) {
    evento.preventDefault();
    if (!debateEnEdicion) return;
    try {
      await api.actualizarDebate(debateEnEdicion.idDebate, debateEnEdicion);
      establecerDebateEnEdicion(null);
      establecerAviso({ texto: 'El debate se actualizó correctamente.', tipo: 'success' });
      await cargarDatos();
    } catch (fallo) {
      establecerAviso({ texto: fallo instanceof Error ? fallo.message : 'No se pudo actualizar el debate.', tipo: 'error' });
    }
  }

  /** Elimina la propuesta o el debate seleccionado después de confirmar la acción. */
  async function eliminarIniciativa(tipo: TipoIniciativa, id: number) {
    const etiqueta = tipo === 'PROPUESTA' ? 'la propuesta' : 'el debate';
    if (!window.confirm(`¿Querés eliminar ${etiqueta}? Esta acción no se puede deshacer.`)) return;
    try {
      if (tipo === 'PROPUESTA') await api.eliminarPropuesta(id);
      else await api.eliminarDebate(id);
      establecerAviso({ texto: 'La iniciativa se eliminó correctamente.', tipo: 'success' });
      await cargarDatos();
    } catch (fallo) {
      establecerAviso({ texto: fallo instanceof Error ? fallo.message : 'No se pudo eliminar la iniciativa.', tipo: 'error' });
    }
  }

  return (
    <>
      <TituloPagina subtitulo="Administración" titulo="Panel de control" />
      <section className="stats" aria-label="Resumen del panel">
        <Estadistica etiqueta="Propuestas" valor={propuestas.length} icono="documento" tipo="propuestas" />
        <Estadistica etiqueta="Activas" valor={propuestas.filter((item) => item.estado === 'EN_PROGRESO').length} icono="actividad" tipo="activas" />
        <Estadistica etiqueta="Debates" valor={debates.length} icono="comentario" tipo="debates" />
        <Estadistica etiqueta="Ciudadanos" valor={ciudadanos.length} icono="usuarios" tipo="ciudadanos" />
      </section>

      {errorCarga && <p className="alert error" role="alert">{errorCarga}</p>}
      {aviso && <p className={`alert ${aviso.tipo}`} role={aviso.tipo === 'error' ? 'alert' : 'status'}>{aviso.texto}</p>}
      {cargando && <p role="status">Cargando datos del panel…</p>}
      <GestionVerificaciones alCambiar={() => void cargarDatos()} />

      {detalleSeleccionado && (
        <DetallesIniciativa
          key={`${detalleSeleccionado.tipo}-${detalleSeleccionado.tipo === 'PROPUESTA'
            ? detalleSeleccionado.iniciativa.idPropuesta ?? detalleSeleccionado.iniciativa.id_propuesta
            : detalleSeleccionado.iniciativa.idDebate}`}
          seleccion={detalleSeleccionado}
          alCerrar={() => establecerDetalleSeleccionado(null)}
        />
      )}

      {ciudadanoEnEdicion && (
        <section className="modal-admin-fondo" role="presentation" onMouseDown={(evento) => {
          if (evento.target === evento.currentTarget) establecerCiudadanoEnEdicion(null);
        }}>
          <form className="form-card modal-admin" onSubmit={guardarCiudadano} aria-labelledby="titulo-editar-ciudadano">
            <h2 id="titulo-editar-ciudadano">Editar ciudadano</h2>
            <label htmlFor="editar-nombre-ciudadano">Nombre</label>
            <input id="editar-nombre-ciudadano" value={ciudadanoEnEdicion.nombre} onChange={(evento) => establecerCiudadanoEnEdicion({ ...ciudadanoEnEdicion, nombre: evento.target.value })} required />
            <label htmlFor="editar-email-ciudadano">Correo electrónico</label>
            <input id="editar-email-ciudadano" type="email" value={ciudadanoEnEdicion.email} onChange={(evento) => establecerCiudadanoEnEdicion({ ...ciudadanoEnEdicion, email: evento.target.value })} required />
            <div className="vote-actions">
              <button className="button" type="submit">Guardar cambios</button>
              <button type="button" onClick={() => establecerCiudadanoEnEdicion(null)}>Cancelar</button>
            </div>
          </form>
        </section>
      )}

      {propuestaEnEdicion && (
        <section className="modal-admin-fondo" role="presentation" onMouseDown={(evento) => {
          if (evento.target === evento.currentTarget) cancelarEdicionPropuesta();
        }}>
          <form className="form-card modal-admin" onSubmit={guardarPropuesta} aria-labelledby="titulo-editar-propuesta">
            <h2 id="titulo-editar-propuesta">Editar propuesta</h2>
            <label htmlFor="editar-titulo-propuesta">Título</label>
            <input id="editar-titulo-propuesta" value={propuestaEnEdicion.titulo} onChange={(evento) => establecerPropuestaEnEdicion({ ...propuestaEnEdicion, titulo: evento.target.value })} required maxLength={120} />
            <label htmlFor="editar-descripcion-propuesta">Descripción</label>
            <textarea id="editar-descripcion-propuesta" value={propuestaEnEdicion.descripcion} onChange={(evento) => establecerPropuestaEnEdicion({ ...propuestaEnEdicion, descripcion: evento.target.value })} rows={4} required maxLength={2000} />
            <label htmlFor="editar-categoria-propuesta">Categoría</label>
            <select id="editar-categoria-propuesta" value={propuestaEnEdicion.categoria ?? 'GENERAL'} onChange={(evento) => establecerPropuestaEnEdicion({ ...propuestaEnEdicion, categoria: evento.target.value })}>
              {CATEGORIAS_PROPUESTA.map((opcion) => <option key={opcion.valor} value={opcion.valor}>{opcion.etiqueta}</option>)}
            </select>
            <label htmlFor="editar-estado-propuesta">Estado</label>
            <select id="editar-estado-propuesta" value={propuestaEnEdicion.estado ?? 'PENDIENTE'} onChange={(evento) => establecerPropuestaEnEdicion({ ...propuestaEnEdicion, estado: evento.target.value as EstadoPropuesta })}>
              <option value="PENDIENTE">Pendiente</option>
              <option value="EN_PROGRESO">En progreso</option>
              <option value="TERMINADO">Terminado</option>
            </select>
            {!!propuestaEnEdicion.imagenes?.length && (
              <div className="mini-galeria" aria-label="Imágenes actuales de la propuesta">
                {propuestaEnEdicion.imagenes.map((imagen, indice) => (
                  <figure key={`${imagen}-${indice}`}>
                    <img src={urlImagen(imagen)} alt={`Imagen ${indice + 1} de la propuesta`} />
                    <button
                      type="button"
                      aria-label={`Quitar imagen ${indice + 1}`}
                      onClick={() => establecerPropuestaEnEdicion({
                        ...propuestaEnEdicion,
                        imagenes: propuestaEnEdicion.imagenes?.filter((_, posicion) => posicion !== indice),
                      })}
                    >
                      Quitar
                    </button>
                  </figure>
                ))}
              </div>
            )}
            <SelectorImagenes
              archivos={imagenesEdicion}
              alCambiar={establecerImagenesEdicion}
              existentes={propuestaEnEdicion.imagenes?.length ?? 0}
            />
            {!!propuestaEnEdicion.adjuntos?.length && (
              <div>
                <p>Adjuntos actuales (se conservan):</p>
                <ul>
                  {propuestaEnEdicion.adjuntos.map((adjunto) => (
                    <li key={adjunto.idAdjunto}>
                      <a href={api.urlAdjunto(adjunto)}>{adjunto.nombreArchivo}</a>
                    </li>
                  ))}
                </ul>
              </div>
            )}
            <SelectorAdjuntos
              archivos={adjuntosEdicion}
              alCambiar={establecerAdjuntosEdicion}
              existentes={propuestaEnEdicion.adjuntos?.length ?? 0}
            />
            <div className="vote-actions">
              <button className="button" type="submit">Guardar cambios</button>
              <button type="button" onClick={cancelarEdicionPropuesta}>Cancelar</button>
            </div>
          </form>
        </section>
      )}

      {debateEnEdicion && (
        <section className="modal-admin-fondo" role="presentation" onMouseDown={(evento) => {
          if (evento.target === evento.currentTarget) establecerDebateEnEdicion(null);
        }}>
          <form className="form-card modal-admin" onSubmit={guardarDebate} aria-labelledby="titulo-editar-debate">
            <h2 id="titulo-editar-debate">Editar debate</h2>
            <label htmlFor="editar-titulo-debate">Título</label>
            <input id="editar-titulo-debate" value={debateEnEdicion.titulo} onChange={(evento) => establecerDebateEnEdicion({ ...debateEnEdicion, titulo: evento.target.value })} required maxLength={120} />
            <label htmlFor="editar-descripcion-debate">Descripción</label>
            <textarea id="editar-descripcion-debate" value={debateEnEdicion.descripcion} onChange={(evento) => establecerDebateEnEdicion({ ...debateEnEdicion, descripcion: evento.target.value })} rows={4} required maxLength={2000} />
            <label htmlFor="editar-estado-debate">Estado</label>
            <select id="editar-estado-debate" value={debateEnEdicion.estado ?? 'EN_PROGRESO'} onChange={(evento) => establecerDebateEnEdicion({ ...debateEnEdicion, estado: evento.target.value as EstadoPropuesta })}>
              <option value="PENDIENTE">Pendiente</option>
              <option value="EN_PROGRESO">En progreso</option>
              <option value="TERMINADO">Terminado</option>
            </select>
            {!!debateEnEdicion.imagenes?.length && (
              <div className="mini-galeria">
                {debateEnEdicion.imagenes.map((imagen) => <img key={imagen} src={urlImagen(imagen)} alt="Imagen existente del debate" />)}
              </div>
            )}
            <div className="vote-actions">
              <button className="button" type="submit">Guardar cambios</button>
              <button type="button" onClick={() => establecerDebateEnEdicion(null)}>Cancelar</button>
            </div>
          </form>
        </section>
      )}

      {tipoNuevaIniciativa && (
        <section className="modal-admin-fondo" role="presentation" onMouseDown={(evento) => {
          if (evento.target === evento.currentTarget) establecerTipoNuevaIniciativa(null);
        }}>
          <form className="form-card modal-admin" onSubmit={crearIniciativa} aria-labelledby="titulo-nueva-iniciativa">
            <div className="section-heading">
              <h2 id="titulo-nueva-iniciativa">Crear {tipoNuevaIniciativa === 'PROPUESTA' ? 'propuesta' : 'debate'}</h2>
              <button className="boton-icono" type="button" aria-label="Cerrar formulario" onClick={() => establecerTipoNuevaIniciativa(null)}><Icono nombre="cerrar" /></button>
            </div>
            <label htmlFor="nueva-iniciativa-titulo">Título</label>
            <input id="nueva-iniciativa-titulo" value={titulo} onChange={(evento) => establecerTitulo(evento.target.value)} required maxLength={120} />
            <label htmlFor="nueva-iniciativa-descripcion">Descripción</label>
            <textarea id="nueva-iniciativa-descripcion" value={descripcion} onChange={(evento) => establecerDescripcion(evento.target.value)} rows={4} required maxLength={2000} />
            {tipoNuevaIniciativa === 'PROPUESTA' && (
              <>
                <label htmlFor="nueva-iniciativa-categoria">Categoría</label>
                <select id="nueva-iniciativa-categoria" value={categoriaNuevaPropuesta} onChange={(evento) => establecerCategoriaNuevaPropuesta(evento.target.value as Exclude<CategoriaPropuesta, 'TODAS'>)}>
                  {CATEGORIAS_PROPUESTA.map((opcion) => <option key={opcion.valor} value={opcion.valor}>{opcion.etiqueta}</option>)}
                </select>
                <label htmlFor="nueva-iniciativa-estado">Estado</label>
                <select id="nueva-iniciativa-estado" value={estado} onChange={(evento) => establecerEstado(evento.target.value as EstadoPropuesta)}>
                  <option value="PENDIENTE">Pendiente</option>
                  <option value="EN_PROGRESO">En progreso</option>
                  <option value="TERMINADO">Terminado</option>
                </select>
              </>
            )}
            <SelectorImagenes archivos={archivos} alCambiar={establecerArchivos} />
            {tipoNuevaIniciativa === 'PROPUESTA' && (
              <SelectorAdjuntos archivos={adjuntosPropuesta} alCambiar={establecerAdjuntosPropuesta} />
            )}
            <div className="vote-actions">
              <button className="button" type="submit"><Icono nombre="crear" /> Crear iniciativa</button>
              <button type="button" onClick={() => establecerTipoNuevaIniciativa(null)}>Cancelar</button>
            </div>
          </form>
        </section>
      )}

      <section className="panel">
        <div className="section-heading"><h2>Gestión de propuestas</h2>
          <button className="button" type="button" onClick={() => abrirCreacion('PROPUESTA')}><Icono nombre="crear" /> Nueva propuesta</button>
        </div>
        <div className="filtros-propuestas-admin">
          <label htmlFor="buscar-propuestas-admin">Buscar por nombre o título
            <input id="buscar-propuestas-admin" type="search" value={busquedaPropuestas} onChange={(evento) => establecerBusquedaPropuestas(evento.target.value)} placeholder="Escribí un título…" />
          </label>
          <label htmlFor="filtro-estado-admin">Estado de propuesta
            <select id="filtro-estado-admin" value={estadoFiltroPropuesta} onChange={(evento) => establecerEstadoFiltroPropuesta(evento.target.value as 'TODOS' | EstadoPropuesta)}>
              <option value="TODOS">Todos los estados</option>
              <option value="PENDIENTE">Pendiente</option>
              <option value="EN_PROGRESO">En progreso</option>
              <option value="TERMINADO">Terminado</option>
            </select>
          </label>
          <label htmlFor="filtro-categoria-admin">Categoría
            <select id="filtro-categoria-admin" value={categoriaPropuesta} onChange={(evento) => establecerCategoriaPropuesta(evento.target.value as CategoriaPropuesta)}>
              <option value="TODAS">Todas las categorías</option>
              {CATEGORIAS_PROPUESTA.map((opcion) => <option key={opcion.valor} value={opcion.valor}>{opcion.etiqueta}</option>)}
            </select>
          </label>
        </div>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Propuesta</th><th>Categoría</th><th>Estado</th><th>Imágenes</th><th>Archivos</th><th>Acciones</th></tr></thead>
            <tbody>
              {propuestasFiltradas.map((propuesta) => {
                const id = propuesta.idPropuesta ?? propuesta.id_propuesta;
                const archivosCantidad = propuesta.adjuntos?.length ?? 0;
                if (!id) return null;
                return (
                  <tr key={id}>
                    <td><button className="link-content" type="button" onClick={() => establecerDetalleSeleccionado({ tipo: 'PROPUESTA', iniciativa: propuesta })}>{propuesta.titulo}</button></td>
                    <td><span className={`etiqueta-categoria categoria-${claseCategoria(propuesta.categoria)}`}>{etiquetaCategoria(propuesta.categoria)}</span></td>
                    <td><span className={`estado estado-${normalizarEstado(propuesta.estado)}`}>{etiquetaEstado(propuesta.estado)}</span></td>
                    <td>{propuesta.imagenes?.length ?? 0}</td>
                    <td>{archivosCantidad}</td>
                    <td className="acciones-tabla">
                      <button className="boton-icono" type="button" aria-label={`Editar ${propuesta.titulo}`} onClick={() => {
                        establecerAdjuntosEdicion([]);
                        establecerImagenesEdicion([]);
                        establecerPropuestaEnEdicion(propuesta);
                      }} disabled={propuesta.tieneVotos} title={propuesta.tieneVotos ? 'Bloqueada porque la propuesta ya tiene votos' : 'Editar'}><Icono nombre="editar" /></button>
                      <button className="boton-icono peligro" type="button" aria-label={`Eliminar ${propuesta.titulo}`} title={propuesta.tieneVotos ? 'No se puede eliminar una propuesta con votos' : 'Eliminar'} disabled={propuesta.tieneVotos} onClick={() => void eliminarIniciativa('PROPUESTA', id)}><Icono nombre="eliminar" /></button>
                    </td>
                  </tr>
                );
              })}
              {!propuestasFiltradas.length && !cargando && <tr><td colSpan={6}>{propuestas.length ? 'No hay propuestas que coincidan con la búsqueda y los filtros.' : 'No hay propuestas registradas.'}</td></tr>}
              {!!propuestas.length && !propuestas.some((propuesta) => categoriaPropuesta === 'TODAS' || propuesta.categoria === categoriaPropuesta) && <tr><td colSpan={6}>No hay propuestas en esta categoría.</td></tr>}
            </tbody>
          </table>
        </div>
      </section>

      <section className="panel">
        <div className="section-heading"><h2>Gestión de debates</h2>
          <button className="button" type="button" onClick={() => abrirCreacion('DEBATE')}><Icono nombre="crear" /> Nuevo debate</button>
        </div>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Debate</th><th>Estado</th><th>Imágenes</th><th>Acciones</th></tr></thead>
            <tbody>
              {debates.map((debate) => (
                <tr key={debate.idDebate}>
                  <td><button className="link-content" type="button" onClick={() => establecerDetalleSeleccionado({ tipo: 'DEBATE', iniciativa: debate })}>{debate.titulo}</button></td>
                  <td><span className={`estado estado-${normalizarEstado(debate.estado)}`}>{etiquetaEstado(debate.estado)}</span></td>
                  <td>{debate.imagenes?.length ?? 0}</td>
                  <td className="acciones-tabla">
                    <button className="boton-icono" type="button" aria-label={`Editar ${debate.titulo}`} title="Editar" onClick={() => establecerDebateEnEdicion(debate)}><Icono nombre="editar" /></button>
                    <button className="boton-icono peligro" type="button" aria-label={`Eliminar ${debate.titulo}`} title="Eliminar" onClick={() => void eliminarIniciativa('DEBATE', debate.idDebate)}><Icono nombre="eliminar" /></button>
                  </td>
                </tr>
              ))}
              {!debates.length && !cargando && <tr><td colSpan={4}>No hay debates registrados.</td></tr>}
            </tbody>
          </table>
        </div>
      </section>

      <section className="panel">
        <h2>Gestión de ciudadanos</h2>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Nombre</th><th>Correo</th><th>DNI</th><th>Verificación</th><th>Acciones</th></tr></thead>
            <tbody>
              {ciudadanos.map((ciudadano) => {
                const id = ciudadano.id_usuario ?? ciudadano.idUsuario;
                return (
                  <tr key={id}>
                    <td>{ciudadano.nombre}</td><td>{ciudadano.email}</td><td>{ciudadano.dni ?? '—'}</td>
                    <td>{ciudadano.estadoVerificacion ?? 'PENDIENTE'}</td>
                    <td className="acciones-tabla">
                      <button className="boton-icono" type="button" aria-label={`Editar ${ciudadano.nombre}`} title="Editar" onClick={() => establecerCiudadanoEnEdicion(ciudadano)}><Icono nombre="editar" /></button>
                      <button className="boton-icono peligro" type="button" aria-label={`Eliminar ${ciudadano.nombre}`} title="Eliminar" onClick={() => void eliminarCiudadano(id)}><Icono nombre="eliminar" /></button>
                    </td>
                  </tr>
                );
              })}
              {!ciudadanos.length && !cargando && <tr><td colSpan={5}>No hay ciudadanos registrados.</td></tr>}
            </tbody>
          </table>
        </div>
      </section>

      <GestionUsuariosAdministrativos />
    </>
  );
}

/** Presenta el encabezado jerárquico de una vista del panel. */
function TituloPagina({ subtitulo, titulo }: { subtitulo: string; titulo: string }) {
  return <div className="page-title"><div><p className="eyebrow">{subtitulo}</p><h1>{titulo}</h1></div></div>;
}

/** Muestra un indicador resumido del volumen de información administrada. */
function Estadistica({
  etiqueta,
  valor,
  icono,
  tipo,
}: {
  etiqueta: string;
  valor: ReactNode;
  icono: 'documento' | 'actividad' | 'comentario' | 'usuarios';
  tipo: 'propuestas' | 'activas' | 'debates' | 'ciudadanos';
}) {
  return (
    <article className={`stat stat-${tipo}`}>
      <span className="stat-icono"><Icono nombre={icono} /></span>
      <div className="stat-contenido">
        <span className="stat-etiqueta">{etiqueta}</span>
        <strong>{valor}</strong>
      </div>
    </article>
  );
}

/** Normaliza el estado para la clase que aplica su color semántico. */
function normalizarEstado(estado?: string): string {
  return (estado ?? 'EN_PROGRESO').toLowerCase().replaceAll('_', '-');
}

/** Convierte los estados del backend en etiquetas para las personas usuarias. */
function etiquetaEstado(estado?: string): string {
  if (estado === 'PENDIENTE') return 'Pendiente';
  if (estado === 'TERMINADO') return 'Terminado';
  return 'En progreso';
}

/** Traduce una categoría técnica o indica que la propuesta todavía no tiene categoría. */
function etiquetaCategoria(categoria?: string): string {
  return CATEGORIAS_PROPUESTA.find((opcion) => opcion.valor === categoria)?.etiqueta ?? 'Sin categoría';
}
