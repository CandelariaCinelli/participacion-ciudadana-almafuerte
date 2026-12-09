export type Rol = 'CIUDADANO' | 'ADMINISTRADOR' | 'AUDITOR';
export type EstadoPropuesta = 'PENDIENTE' | 'EN_PROGRESO' | 'TERMINADO';
export type TipoVoto = 'A_FAVOR' | 'EN_CONTRA';
export type EstadoVerificacion = 'PENDIENTE' | 'VERIFICADO' | 'RECHAZADO';

export interface Ciudadano {
  id_usuario?: number;
  idUsuario?: number;
  nombre: string;
  email: string;
  dni?: string;
  rol?: Rol;
  estadoVerificacion?: EstadoVerificacion;
  estado?: EstadoVerificacion;
  fechaRegistro?: string;
  fechaResolucion?: string;
  motivoRechazo?: string | null;
  resueltoPor?: string | null;
  participacionesRegistradas?: number;
}

export interface CuentaAdministrativa {
  idUsuario?: number;
  nombre: string;
  email: string;
  rol?: 'ADMINISTRADOR' | 'AUDITOR';
  password?: string;
}

export interface Propuesta {
  idPropuesta?: number;
  id_propuesta?: number;
  titulo: string;
  descripcion: string;
  fechaCreacion?: string;
  estado?: EstadoPropuesta;
  categoria?: string;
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

export interface Debate {
  idDebate: number;
  titulo: string;
  descripcion: string;
  fechaCreacion?: string;
  estado?: EstadoPropuesta;
  imagenes?: string[];
  creadoEn?: string;
  creadoPor?: string;
  actualizadoEn?: string;
  actualizadoPor?: string;
  tieneVotos?: boolean;
}

export interface SolicitudVoto {
  idUsuario?: number;
  idCiudadano?: number;
  idPropuesta?: number;
  idDebate?: number;
  voto: TipoVoto;
}

export interface ResultadoVoto {
  mensaje: string;
}

export interface ResultadoConsulta {
  idContenido: number;
  titulo: string;
  totalVotos: number;
  resultados: {
    voto: TipoVoto;
    cantidadVotos: number;
    porcentaje: number;
  }[];
}

export interface ComentarioPublico {
  idComentario: number;
  contenido: string;
  nombreAutor: string;
  fecha: string;
}

export interface Metricas {
  totalPropuestas: number;
  totalDebates: number;
  totalVotos: number;
  propuestasActivas: number;
}

export interface CambioPropuesta {
  fechaHora: string;
  responsable: string;
  accion: string;
  cambiosJson: string;
}
