import { URL_API } from '../configuracion';
import type { AdjuntoPropuesta, Ciudadano, ComentarioPublico, CuentaAdministrativa, Debate, EstadoVerificacion, Propuesta, ResultadoConsulta, ResultadoVoto, SolicitudVoto } from '../tipos';
import { finalizarSesionExpirada, registrarInicioSesion } from '../autenticacion';



/** Traduce fallos HTTP a mensajes útiles sin exponer excepciones ni detalles internos del servidor. */
function mensajeHttp(estado: number, ruta = ''): string {
  if (estado === 400 || estado === 413) return 'Revisá los datos, el formato y el tamaño de las imágenes o archivos adjuntos.';
  if (estado === 401) {
    if (ruta.startsWith('/auth/login')) return 'El correo electrónico o la contraseña son incorrectos.';
    return 'Tu sesión expiró. Iniciá sesión nuevamente para continuar.';
  }
  if (estado === 403) return 'Tu cuenta no tiene permiso para realizar esta acción.';
  if (estado === 429) return 'Hiciste demasiados intentos. Esperá unos minutos antes de volver a intentarlo.';
  if (estado === 404) return 'El registro solicitado ya no está disponible.';
  if (estado === 409 && ruta.includes('/resolver')) return 'La solicitud ya fue resuelta. Actualizamos la lista.';
  if (estado === 409 && ruta.startsWith('/debates/eliminar/')) return 'No se puede eliminar el debate porque ya recibió votos. Los registros de participación deben conservarse.';
  if (estado === 409 && ruta.startsWith('/debates/editar/')) return 'El debate ya recibió votos y su contenido no se puede modificar. Podés cambiar su estado.';
  if (estado === 409 && ruta.includes('/eliminar/')) return 'No se puede eliminar: el registro tiene votos u otros datos asociados que deben conservarse.';
  if (estado === 409 && ruta.includes('/editar/')) return 'La propuesta ya recibió votos y no se puede modificar.';
  if (estado === 409) return 'Ya existe un registro con esos datos.';
  return 'No se pudo completar la operación. Intentá nuevamente más tarde.';
}

/** El backend publica el estado de verificación como `estado`; la interfaz lo consume como `estadoVerificacion`. */
function normalizarCiudadano(ciudadano: Ciudadano): Ciudadano {
  const estado = ciudadano.estadoVerificacion ?? ciudadano.estado;
  return { ...ciudadano, estadoVerificacion: estado };
}

/** Ejecuta peticiones al backend y normaliza errores y formatos de respuesta. */
async function solicitar<T>(ruta: string, opciones: RequestInit = {}): Promise<T> {
  const token = localStorage.getItem('almavota_token');
  let respuesta: Response;
  try {
    respuesta = await fetch(`${URL_API}${ruta}`, {
      ...opciones,
      headers: {
        ...(opciones.body && !(opciones.body instanceof FormData) ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...opciones.headers,
      },
    });
  } catch {
    throw new Error('No pudimos conectar con el servidor. Intentá nuevamente en unos momentos.');
  }

  if (!respuesta.ok) {
    if (respuesta.status === 401 && token && !ruta.startsWith('/auth/login')) finalizarSesionExpirada();
    throw new Error(mensajeHttp(respuesta.status, ruta));
  }
  if (respuesta.status === 204) return undefined as T;
  const tipoContenido = respuesta.headers.get('content-type') ?? '';
  return tipoContenido.includes('application/json') ? await respuesta.json() as T : await respuesta.text() as T;
}

export const api = {
  // --- PROPUESTAS ---
  propuestas: () => solicitar<Propuesta[]>('/propuestas/traer'),

  crearPropuesta: (propuesta: Partial<Propuesta>, adjuntos: File[] = []) => {
    if (adjuntos.length > 0) {
      const datos = new FormData();
      datos.append('propuesta', new Blob([JSON.stringify(propuesta)], { type: 'application/json' }));
      adjuntos.forEach((archivo) => datos.append('adjuntos', archivo));
      return solicitar<Propuesta | string>('/propuestas/crear', { method: 'POST', body: datos });
    }
    return solicitar<Propuesta | string>('/propuestas/crear', {
      method: 'POST',
      body: JSON.stringify(propuesta),
    });
  },

  actualizarPropuesta: (id: number, propuesta: Partial<Propuesta>, adjuntos: File[] = []) => {
    if (adjuntos.length > 0) {
      const datos = new FormData();
      datos.append('propuesta', new Blob([JSON.stringify(propuesta)], { type: 'application/json' }));
      adjuntos.forEach((archivo) => datos.append('adjuntos', archivo));
      return solicitar<string>(`/propuestas/editar/${id}`, { method: 'PUT', body: datos });
    }
    return solicitar<string>(`/propuestas/editar/${id}`, {
      method: 'PUT',
      body: JSON.stringify(propuesta),
    });
  },

  eliminarPropuesta: (id: number) =>
    solicitar<string>(`/propuestas/eliminar/${id}`, {
      method: 'DELETE',
    }),

  // --- DEBATES ---
  debates: () => solicitar<Debate[]>('/debates/traer'),
  crearDebate: (debate: Pick<Debate, 'titulo' | 'descripcion' | 'estado' | 'imagenes'>) =>
    solicitar<string>('/debates/crear', { method: 'POST', body: JSON.stringify(debate) }),
  actualizarDebate: (id: number, debate: Partial<Debate>) =>
    solicitar<string>(`/debates/editar/${id}`, { method: 'PUT', body: JSON.stringify(debate) }),
  eliminarDebate: (id: number) =>
    solicitar<string>(`/debates/eliminar/${id}`, { method: 'DELETE' }),
  cargarImagenes: (archivos: File[]) => {
    const datos = new FormData();
    archivos.forEach((archivo) => datos.append('imagenes', archivo));
    return solicitar<string[]>('/imagenes', { method: 'POST', body: datos });
  },
  comentarios: (tipo: 'PROPUESTA' | 'DEBATE', id: number) =>
    solicitar<ComentarioPublico[]>(`/comentarios/contenido?tipo=${tipo}&id=${id}`),
  urlAdjunto: (adjunto: AdjuntoPropuesta) =>
    new URL(adjunto.urlDescarga, `${URL_API}/`).toString(),
  eliminarComentario: (id: number) =>
    solicitar<string>(`/comentarios/eliminar/${id}`, { method: 'DELETE' }),

  // --- CIUDADANOS ---
  ciudadanos: async () => (await solicitar<Ciudadano[]>('/ciudadanos/traer')).map(normalizarCiudadano),
  solicitudesVerificacion: async (estado?: EstadoVerificacion) =>
    (await solicitar<Ciudadano[]>(`/ciudadanos/verificaciones${estado ? `?estado=${estado}` : ''}`)).map(normalizarCiudadano),
  resolverVerificacion: async (id: number, estado: 'VERIFICADO' | 'RECHAZADO', motivo?: string) =>
    normalizarCiudadano(await solicitar<Ciudadano>(`/ciudadanos/verificaciones/${id}/resolver`, {
      method: 'PUT',
      body: JSON.stringify({ estado, motivo }),
    })),
  historialVerificacion: (id: number) =>
    solicitar<Array<{ estadoAnterior: EstadoVerificacion; estadoNuevo: EstadoVerificacion; administrador: string; fechaResolucion: string; motivo?: string }>>(
      `/ciudadanos/verificaciones/${id}/historial`,
    ),
  actualizarCiudadano: (id: number, ciudadano: Partial<Ciudadano>) =>
    solicitar<string>(`/ciudadanos/editar/${id}`, { method: 'PUT', body: JSON.stringify(ciudadano) }),
  eliminarCiudadano: (id: number) => solicitar<string>(`/ciudadanos/eliminar/${id}`, { method: 'DELETE' }),

  // --- CUENTAS DE ADMINISTRACIÓN Y AUDITORÍA ---
  administradores: () => solicitar<CuentaAdministrativa[]>('/administradores/traer'),
  crearAdministrador: (cuenta: CuentaAdministrativa) =>
    solicitar<string>('/administradores/crear', { method: 'POST', body: JSON.stringify(cuenta) }),
  actualizarAdministrador: (id: number, cuenta: Partial<CuentaAdministrativa>) =>
    solicitar<string>(`/administradores/editar/${id}`, { method: 'PUT', body: JSON.stringify(cuenta) }),
  eliminarAdministrador: (id: number) =>
    solicitar<string>(`/administradores/eliminar/${id}`, { method: 'DELETE' }),
  auditores: () => solicitar<CuentaAdministrativa[]>('/auditores/traer'),
  crearAuditor: (cuenta: CuentaAdministrativa) =>
    solicitar<string>('/auditores/crear', { method: 'POST', body: JSON.stringify(cuenta) }),
  actualizarAuditor: (id: number, cuenta: Partial<CuentaAdministrativa>) =>
    solicitar<string>(`/auditores/editar/${id}`, { method: 'PUT', body: JSON.stringify(cuenta) }),
  eliminarAuditor: (id: number) =>
    solicitar<string>(`/auditores/eliminar/${id}`, { method: 'DELETE' }),

  // --- VOTACIÓN Y AUDITORÍA ---
  votarPropuesta: (voto: SolicitudVoto) =>
    solicitar<ResultadoVoto>('/votos/propuesta', { method: 'POST', body: JSON.stringify(voto) }),
  votarDebate: (voto: SolicitudVoto) =>
    solicitar<ResultadoVoto>('/votos/debate', { method: 'POST', body: JSON.stringify(voto) }),
  historialPropuesta: (id: number) =>
    solicitar<Array<{ fechaHora: string; responsable: string; accion: string; cambiosJson: string }>>(
      `/propuestas/${id}/historial`,
    ),
  historialDebate: (id: number) =>
    solicitar<Array<{ fechaHora: string; responsable: string; accion: string; cambiosJson: string }>>(
      `/debates/${id}/historial`,
    ),
  resultadoPropuesta: (id: number) => solicitar<ResultadoConsulta>(`/resultados/propuestas/${id}`),
  resultadoContenido: (tipo: 'PROPUESTA' | 'DEBATE', id: number, signal?: AbortSignal) =>
    solicitar<ResultadoConsulta>(`/resultados/${tipo === 'PROPUESTA' ? 'propuestas' : 'debates'}/${id}`, { signal }),
};

export async function iniciarSesion(email: string, password: string): Promise<string> {
  const respuesta = await solicitar<{ token: string }>('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  });
  localStorage.setItem('almavota_token', respuesta.token);
  registrarInicioSesion();
  return respuesta.token;
}
