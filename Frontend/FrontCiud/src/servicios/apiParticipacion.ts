import { URL_API } from '../configuracion';
/** Centraliza las peticiones ciudadanas y presenta errores claros, sin exponer detalles internos de la API. */
import { finalizarSesionExpirada } from './sesion';

export type TipoContenido = 'PROPUESTA' | 'DEBATE';

export interface ContenidoParticipativo {
  idPropuesta?: number;
  id_propuesta?: number;
  idDebate?: number;
  titulo: string;
  descripcion: string;
  categoria?: string;
  estado?: string;
  fechaCreacion?: string;
  imagenes?: string[];
  adjuntos?: AdjuntoPropuesta[];
  creadoEn?: string;
  creadoPor?: string;
  actualizadoEn?: string;
  actualizadoPor?: string;
  tieneVotos?: boolean;
}

export interface AdjuntoPropuesta {
  idAdjunto: number;
  nombreArchivo: string;
  tipoMime: string;
  tamanoBytes: number;
  urlDescarga: string;
}

export interface ComentarioPublico {
  idComentario: number;
  contenido: string;
  nombreAutor: string;
  fecha: string;
}

export interface RespuestaVoto {
  mensaje: string;
}

export interface EstadoVerificacionCiudadano {
  estadoVerificacion: 'PENDIENTE' | 'VERIFICADO' | 'RECHAZADO';
  fechaRegistro: string;
  fechaResolucion?: string;
  motivoRechazo?: string | null;
}

export interface ParticipacionCiudadana {
  tipoContenido: TipoContenido;
  idContenido: number;
  titulo: string;
  categoria?: string | null;
  fechaParticipacion: string;
  estado: string;
}

export interface CambioPropuesta {
  fechaHora: string;
  responsable: string;
  accion: string;
  cambiosJson: string;
}

export interface ResultadoVotacion {
  idContenido: number;
  tipoContenido: TipoContenido;
  titulo: string;
  totalVotos: number;
  resultados: { voto: 'A_FAVOR' | 'EN_CONTRA'; cantidadVotos: number; porcentaje: number }[];
}



/** Traduce los estados habituales del servidor a mensajes comprensibles para la persona usuaria. */
function mensajeHttp(estado: number, ruta: string): string {
  if (estado === 400 || estado === 413) return 'Revisá los datos, el formato y el tamaño de las imágenes o archivos adjuntos e intentá nuevamente.';
  if (estado === 401) return 'Tu sesión expiró. Iniciá sesión nuevamente para continuar.';
  if (estado === 429) return 'Hiciste demasiados intentos. Esperá unos minutos antes de volver a intentarlo.';
  if (ruta.startsWith('/votos/') && estado === 403) {
    return 'Solo las cuentas ciudadanas verificadas pueden participar en una votación.';
  }
  if (ruta.startsWith('/votos/') && estado === 409) {
    return ruta.endsWith('/propuesta') ? 'Ya votaste esta propuesta.' : 'Ya votaste este debate.';
  }
  if (estado === 403) return 'Tu cuenta no tiene permisos para realizar esta acción. Verificá que hayas ingresado como ciudadano.';
  if (estado === 404) return 'El contenido ya no está disponible.';
  if (estado === 409) return 'La iniciativa ya no acepta esta operación.';
  if (estado === 423) return 'La votación está cerrada para esta propuesta o debate.';
  return 'No pudimos completar la operación. Intentá nuevamente más tarde.';
}

/** Ejecuta una petición autenticada cuando corresponde y normaliza los errores de conexión/API. */
async function solicitar<T>(ruta: string, opciones: RequestInit = {}, requiereSesion = false): Promise<T> {
  const token = localStorage.getItem('almavota_token');
  if (requiereSesion && !token) throw new Error('Iniciá sesión para realizar esta acción.');

  let respuesta: Response;
  try {
    respuesta = await fetch(`${URL_API}${ruta}`, {
      ...opciones,
      headers: {
        ...(opciones.body instanceof FormData ? {} : opciones.body ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...opciones.headers,
      },
    });
  } catch {
    throw new Error('No pudimos conectar con el servidor. Intentá nuevamente en unos momentos.');
  }
  if (!respuesta.ok) {
    if (respuesta.status === 401 && token) finalizarSesionExpirada();
    throw new Error(mensajeHttp(respuesta.status, ruta));
  }
  if (respuesta.status === 204) return undefined as T;
  const tipo = respuesta.headers.get('content-type') ?? '';
  return tipo.includes('application/json')
    ? await respuesta.json() as T
    : await respuesta.text() as T;
}

/** Recupera las listas públicas que alimentan las tarjetas de propuestas y debates. */
export async function cargarContenidos(): Promise<{ propuestas: ContenidoParticipativo[]; debates: ContenidoParticipativo[] }> {
  const [propuestas, debates] = await Promise.all([
    solicitar<ContenidoParticipativo[]>('/propuestas/traer'),
    solicitar<ContenidoParticipativo[]>('/debates/traer'),
  ]);
  return { propuestas, debates };
}

/** Carga imágenes seleccionadas y devuelve las rutas que se guardan con la iniciativa. */
export function cargarImagenes(archivos: File[]): Promise<string[]> {
  if (archivos.length === 0) return Promise.resolve([]);
  const datos = new FormData();
  archivos.forEach((archivo) => datos.append('imagenes', archivo));
  return solicitar<string[]>('/imagenes', { method: 'POST', body: datos }, true);
}

/** Envía la propuesta con las rutas ya cargadas y deja al servidor asignar su estado inicial. */
export function crearPropuesta(datos: {
  titulo: string;
  descripcion: string;
  categoria: string;
  imagenes: string[];
}, adjuntos: File[] = []): Promise<string> {
  if (adjuntos.length > 0) {
    const formulario = new FormData();
    formulario.append('propuesta', new Blob([JSON.stringify(datos)], { type: 'application/json' }));
    adjuntos.forEach((archivo) => formulario.append('adjuntos', archivo));
    return solicitar('/propuestas/crear', { method: 'POST', body: formulario }, true);
  }
  return solicitar('/propuestas/crear', {
    method: 'POST',
    body: JSON.stringify(datos),
  }, true);
}

/** Envía el debate con estado inicial activo y las imágenes que eligió la persona. */
export function crearDebate(datos: {
  titulo: string;
  descripcion: string;
  estado: string;
  imagenes: string[];
}): Promise<string> {
  return solicitar('/debates/crear', {
    method: 'POST',
    body: JSON.stringify(datos),
  }, true);
}

/** Convierte las rutas devueltas por la API en URL absolutas que pueden mostrarse en una tarjeta. */
export function urlImagen(ruta: string): string {
  return new URL(ruta, `${URL_API}/`).toString();
}

/** Convierte la ruta de descarga segura del backend en una URL para el enlace del adjunto. */
export function urlAdjunto(ruta: string): string {
  return new URL(ruta, `${URL_API}/`).toString();
}

/** Obtiene comentarios públicos y los ordena como los entrega el servidor, del más reciente al más antiguo. */
export function cargarComentarios(tipo: TipoContenido, id: number): Promise<ComentarioPublico[]> {
  return solicitar<ComentarioPublico[]>(`/comentarios/contenido?tipo=${tipo}&id=${id}`);
}

/** Publica un comentario asociado al contenido y al ciudadano autenticado. */
export function publicarComentario(tipo: TipoContenido, id: number, contenido: string): Promise<string> {
  return solicitar('/comentarios/contenido', {
    method: 'POST',
    body: JSON.stringify({ tipoContenido: tipo, idContenido: id, contenido }),
  }, true);
}

/** Registra el voto sin devolver la opción ni identificadores que permitan asociarlo con la persona. */
export function emitirVoto(tipo: TipoContenido, id: number, voto: 'A_FAVOR' | 'EN_CONTRA'): Promise<RespuestaVoto> {
  return solicitar(`/votos/${tipo === 'PROPUESTA' ? 'propuesta' : 'debate'}`, {
    method: 'POST',
    body: JSON.stringify({
      ...(tipo === 'PROPUESTA' ? { idPropuesta: id } : { idDebate: id }),
      voto,
    }),
  }, true);
}

export function cargarEstadoVerificacion(): Promise<EstadoVerificacionCiudadano> {
  return solicitar<EstadoVerificacionCiudadano>('/ciudadanos/mia', {}, true);
}

export function cargarMisParticipaciones(): Promise<ParticipacionCiudadana[]> {
  return solicitar<ParticipacionCiudadana[]>('/participaciones/mias', {}, true);
}

export function cargarHistorialPropuesta(id: number): Promise<CambioPropuesta[]> {
  return solicitar<CambioPropuesta[]>(`/propuestas/${id}/historial`);
}

export function cargarHistorialDebate(id: number): Promise<CambioPropuesta[]> {
  return solicitar<CambioPropuesta[]>(`/debates/${id}/historial`);
}

/** Consulta el resumen público de votos, sin recuperar datos de identidad. */
export function cargarResultado(tipo: TipoContenido, id: number, signal?: AbortSignal): Promise<ResultadoVotacion> {
  return solicitar<ResultadoVotacion>(`/resultados/${tipo === 'PROPUESTA' ? 'propuestas' : 'debates'}/${id}`, { signal });
}
