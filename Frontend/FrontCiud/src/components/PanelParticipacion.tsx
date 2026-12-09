import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { claseCategoria } from '../categorias';
import {
  cargarComentarios,
  cargarContenidos,
  cargarEstadoVerificacion,
  cargarHistorialDebate,
  cargarHistorialPropuesta,
  cargarMisParticipaciones,
  emitirVoto,
  publicarComentario,
  urlAdjunto,
  urlImagen,
} from '../servicios/apiParticipacion';
import type {
  ComentarioPublico,
  ContenidoParticipativo,
  RespuestaVoto,
  CambioPropuesta,
  EstadoVerificacionCiudadano,
  ParticipacionCiudadana,
  TipoContenido,
} from '../servicios/apiParticipacion';
import Icono from './Icono';
import HistorialCambios from './HistorialCambios';
import ResultadosVotacion from './ResultadosVotacion';

type Seleccion = { tipo: TipoContenido; contenido: ContenidoParticipativo } | null;
type FiltroContenido = 'TODOS' | TipoContenido;
type EstadoFiltro = 'TODOS' | 'PENDIENTE' | 'EN_PROGRESO' | 'TERMINADO';
type FiltroParticipacion = 'TODAS' | 'VOTADAS' | 'PENDIENTES';
type CategoriaPropuesta = 'TODAS' | 'GENERAL' | 'SALUD' | 'EDUCACION' | 'MEDIO_AMBIENTE' | 'INFRAESTRUCTURA';

const CATEGORIAS_PROPUESTA: { valor: CategoriaPropuesta; etiqueta: string }[] = [
  { valor: 'TODAS', etiqueta: 'Todas las categorías' },
  { valor: 'GENERAL', etiqueta: 'General' },
  { valor: 'SALUD', etiqueta: 'Salud' },
  { valor: 'EDUCACION', etiqueta: 'Educación' },
  { valor: 'MEDIO_AMBIENTE', etiqueta: 'Medio ambiente' },
  { valor: 'INFRAESTRUCTURA', etiqueta: 'Infraestructura' },
];

interface Propiedades {
  soloPropuestas?: boolean;
  alSolicitarSesion: () => void;
  abrirPropuestaId?: number | null;
  alAbrirPropuesta?: () => void;
  abrirDebateId?: number | null;
  alAbrirDebate?: () => void;
}

/** Presenta propuestas y debates, y abre una ficha modal con adjuntos, votación y conversación pública. */
export default function PanelParticipacion({
  soloPropuestas = false,
  alSolicitarSesion,
  abrirPropuestaId,
  alAbrirPropuesta,
  abrirDebateId,
  alAbrirDebate,
}: Propiedades) {
  const [propuestas, establecerPropuestas] = useState<ContenidoParticipativo[]>([]);
  const [debates, establecerDebates] = useState<ContenidoParticipativo[]>([]);
  const [seleccion, establecerSeleccion] = useState<Seleccion>(null);
  const [filtro, establecerFiltro] = useState<FiltroContenido>(soloPropuestas ? 'PROPUESTA' : 'TODOS');
  const [categoria, establecerCategoria] = useState<CategoriaPropuesta>('TODAS');
  const [estado, establecerEstado] = useState<EstadoFiltro>('TODOS');
  const [busqueda, establecerBusqueda] = useState('');
  const [comentarios, establecerComentarios] = useState<ComentarioPublico[]>([]);
  const [textoComentario, establecerTextoComentario] = useState('');
  const [comprobante, establecerComprobante] = useState<RespuestaVoto | null>(null);
  const [errorVoto, establecerErrorVoto] = useState('');
  const [cargando, establecerCargando] = useState(true);
  const [publicando, establecerPublicando] = useState(false);
  const [error, establecerError] = useState('');
  const [mensaje, establecerMensaje] = useState('');
  const [estadoVerificacion, establecerEstadoVerificacion] = useState<EstadoVerificacionCiudadano | null>(null);
  const [misParticipacionesCargadas, establecerMisParticipaciones] = useState<ParticipacionCiudadana[] | null>(null);
  const [filtroParticipacion, establecerFiltroParticipacion] = useState<FiltroParticipacion>('TODAS');
  const [resultadoHistorial, establecerResultadoHistorial] = useState<
    { clave: string; registros: CambioPropuesta[]; error: string } | null
  >(null);
  const autenticado = Boolean(localStorage.getItem('almavota_token'));
  const misParticipaciones = autenticado ? misParticipacionesCargadas ?? [] : [];
  const participacionesListas = !autenticado || misParticipacionesCargadas !== null;
  const claveHistorial = seleccion ? `${seleccion.tipo}-${obtenerId(seleccion.tipo, seleccion.contenido)}` : null;
  const historialActual = resultadoHistorial?.clave === claveHistorial ? resultadoHistorial : null;
  const historial = historialActual?.registros ?? [];
  const errorHistorial = historialActual?.error ?? '';
  const cargandoHistorial = claveHistorial !== null && historialActual === null;
  // Clave compuesta: una propuesta y un debate pueden compartir el mismo ID numérico.
  const clavesParticipadas = new Set(misParticipaciones
    .map((participacion) => `${participacion.tipoContenido}-${participacion.idContenido}`));
  const yaVotado = (tipo: TipoContenido, contenido: ContenidoParticipativo) =>
    clavesParticipadas.has(`${tipo}-${obtenerId(tipo, contenido)}`);

  /** Actualiza en conjunto ambas listas para mantener sincronizada la vista pública y ciudadana. */
  useEffect(() => {
    let vigente = true;
    cargarContenidos()
      .then((datos) => {
        if (!vigente) return;
        establecerPropuestas(datos.propuestas);
        establecerDebates(datos.debates);
        establecerError('');
      })
      .catch((fallo: Error) => {
        if (vigente) establecerError(fallo.message);
      })
      .finally(() => {
        if (vigente) establecerCargando(false);
      });
    return () => {
      vigente = false;
    };
  }, []);

  useEffect(() => {
    if (!autenticado) return;
    let vigente = true;
    Promise.all([cargarEstadoVerificacion(), cargarMisParticipaciones()])
      .then(([estadoCiudadano, participaciones]) => {
        if (!vigente) return;
        establecerEstadoVerificacion(estadoCiudadano);
        establecerMisParticipaciones(participaciones);
      })
      .catch((fallo: Error) => {
        if (vigente) establecerError(fallo.message);
      });
    return () => {
      vigente = false;
    };
  }, [autenticado]);

  useEffect(() => {
    if (!seleccion) return;
    let vigente = true;
    cargarComentarios(seleccion.tipo, obtenerId(seleccion.tipo, seleccion.contenido))
      .then((lista) => {
        if (vigente) establecerComentarios(lista);
      })
      .catch((fallo: Error) => {
        if (vigente) establecerError(fallo.message);
      });
    return () => {
      vigente = false;
    };
  }, [seleccion]);

  useEffect(() => {
    if (!claveHistorial || !seleccion) return;
    let vigente = true;
    const cargarHistorial = seleccion.tipo === 'PROPUESTA' ? cargarHistorialPropuesta : cargarHistorialDebate;
    cargarHistorial(obtenerId(seleccion.tipo, seleccion.contenido))
      .then((registros) => {
        if (vigente) establecerResultadoHistorial({ clave: claveHistorial, registros, error: '' });
      })
      .catch((fallo: Error) => {
        if (vigente) establecerResultadoHistorial({ clave: claveHistorial, registros: [], error: fallo.message });
      });
    return () => {
      vigente = false;
    };
  }, [seleccion, claveHistorial]);

  useEffect(() => {
    if (!abrirPropuestaId || !propuestas.length) return;
    const propuesta = propuestas.find((item) => obtenerId('PROPUESTA', item) === abrirPropuestaId);
    if (propuesta) {
      abrirContenido('PROPUESTA', propuesta);
      alAbrirPropuesta?.();
    }
  }, [abrirPropuestaId, propuestas, alAbrirPropuesta]);

  useEffect(() => {
    if (!abrirDebateId || !debates.length) return;
    const debate = debates.find((item) => obtenerId('DEBATE', item) === abrirDebateId);
    if (debate) {
      abrirContenido('DEBATE', debate);
      alAbrirDebate?.();
    }
  }, [abrirDebateId, debates, alAbrirDebate]);

  /** Reinicia los avisos y abre el contenido elegido para comenzar una conversación nueva. */
  function abrirContenido(tipo: TipoContenido, contenido: ContenidoParticipativo) {
    establecerComentarios([]);
    establecerComprobante(null);
    establecerErrorVoto('');
    establecerMensaje('');
    establecerError('');
    establecerSeleccion({ tipo, contenido });
  }

  useEffect(() => {
    if (!seleccion) return;
    /** Cierra el diálogo con Escape y devuelve el desplazamiento de la página al estado previo. */
    function cerrarConEscape(evento: KeyboardEvent) {
      if (evento.key === 'Escape') establecerSeleccion(null);
    }
    document.addEventListener('keydown', cerrarConEscape);
    document.body.classList.add('modal-abierto');
    return () => {
      document.removeEventListener('keydown', cerrarConEscape);
      document.body.classList.remove('modal-abierto');
    };
  }, [seleccion]);

  /** Envía la opción sin vincularla a la identidad en la respuesta ni en la interfaz. */
  async function votar(opcion: 'A_FAVOR' | 'EN_CONTRA') {
    if (!seleccion) return;
    if (!autenticado) {
      alSolicitarSesion();
      return;
    }
    if (estadoVerificacion?.estadoVerificacion !== 'VERIFICADO') {
      establecerErrorVoto('Solo las cuentas ciudadanas verificadas pueden participar en una votación.');
      return;
    }
    if (yaVotado(seleccion.tipo, seleccion.contenido)) {
      establecerErrorVoto(seleccion.tipo === 'PROPUESTA' ? 'Ya votaste esta propuesta.' : 'Ya votaste este debate.');
      return;
    }
    try {
      establecerPublicando(true);
      establecerErrorVoto('');
      const respuesta = await emitirVoto(
        seleccion.tipo,
        obtenerId(seleccion.tipo, seleccion.contenido),
        opcion,
      );
      establecerComprobante(respuesta);
      establecerMensaje('Tu participación quedó registrada. La opción elegida no se guarda asociada a tu identidad.');
      establecerMisParticipaciones(await cargarMisParticipaciones());
    } catch (fallo) {
      establecerErrorVoto(fallo instanceof Error ? fallo.message : 'No se pudo registrar el voto.');
    } finally {
      establecerPublicando(false);
    }
  }

  /** Publica el comentario y vuelve a cargar la conversación para que quede visible inmediatamente. */
  async function comentar(evento: FormEvent) {
    evento.preventDefault();
    if (!seleccion) return;
    if (!autenticado) {
      alSolicitarSesion();
      return;
    }
    try {
      establecerPublicando(true);
      establecerError('');
      const id = obtenerId(seleccion.tipo, seleccion.contenido);
      await publicarComentario(seleccion.tipo, id, textoComentario);
      establecerTextoComentario('');
      establecerComentarios(await cargarComentarios(seleccion.tipo, id));
      establecerMensaje('Tu comentario ya está visible para la comunidad.');
    } catch (fallo) {
      establecerError(fallo instanceof Error ? fallo.message : 'No se pudo publicar el comentario.');
    } finally {
      establecerPublicando(false);
    }
  }

  const coincideConFiltros = (tipo: TipoContenido, contenido: ContenidoParticipativo) =>
    (estado === 'TODOS' || contenido.estado === estado)
    && (tipo === 'DEBATE' || categoria === 'TODAS' || contenido.categoria === categoria)
    && (filtroParticipacion === 'TODAS'
      || (filtroParticipacion === 'VOTADAS' ? yaVotado(tipo, contenido) : !yaVotado(tipo, contenido)))
    && contenido.titulo.toLocaleLowerCase().includes(busqueda.trim().toLocaleLowerCase());
  const propuestasVisibles = propuestas.filter((contenido) => coincideConFiltros('PROPUESTA', contenido));
  const debatesVisibles = debates.filter((contenido) => coincideConFiltros('DEBATE', contenido));
  const filtrosPropuestasActivos = Boolean(busqueda.trim()) || estado !== 'TODOS'
    || categoria !== 'TODAS' || filtroParticipacion !== 'TODAS';
  const sinPropuestasCoincidentes = filtro !== 'DEBATE' && filtrosPropuestasActivos && !propuestasVisibles.length;
  const contenidos: { tipo: TipoContenido; contenido: ContenidoParticipativo }[] = [
    ...(filtro !== 'DEBATE' ? propuestasVisibles.map((contenido) => ({ tipo: 'PROPUESTA' as const, contenido })) : []),
    ...(!soloPropuestas && filtro !== 'PROPUESTA'
      ? debatesVisibles.map((contenido) => ({ tipo: 'DEBATE' as const, contenido }))
      : []),
  ];
  const votacionAbierta = seleccion?.tipo === 'PROPUESTA'
    ? seleccion.contenido.estado === 'EN_PROGRESO'
    : seleccion?.tipo === 'DEBATE'
      ? !seleccion.contenido.estado || seleccion.contenido.estado === 'EN_PROGRESO'
      : false;
  const yaParticipo = seleccion ? yaVotado(seleccion.tipo, seleccion.contenido) : false;

  return (
    <section className="participacion" aria-label="Propuestas y debates">
      {!cargando && !error && (
        <section className="stats-publicas" aria-label="Resumen de propuestas y debates">
          <article className="stat-publica stat-propuestas">
            <span className="stat-publica-icono"><Icono nombre="documento" /></span>
            <div>
              <span className="stat-publica-etiqueta">Propuestas</span>
              <strong>{propuestas.length}</strong>
            </div>
          </article>
          <article className="stat-publica stat-debates">
            <span className="stat-publica-icono"><Icono nombre="comentario" /></span>
            <div>
              <span className="stat-publica-etiqueta">Debates</span>
              <strong>{debates.length}</strong>
            </div>
          </article>
        </section>
      )}
      {!soloPropuestas && (
        <div className="filtros-contenido" role="group" aria-label="Filtrar contenido">
          {(['TODOS', 'PROPUESTA', 'DEBATE'] as const).map((opcion) => (
            <button
              key={opcion}
              type="button"
              className={filtro === opcion ? 'filtro activo' : 'filtro'}
              aria-pressed={filtro === opcion}
              onClick={() => establecerFiltro(opcion)}
            >
              {opcion === 'TODOS' ? 'Todo' : opcion === 'PROPUESTA' ? 'Propuestas' : 'Debates'}
            </button>
          ))}
        </div>
      )}
      {autenticado && estadoVerificacion && (
        <p className="aviso" role="status">
          {estadoVerificacion.estadoVerificacion === 'VERIFICADO'
            ? 'Cuenta verificada: ya podés participar en las votaciones.'
            : estadoVerificacion.estadoVerificacion === 'PENDIENTE'
              ? 'Verificación pendiente: podés consultar el contenido, pero todavía no votar.'
              : `Solicitud rechazada: ${estadoVerificacion.motivoRechazo ?? 'consultá con la administración.'}`}
        </p>
      )}
      {filtro !== 'DEBATE' && (
        <div className="filtros-propuestas">
          <label htmlFor="buscar-propuestas">Buscar propuestas por título
            <input id="buscar-propuestas" type="search" value={busqueda} onChange={(evento) => establecerBusqueda(evento.target.value)} placeholder="Escribí un título…" />
          </label>
          <label htmlFor="filtro-estado-propuestas">Estado de propuesta
            <select id="filtro-estado-propuestas" value={estado} onChange={(evento) => establecerEstado(evento.target.value as EstadoFiltro)}>
              <option value="TODOS">Todos los estados</option>
              <option value="PENDIENTE">Pendiente</option>
              <option value="EN_PROGRESO">En progreso</option>
              <option value="TERMINADO">Terminado</option>
            </select>
          </label>
        </div>
      )}
      {autenticado && (
        <label className="filtro-categoria" htmlFor="filtro-participacion">
          Mis propuestas
          <select
            id="filtro-participacion"
            value={filtroParticipacion}
            onChange={(evento) => establecerFiltroParticipacion(evento.target.value as FiltroParticipacion)}
          >
            <option value="TODAS">Todas</option>
            <option value="VOTADAS">Ya votadas</option>
            <option value="PENDIENTES">Pendientes de votar</option>
          </select>
        </label>
      )}
      {filtro !== 'DEBATE' && (
        <div className="filtro-categoria">
          <label htmlFor="filtro-categoria-propuestas">Filtrar propuestas por categoría</label>
          <select
            id="filtro-categoria-propuestas"
            value={categoria}
            onChange={(evento) => establecerCategoria(evento.target.value as CategoriaPropuesta)}
          >
            {CATEGORIAS_PROPUESTA.map((opcion) => (
              <option key={opcion.valor} value={opcion.valor}>{opcion.etiqueta}</option>
            ))}
          </select>
        </div>
      )}

      {error && <p className="aviso aviso-error" role="alert">{error}</p>}
      {cargando || (filtroParticipacion !== 'TODAS' && !participacionesListas && !error)
        ? <p className="estado-carga" role="status">Cargando iniciativas…</p> : (
        <div className="rejilla-contenido">
          {sinPropuestasCoincidentes && (
            <p className="estado-vacio">No hay propuestas que coincidan con la búsqueda y los filtros.</p>
          )}
          {contenidos.map(({ tipo, contenido }) => {
            const id = obtenerId(tipo, contenido);
            const imagen = contenido.imagenes?.[0];
            return (
              <button
                key={`${tipo}-${id}`}
                type="button"
                className="tarjeta-contenido"
                onClick={() => abrirContenido(tipo, contenido)}
              >
                {imagen && <img className="imagen-tarjeta" src={urlImagen(imagen)} alt="" loading="lazy" />}
                <span className={`estado estado-${normalizarEstado(contenido.estado)}`}>
                  {etiquetaEstado(contenido.estado)}
                </span>
                {autenticado && (
                  <span className="distintivo-contenido">
                    {estadoVerificacion?.estadoVerificacion === 'PENDIENTE'
                      ? 'Verificación pendiente'
                      : estadoVerificacion?.estadoVerificacion === 'RECHAZADO'
                        ? 'Solicitud rechazada'
                        : yaVotado(tipo, contenido)
                          ? 'Ya votaste'
                          : contenido.estado !== 'EN_PROGRESO'
                            ? 'Votación cerrada'
                            : 'Todavía no votaste'}
                  </span>
                )}
                <span className={`distintivo-contenido etiqueta-tipo tipo-${tipo.toLowerCase()}`}>
                  <Icono nombre={tipo === 'PROPUESTA' ? 'crear' : 'comentario'} />
                  {tipo === 'PROPUESTA' ? 'Propuesta' : 'Debate'}
                </span>
                <h3>{contenido.titulo}</h3>
                {tipo === 'PROPUESTA' && contenido.categoria && (
                  <span className={`categoria-contenido etiqueta-categoria categoria-${claseCategoria(contenido.categoria)}`}>{etiquetaCategoria(contenido.categoria)}</span>
                )}
                <p>{contenido.descripcion}</p>
                <span className="enlace-detalle">Ver detalle y participar <span aria-hidden="true">→</span></span>
              </button>
            );
          })}
          {!contenidos.length && !sinPropuestasCoincidentes && <p className="estado-vacio">Todavía no hay contenido para mostrar.</p>}
        </div>
      )}

      {seleccion && (
        <div
          className="fondo-modal"
          onMouseDown={(evento) => {
            if (evento.target === evento.currentTarget) establecerSeleccion(null);
          }}
        >
          <section
            className="modal-contenido"
            role="dialog"
            aria-modal="true"
            aria-labelledby="titulo-modal-contenido"
          >
            <header className="cabecera-modal">
              <div>
                <div className="etiquetas-iniciativa">
                  <span className={`etiqueta-tipo tipo-${seleccion.tipo.toLowerCase()}`}>
                    {seleccion.tipo === 'PROPUESTA' ? 'Propuesta' : 'Debate'}
                  </span>
                  {seleccion.tipo === 'PROPUESTA' && seleccion.contenido.categoria && (
                    <span className={`etiqueta-categoria categoria-${claseCategoria(seleccion.contenido.categoria)}`}>
                      {etiquetaCategoria(seleccion.contenido.categoria)}
                    </span>
                  )}
                  <span className={`estado estado-${normalizarEstado(seleccion.contenido.estado)}`}>
                    {etiquetaEstado(seleccion.contenido.estado)}
                  </span>
                </div>
                <h2 id="titulo-modal-contenido">{seleccion.contenido.titulo}</h2>
              </div>
              <button
                className="boton-icono cerrar-modal"
                type="button"
                aria-label="Cerrar detalle"
                onClick={() => establecerSeleccion(null)}
              >
                <Icono nombre="cerrar" />
              </button>
            </header>

            <p className="descripcion-modal">{seleccion.contenido.descripcion}</p>
            <section className="historial-propuesta" aria-label="Publicación e historial de cambios">
                <p>Publicado: {formatearFecha(seleccion.contenido.creadoEn ?? seleccion.contenido.fechaCreacion ?? '')}</p>
                {seleccion.contenido.actualizadoEn && (
                  <p>Última actualización: {formatearFecha(seleccion.contenido.actualizadoEn)}</p>
                )}
                <h3>Historial de cambios</h3>
                {cargandoHistorial && <p role="status">Cargando historial…</p>}
                {errorHistorial && <p className="aviso aviso-error" role="alert">{errorHistorial}</p>}
                {!cargandoHistorial && !errorHistorial && <HistorialCambios registros={historial} />}
                {!cargandoHistorial && !errorHistorial && !historial.length && <p>No hay modificaciones registradas.</p>}
              </section>
            {!!seleccion.contenido.imagenes?.length && (
              <div className="galeria-modal" aria-label="Imágenes de la iniciativa">
                {seleccion.contenido.imagenes.map((imagen, indice) => (
                  <img key={`${imagen}-${indice}`} src={urlImagen(imagen)} alt={`Imagen ${indice + 1} de ${seleccion.contenido.titulo}`} />
                ))}
              </div>
            )}
            {seleccion.tipo === 'PROPUESTA' && !!seleccion.contenido.adjuntos?.length && (
              <section className="adjuntos-propuesta" aria-label="Archivos adjuntos de la propuesta">
                <h3>Archivos adjuntos</h3>
                <ul>
                  {seleccion.contenido.adjuntos.map((adjunto) => (
                    <li key={adjunto.idAdjunto}>
                      <a href={urlAdjunto(adjunto.urlDescarga)}>{adjunto.nombreArchivo}</a>
                      <span> ({(adjunto.tamanoBytes / (1024 * 1024)).toFixed(2)} MB)</span>
                    </li>
                  ))}
                </ul>
              </section>
            )}

            <ResultadosVotacion key={`${seleccion.tipo}-${obtenerId(seleccion.tipo, seleccion.contenido)}`} id={obtenerId(seleccion.tipo, seleccion.contenido)} tipo={seleccion.tipo} />

            <div className="acciones-voto" role="group" aria-label="Votar">
              <button
                className="boton boton-favor"
                type="button"
                disabled={publicando || Boolean(comprobante) || !votacionAbierta || yaParticipo
                  || estadoVerificacion?.estadoVerificacion !== 'VERIFICADO'}
                onClick={() => void votar('A_FAVOR')}
              >
                <Icono nombre="a_favor" /> A favor
              </button>
              <button
                className="boton boton-contra"
                type="button"
                disabled={publicando || Boolean(comprobante) || !votacionAbierta || yaParticipo
                  || estadoVerificacion?.estadoVerificacion !== 'VERIFICADO'}
                onClick={() => void votar('EN_CONTRA')}
              >
                <Icono nombre="en_contra" /> En contra
              </button>
              {!autenticado && <button className="enlace-login" type="button" onClick={alSolicitarSesion}>Iniciar sesión para votar</button>}
            </div>
            {errorVoto && <p className="aviso aviso-error" role="alert">{errorVoto}</p>}
            {!votacionAbierta && (
              <p className="ayuda">La votación está cerrada mientras la iniciativa no esté en estado “En progreso”.</p>
            )}
            {yaParticipo && (
              <p className="aviso" role="status">
                {seleccion.tipo === 'PROPUESTA' ? 'Ya votaste esta propuesta.' : 'Ya votaste este debate.'} Tu elección es secreta.
              </p>
            )}
            {autenticado && estadoVerificacion?.estadoVerificacion !== 'VERIFICADO' && (
              <p className="ayuda">La votación se habilitará cuando la administración verifique tu cuenta.</p>
            )}

            {mensaje && <p className="aviso" role="status">{mensaje}</p>}

            <section className="conversacion" aria-labelledby="titulo-comentarios">
              <h3 id="titulo-comentarios">
                <Icono nombre="comentario" /> Conversación <span>({comentarios.length})</span>
              </h3>
              {autenticado ? (
                <form onSubmit={comentar} className="formulario-comentario">
                  <label htmlFor="nuevo-comentario">Compartí tu opinión</label>
                  <textarea
                    id="nuevo-comentario"
                    value={textoComentario}
                    onChange={(evento) => establecerTextoComentario(evento.target.value)}
                    maxLength={2000}
                    rows={3}
                    required
                    placeholder="Escribí un comentario respetuoso y constructivo…"
                  />
                  <small className="ayuda">{textoComentario.length}/2000 caracteres</small>
                  <button className="boton" type="submit" disabled={publicando}>
                    <Icono nombre="comentario" /> Publicar comentario
                  </button>
                </form>
              ) : (
                <p className="ayuda">Los comentarios son públicos. <button type="button" className="enlace-login" onClick={alSolicitarSesion}>Ingresá para comentar.</button></p>
              )}
              <div className="lista-comentarios" aria-live="polite">
                {comentarios.map((comentario) => (
                  <article className="comentario" key={comentario.idComentario}>
                    <div><strong>{comentario.nombreAutor}</strong><time dateTime={comentario.fecha}>{formatearFecha(comentario.fecha)}</time></div>
                    <p>{comentario.contenido}</p>
                  </article>
                ))}
                {!comentarios.length && <p className="ayuda">Todavía no hay comentarios. Iniciá la conversación.</p>}
              </div>
            </section>
          </section>
        </div>
      )}
    </section>
  );
}

/** Lee el identificador según el tipo de contenido, tolerando las nomenclaturas existentes de propuestas. */
function obtenerId(tipo: TipoContenido, contenido: ContenidoParticipativo): number {
  return Number(tipo === 'PROPUESTA'
    ? contenido.idPropuesta ?? contenido.id_propuesta
    : contenido.idDebate);
}

/** Normaliza el estado para usar clases visuales seguras y consistentes. */
function normalizarEstado(estado?: string): string {
  return (estado ?? 'EN_PROGRESO').toLowerCase().replaceAll('_', '-');
}

/** Traduce los estados técnicos a etiquetas breves para las tarjetas de contenido. */
function etiquetaEstado(estado?: string): string {
  if (estado === 'PENDIENTE') return 'Pendiente';
  if (estado === 'TERMINADO') return 'Terminado';
  return 'En progreso';
}

/** Presenta las categorías técnicas con etiquetas legibles para la comunidad. */
function etiquetaCategoria(categoria: string): string {
  return CATEGORIAS_PROPUESTA.find((opcion) => opcion.valor === categoria)?.etiqueta ?? categoria;
}

/** Formatea fechas del servidor y evita presentar una fecha inválida si el registro es antiguo. */
function formatearFecha(fecha: string): string {
  const valor = new Date(fecha);
  return Number.isNaN(valor.getTime()) ? 'Fecha no disponible' : valor.toLocaleString();
}
