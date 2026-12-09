import { URL_API } from './configuracion';
import { useEffect, useState } from 'react';
import LoginAuditor from './components/LoginAuditor';
import ResultadoAuditoria from './components/ResultadoAuditoria';
import HistorialPropuesta from './components/HistorialPropuesta';
import Icono from './components/Icono';
import { solicitarAuditoria } from './servicios/apiAuditoria';
import { urlPortal } from './servicios/sesion';
import { CLAVE_ULTIMA_ACTIVIDAD } from './servicios/sesion';
import type { RolAlmaVota } from './servicios/sesion';
import TemporizadorSesion from './components/TemporizadorSesion';
import logo from './assets/logo.jpeg';
import { claseCategoria } from './categorias';
import './interfaz.css';

interface Contenido {
  idPropuesta?: number;
  id_propuesta?: number;
  idDebate?: number;
  titulo: string;
  descripcion: string;
  categoria?: string;
  estado?: string;
  imagenes?: string[];
  fechaCreacion?: string;
  creadoEn?: string;
  creadoPor?: string;
  actualizadoEn?: string;
  actualizadoPor?: string;
}

interface ResumenVerificaciones {
  pendientes: number;
  verificados: number;
  rechazados: number;
}

interface Comentario {
  idComentario: number;
  contenido: string;
  nombreAutor: string;
  fecha: string;
}

type Seleccion = { tipo: 'propuestas' | 'debates'; item: Contenido } | null;

const CATEGORIAS_PROPUESTA = [
  { valor: 'TODAS', etiqueta: 'Todas las categorías' },
  { valor: 'GENERAL', etiqueta: 'General' },
  { valor: 'SALUD', etiqueta: 'Salud' },
  { valor: 'EDUCACION', etiqueta: 'Educación' },
  { valor: 'MEDIO_AMBIENTE', etiqueta: 'Medio ambiente' },
  { valor: 'INFRAESTRUCTURA', etiqueta: 'Infraestructura' },
];
const ESTADOS_PROPUESTA = [
  { valor: 'TODOS', etiqueta: 'Todos los estados' },
  { valor: 'PENDIENTE', etiqueta: 'Pendiente' },
  { valor: 'EN_PROGRESO', etiqueta: 'En progreso' },
  { valor: 'TERMINADO', etiqueta: 'Terminado' },
];

function esRolAlmaVota(rol?: string): rol is RolAlmaVota {
  return rol === 'CIUDADANO' || rol === 'ADMINISTRADOR' || rol === 'AUDITOR';
}

/** Lee el rol de una sesión vigente para impedir que este portal se use con otras cuentas. */
function rolDeSesion(): RolAlmaVota | null {
  const token = localStorage.getItem('almavota_token');
  if (!token) return null;
  try {
    const segmento = token.split('.')[1];
    if (!segmento) throw new Error('El token no contiene datos de sesión.');
    const base64 = segmento.replace(/-/g, '+').replace(/_/g, '/');
    const payload = JSON.parse(
      atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '=')),
    ) as { rol?: string; exp?: number };
    if (!payload.exp || payload.exp * 1000 <= Date.now()) {
      sessionStorage.setItem('almavota_sesion_expirada', '1');
      localStorage.removeItem('almavota_token');
      return null;
    }
    if (!esRolAlmaVota(payload.rol)) {
      sessionStorage.setItem('almavota_sesion_expirada', '1');
      localStorage.removeItem('almavota_token');
      return null;
    }
    return payload.rol;
  } catch {
    if (token) sessionStorage.setItem('almavota_sesion_expirada', '1');
    localStorage.removeItem('almavota_token');
    return null;
  }
}

/** Renderiza el portal auditora, sus consultas y una ventana detallada con trazabilidad descargable. */
export default function App() {
  const [rol, establecerRol] = useState<RolAlmaVota | null>(() => rolDeSesion());
  const [propuestas, establecerPropuestas] = useState<Contenido[]>([]);
  const [debates, establecerDebates] = useState<Contenido[]>([]);
  const [verificaciones, establecerVerificaciones] = useState<ResumenVerificaciones | null>(null);
  const [categoria, establecerCategoria] = useState('TODAS');
  const [estadoPropuesta, establecerEstadoPropuesta] = useState('TODOS');
  const [busquedaPropuestas, establecerBusquedaPropuestas] = useState('');
  const [seleccion, establecerSeleccion] = useState<Seleccion>(null);
  const [comentarios, establecerComentarios] = useState<Comentario[]>([]);
  const [cargando, establecerCargando] = useState(() => rolDeSesion() === 'AUDITOR');
  const [error, establecerError] = useState(() => {
    const expirada = sessionStorage.getItem('almavota_sesion_expirada') === '1';
    sessionStorage.removeItem('almavota_sesion_expirada');
    return expirada ? 'Tu sesión expiró. Iniciá sesión nuevamente para continuar.' : '';
  });

  useEffect(() => {
    function alExpirarSesion() {
      localStorage.removeItem('almavota_token');
      localStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
      establecerRol(null);
      establecerSeleccion(null);
      establecerComentarios([]);
      establecerPropuestas([]);
      establecerDebates([]);
      establecerCargando(false);
      establecerError('Tu sesión expiró. Iniciá sesión nuevamente para continuar.');
    }

    function recibirExpiracion(evento: Event) {
      const motivo = (evento as CustomEvent<{ motivo?: string }>).detail?.motivo;
      alExpirarSesion();
      if (motivo === 'inactividad') establecerError('Tu sesión finalizó por inactividad.');
      else if (motivo === 'otra_pestana') establecerError('La sesión se cerró en otra pestaña.');
    }

    window.addEventListener('almavota:sesion-expirada', recibirExpiracion);
    return () => window.removeEventListener('almavota:sesion-expirada', recibirExpiracion);
  }, []);

  useEffect(() => {
    if (rol !== 'AUDITOR') return;
    let vigente = true;
    const controlador = new AbortController();
    Promise.all([
      solicitarAuditoria('/propuestas/traer', controlador.signal),
      solicitarAuditoria('/debates/traer', controlador.signal),
      solicitarAuditoria('/resultados/auditor/verificaciones', controlador.signal),
    ])
      .then(async ([respuestaPropuestas, respuestaDebates, respuestaVerificaciones]) => {
        if (!respuestaPropuestas.ok || !respuestaDebates.ok || !respuestaVerificaciones.ok) {
          throw new Error('No se pudo cargar el listado de consultas.');
        }
        return await Promise.all([
          respuestaPropuestas.json() as Promise<Contenido[]>,
          respuestaDebates.json() as Promise<Contenido[]>,
          respuestaVerificaciones.json() as Promise<ResumenVerificaciones>,
        ]);
      })
      .then(([listaPropuestas, listaDebates, resumenVerificaciones]) => {
        if (!vigente) return;
        establecerPropuestas(listaPropuestas);
        establecerDebates(listaDebates);
        establecerVerificaciones(resumenVerificaciones);
        establecerError('');
      })
      .catch((fallo: Error) => {
        if (vigente && fallo.name !== 'AbortError') establecerError('No se pudieron cargar las consultas para auditoría.');
      })
      .finally(() => {
        if (vigente) establecerCargando(false);
      });
    return () => {
      vigente = false;
      controlador.abort();
    };
  }, [rol]);

  useEffect(() => {
    if (!seleccion) return;
    let vigente = true;
    const controlador = new AbortController();
    const tipoContenido = seleccion.tipo === 'propuestas' ? 'PROPUESTA' : 'DEBATE';
    const id = idDeContenido(seleccion.tipo, seleccion.item);
    const consulta = new URLSearchParams({ tipo: tipoContenido, id: String(id) });
    solicitarAuditoria(`/comentarios/contenido?${consulta}`, controlador.signal)
      .then((respuesta) => {
        if (!respuesta.ok) throw new Error();
        return respuesta.json() as Promise<Comentario[]>;
      })
      .then((lista) => {
        if (vigente) establecerComentarios(lista);
      })
      .catch((fallo: Error) => {
        if (vigente && fallo.name !== 'AbortError') establecerError('No se pudo cargar la conversación pública.');
      });
    return () => {
      vigente = false;
      controlador.abort();
    };
  }, [seleccion]);

  useEffect(() => {
    if (!seleccion) return;
    /** Permite cerrar el detalle con Escape y limita el desplazamiento a la ventana modal. */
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

  /** Acepta el inicio de sesión solo si el JWT corresponde al rol auditor. */
  function ingresar(rolIngresado: string) {
    if (!esRolAlmaVota(rolIngresado) || rolDeSesion() !== rolIngresado) {
      establecerError('La sesión recibida no es válida. Iniciá sesión nuevamente.');
      establecerRol(null);
      return;
    }
    if (rolIngresado !== 'AUDITOR') {
      establecerError('403 · Esta cuenta no tiene permisos para el portal auditor. Tu sesión sigue activa.');
      establecerRol(rolIngresado);
      return;
    }
    establecerError('');
    establecerCargando(true);
    establecerRol('AUDITOR');
  }

  /** Descarta el token local y retorna al acceso restringido del portal auditor. */
  function cerrarSesion() {
    localStorage.removeItem('almavota_token');
    localStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
    establecerRol(null);
    establecerSeleccion(null);
    establecerComentarios([]);
  }

  /** Limpia la conversación anterior antes de mostrar el contenido que eligió la auditora. */
  function seleccionarContenido(tipo: 'propuestas' | 'debates', item: Contenido) {
    establecerComentarios([]);
    establecerSeleccion({ tipo, item });
  }

  if (rol && rol !== 'AUDITOR') {
    return (
      <main className="auditoria-login">
        <a className="marca marca-logo" href="/" aria-label="AlmaVota - Inicio">
          <img src={logo} alt="AlmaVota: Tu voz, tu ciudad, nuestro futuro" />
          <span className="marca-nombre">AlmaVota</span>
        </a>
        <p className="mensaje error" role="alert">403 · Esta cuenta no tiene permisos para el portal auditor.</p>
        <p>Tu sesión sigue activa. Continuá en el portal correspondiente a tu rol.</p>
        <a className="boton" href={urlPortal(rol, localStorage.getItem('almavota_token') ?? '')}>
          Ir al portal {rol === 'CIUDADANO' ? 'ciudadano' : 'administrativo'}
        </a>
        <TemporizadorSesion activo />
      </main>
    );
  }

  if (rol !== 'AUDITOR') {
    return (
      <main className="auditoria-login">
        <a className="marca marca-logo" href="/" aria-label="AlmaVota - Inicio">
          <img src={logo} alt="AlmaVota: Tu voz, tu ciudad, nuestro futuro" />
          <span className="marca-nombre">AlmaVota</span>
        </a>
        <p className="eyebrow">Transparencia del proceso</p>
        <h1>Acceso para auditoría</h1>
        <p>Ingresá con tu cuenta de auditor para consultar los registros de propuestas y debates.</p>
        {error && <p className="mensaje error" role="alert">{error}</p>}
        <LoginAuditor onLoginSuccess={ingresar} />
      </main>
    );
  }

  return (
    <div className="sitio-auditoria">
      <header className="barra">
        <a className="marca marca-logo" href="/" aria-label="AlmaVota - Inicio">
          <img src={logo} alt="AlmaVota: Tu voz, tu ciudad, nuestro futuro" />
          <span className="marca-nombre">AlmaVota</span>
        </a>
        <button className="boton secundario" onClick={cerrarSesion}>Cerrar sesión</button>
      </header>
      <main className="contenido">
        <p className="eyebrow">Panel de auditoría</p>
        <h1>Resultados y trazabilidad</h1>
        <p className="bajada">Consultá registros de voto verificables y reportes descargables, sin métricas estimadas.</p>
        {error && <p className="mensaje error" role="alert">{error}</p>}
        {cargando && <p role="status">Cargando consultas…</p>}
        <section className="stats-auditoria" aria-label="Resumen de consultas">
          <article className="stat-auditoria stat-propuestas">
            <span className="stat-auditoria-icono"><Icono nombre="documento" /></span>
            <div><span className="stat-auditoria-etiqueta">Propuestas</span><strong>{propuestas.length}</strong></div>
          </article>
          <article className="stat-auditoria stat-activas">
            <span className="stat-auditoria-icono"><Icono nombre="actividad" /></span>
            <div><span className="stat-auditoria-etiqueta">En progreso</span><strong>{propuestas.filter((item) => item.estado === 'EN_PROGRESO').length}</strong></div>
          </article>
          <article className="stat-auditoria stat-debates">
            <span className="stat-auditoria-icono"><Icono nombre="comentario" /></span>
            <div><span className="stat-auditoria-etiqueta">Debates</span><strong>{debates.length}</strong></div>
          </article>
          <article className="stat-auditoria">
            <div><span className="stat-auditoria-etiqueta">Pendientes de verificación</span><strong>{verificaciones?.pendientes ?? '—'}</strong></div>
          </article>
          <article className="stat-auditoria">
            <div><span className="stat-auditoria-etiqueta">Ciudadanos verificados</span><strong>{verificaciones?.verificados ?? '—'}</strong></div>
          </article>
          <article className="stat-auditoria">
            <div><span className="stat-auditoria-etiqueta">Solicitudes rechazadas</span><strong>{verificaciones?.rechazados ?? '—'}</strong></div>
          </article>
        </section>
        <section className="listados" aria-label="Consultas auditables">
          <div className="filtros-propuestas-auditoria">
            <label htmlFor="buscar-propuestas-auditoria">Buscar propuestas por nombre o título
              <input id="buscar-propuestas-auditoria" type="search" value={busquedaPropuestas} onChange={(evento) => establecerBusquedaPropuestas(evento.target.value)} placeholder="Escribí un título…" />
            </label>
            <label htmlFor="filtro-estado-auditoria">Estado de propuesta
              <select id="filtro-estado-auditoria" value={estadoPropuesta} onChange={(evento) => establecerEstadoPropuesta(evento.target.value)}>
                {ESTADOS_PROPUESTA.map((opcion) => <option key={opcion.valor} value={opcion.valor}>{opcion.etiqueta}</option>)}
              </select>
            </label>
            <label htmlFor="filtro-categoria-auditoria">Categoría
              <select id="filtro-categoria-auditoria" value={categoria} onChange={(evento) => establecerCategoria(evento.target.value)}>
                {CATEGORIAS_PROPUESTA.map((opcion) => <option key={opcion.valor} value={opcion.valor}>{opcion.etiqueta}</option>)}
              </select>
            </label>
          </div>
          <ListaAuditoria
            titulo="Propuestas"
            tipo="propuestas"
            elementos={propuestas.filter((propuesta) =>
              (categoria === 'TODAS' || propuesta.categoria === categoria)
                && (estadoPropuesta === 'TODOS' || propuesta.estado === estadoPropuesta)
                && propuesta.titulo.toLocaleLowerCase().includes(busquedaPropuestas.trim().toLocaleLowerCase()))}
            mensajeVacio={propuestas.length ? 'No hay propuestas que coincidan con la búsqueda y los filtros.' : undefined}
            alSeleccionar={(item) => seleccionarContenido('propuestas', item)}
          />
          <ListaAuditoria
            titulo="Debates"
            tipo="debates"
            elementos={debates}
            alSeleccionar={(item) => seleccionarContenido('debates', item)}
          />
        </section>
      </main>

      {seleccion && (
        <div className="fondo-modal" onMouseDown={(evento) => {
          if (evento.target === evento.currentTarget) establecerSeleccion(null);
        }}>
          <section className="modal-auditoria" role="dialog" aria-modal="true" aria-labelledby="titulo-modal-auditoria">
            <header className="cabecera-modal">
              <div>
                <div className="etiquetas-iniciativa">
                  <span className={`etiqueta-tipo tipo-${seleccion.tipo === 'propuestas' ? 'propuesta' : 'debate'}`}>
                    {seleccion.tipo === 'propuestas' ? 'Propuesta' : 'Debate'}
                  </span>
                  {seleccion.tipo === 'propuestas' && seleccion.item.categoria && (
                    <span className={`etiqueta-categoria categoria-${claseCategoria(seleccion.item.categoria)}`}>
                      {etiquetaCategoria(seleccion.item.categoria)}
                    </span>
                  )}
                  <span className={`estado estado-${normalizarEstado(seleccion.item.estado)}`}>
                    {etiquetaEstado(seleccion.item.estado)}
                  </span>
                </div>
                <h2 id="titulo-modal-auditoria">{seleccion.item.titulo}</h2>
              </div>
              <button className="boton-icono" type="button" aria-label="Cerrar detalle" onClick={() => establecerSeleccion(null)}>
                <Icono nombre="cerrar" />
              </button>
            </header>
            <p className="descripcion-modal">{seleccion.item.descripcion}</p>
            {(
              <>
                <p>Creada: {formatearFecha(seleccion.item.creadoEn ?? seleccion.item.fechaCreacion)}</p>
                <p>Creado por: {seleccion.item.creadoPor ?? 'Sin registro de autor'}</p>
                {seleccion.item.actualizadoEn && (
                  <p>Última actualización: {formatearFecha(seleccion.item.actualizadoEn)} · {seleccion.item.actualizadoPor ?? 'Sin responsable'}</p>
                )}
                <HistorialPropuesta key={`${seleccion.tipo}-${idDeContenido(seleccion.tipo, seleccion.item)}`} tipo={seleccion.tipo} id={idDeContenido(seleccion.tipo, seleccion.item)} />
              </>
            )}
            {!!seleccion.item.imagenes?.length && (
              <div className="galeria-modal">
                {seleccion.item.imagenes.map((imagen) => (
                  <img key={imagen} src={new URL(imagen, `${URL_API}/`).toString()} alt={`Imagen de ${seleccion.item.titulo}`} />
                ))}
              </div>
            )}
            <ResultadoAuditoria
              key={`${seleccion.tipo}-${idDeContenido(seleccion.tipo, seleccion.item)}`}
              tipo={seleccion.tipo}
              id={idDeContenido(seleccion.tipo, seleccion.item)}
              titulo={seleccion.item.titulo}
            />
            <section className="conversacion-publica" aria-labelledby="titulo-conversacion">
              <h3 id="titulo-conversacion">Conversación pública ({comentarios.length})</h3>
              {comentarios.map((comentario) => (
                <article className="comentario-publico" key={comentario.idComentario}>
                  <div><strong>{comentario.nombreAutor}</strong><time>{new Date(comentario.fecha).toLocaleString()}</time></div>
                  <p>{comentario.contenido}</p>
                </article>
              ))}
              {!comentarios.length && <p>No hay comentarios publicados.</p>}
            </section>
          </section>
        </div>
      )}
      <TemporizadorSesion activo={Boolean(rol)} />
    </div>
  );
}

/** Presenta una lista accesible de iniciativas y abre el informe seleccionado. */
function ListaAuditoria({
  titulo,
  tipo,
  elementos,
  mensajeVacio,
  alSeleccionar,
}: {
  titulo: string;
  tipo: 'propuestas' | 'debates';
  elementos: Contenido[];
  mensajeVacio?: string;
  alSeleccionar: (item: Contenido) => void;
}) {
  return (
    <section className={`panel panel-${tipo}-auditoria`}>
      <h2><Icono nombre={tipo === 'propuestas' ? 'crear' : 'comentario'} /> {titulo}</h2>
      {elementos.map((item) => (
        <button className="fila" key={idDeContenido(tipo, item)} onClick={() => alSeleccionar(item)}>
            <span className="contenido-fila">
              <span className={`etiqueta-tipo tipo-${tipo === 'propuestas' ? 'propuesta' : 'debate'}`}>{tipo === 'propuestas' ? 'Propuesta' : 'Debate'}</span>
              <strong>{item.titulo}</strong>
              {tipo === 'propuestas' && item.categoria && <small className={`etiqueta-categoria categoria-${claseCategoria(item.categoria)}`}>{etiquetaCategoria(item.categoria)}</small>}
            </span>
          <small className={`estado estado-${normalizarEstado(item.estado)}`}>
              {etiquetaEstado(item.estado)}
          </small>
        </button>
      ))}
      {!elementos.length && <p>{mensajeVacio ?? `No hay ${tipo === 'propuestas' ? 'propuestas' : 'debates'} disponibles.`}</p>}
    </section>
  );
}

/** Obtiene la clave numérica según el tipo de consulta guardado por la API. */
function idDeContenido(tipo: 'propuestas' | 'debates', contenido: Contenido): number {
  return Number(tipo === 'propuestas'
    ? contenido.idPropuesta ?? contenido.id_propuesta
    : contenido.idDebate);
}

/** Asigna una clase de estilo a cada estado recibido del servidor. */
function normalizarEstado(estado?: string): string {
  return (estado ?? 'EN_PROGRESO').toLowerCase().replaceAll('_', '-');
}

function etiquetaEstado(estado?: string): string {
  if (estado === 'PENDIENTE') return 'Pendiente';
  if (estado === 'TERMINADO') return 'Terminado';
  return 'En progreso';
}

/** Convierte los valores de categoría del servidor en etiquetas para el listado de auditoría. */
function etiquetaCategoria(categoria: string): string {
  return CATEGORIAS_PROPUESTA.find((opcion) => opcion.valor === categoria)?.etiqueta ?? categoria;
}

function formatearFecha(fecha?: string): string {
  if (!fecha) return '—';
  const valor = new Date(fecha);
  return Number.isNaN(valor.getTime()) ? '—' : valor.toLocaleString();
}
