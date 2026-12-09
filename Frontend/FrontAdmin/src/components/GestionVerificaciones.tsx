import { useCallback, useEffect, useState, type FormEvent } from 'react';
import type { EstadoVerificacion, Ciudadano } from '../tipos';
import { api } from '../servicios/api';

type Filtro = EstadoVerificacion | 'TODAS';
type RegistroHistorial = {
  estadoAnterior: EstadoVerificacion;
  estadoNuevo: EstadoVerificacion;
  administrador: string;
  fechaResolucion: string;
  motivo?: string;
};

export default function GestionVerificaciones({ alCambiar }: { alCambiar: () => void }) {
  const [filtro, establecerFiltro] = useState<Filtro>('PENDIENTE');
  const [solicitudes, establecerSolicitudes] = useState<Ciudadano[]>([]);
  const [cargando, establecerCargando] = useState(true);
  const [error, establecerError] = useState('');
  const [resolviendo, establecerResolviendo] = useState<number | null>(null);
  const [rechazando, establecerRechazando] = useState<Ciudadano | null>(null);
  const [motivoRechazo, establecerMotivoRechazo] = useState('');
  const [historialId, establecerHistorialId] = useState<number | null>(null);
  const [historial, establecerHistorial] = useState<RegistroHistorial[]>([]);

  const cargarSolicitudes = useCallback(async () => {
    try {
      establecerSolicitudes(await api.solicitudesVerificacion(filtro === 'TODAS' ? undefined : filtro));
      establecerError('');
    } catch (fallo) {
      establecerError(fallo instanceof Error ? fallo.message : 'No se pudieron cargar las solicitudes.');
    } finally {
      establecerCargando(false);
    }
  }, [filtro]);

  useEffect(() => {
    let vigente = true;
    api.solicitudesVerificacion(filtro === 'TODAS' ? undefined : filtro)
      .then((datos) => {
        if (!vigente) return;
        establecerSolicitudes(datos);
        establecerError('');
      })
      .catch((fallo) => {
        if (vigente) establecerError(fallo instanceof Error ? fallo.message : 'No se pudieron cargar las solicitudes.');
      })
      .finally(() => {
        if (vigente) establecerCargando(false);
      });
    return () => {
      vigente = false;
    };
  }, [filtro]);

  async function resolver(ciudadano: Ciudadano, estado: 'VERIFICADO' | 'RECHAZADO', motivo = '') {
    const id = ciudadano.idUsuario ?? ciudadano.id_usuario;
    if (!id) return;
    establecerResolviendo(id);
    establecerError('');
    try {
      await api.resolverVerificacion(id, estado, motivo);
      establecerRechazando(null);
      establecerMotivoRechazo('');
      if (historialId === id) establecerHistorial(await api.historialVerificacion(id));
      await cargarSolicitudes();
      alCambiar();
    } catch (fallo) {
      establecerError(fallo instanceof Error ? fallo.message : 'No se pudo resolver la solicitud.');
      establecerRechazando(null);
      await cargarSolicitudes();
    } finally {
      establecerResolviendo(null);
    }
  }

  function aprobar(ciudadano: Ciudadano) {
    if (!window.confirm(`¿Aprobar a ${ciudadano.nombre}? Podrá participar y votar.`)) return;
    void resolver(ciudadano, 'VERIFICADO');
  }

  function confirmarRechazo(evento: FormEvent) {
    evento.preventDefault();
    const motivo = motivoRechazo.trim();
    if (!rechazando || !motivo) return;
    void resolver(rechazando, 'RECHAZADO', motivo);
  }

  function abrirRechazo(ciudadano: Ciudadano) {
    establecerMotivoRechazo('');
    establecerRechazando(ciudadano);
  }

  async function verHistorial(id: number) {
    if (historialId === id) {
      establecerHistorialId(null);
      return;
    }
    try {
      establecerHistorial(await api.historialVerificacion(id));
      establecerHistorialId(id);
      establecerError('');
    } catch (fallo) {
      establecerError(fallo instanceof Error ? fallo.message : 'No se pudo cargar el historial.');
    }
  }

  return (
    <section className="panel" aria-labelledby="titulo-verificaciones">
      <h2 id="titulo-verificaciones">Verificación de ciudadanos</h2>
      <p className="muted">Revisá manualmente los datos de identidad disponibles. La revisión de AlmaVota no es una certificación oficial.</p>
      <div className="filtros-propuestas-admin">
        <label htmlFor="filtro-estado-verificacion">
          Filtrar por estado
          <select id="filtro-estado-verificacion" value={filtro} onChange={(evento) => {
            establecerCargando(true);
            establecerFiltro(evento.target.value as Filtro);
          }}>
            <option value="TODAS">Todos los estados</option>
            <option value="PENDIENTE">Pendientes</option>
            <option value="VERIFICADO">Verificados</option>
            <option value="RECHAZADO">Rechazados</option>
          </select>
        </label>
      </div>
      {error && <p className="alert error" role="alert">{error}</p>}
      {cargando && <p role="status">Cargando solicitudes…</p>}
      {!cargando && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Ciudadano</th><th>Correo</th><th>DNI</th><th>Estado</th><th>Participaciones</th><th>Registro / resolución</th><th>Motivo</th><th>Acciones</th></tr></thead>
            <tbody>
              {solicitudes.map((ciudadano) => {
                const id = ciudadano.idUsuario ?? ciudadano.id_usuario;
                if (!id) return null;
                const pendiente = ciudadano.estadoVerificacion === 'PENDIENTE';
                return (
                  <tr key={id}>
                    <td>{ciudadano.nombre}</td>
                    <td>{ciudadano.email}</td>
                    <td>{ciudadano.dni ?? '—'}</td>
                    <td>{ciudadano.estadoVerificacion ?? 'PENDIENTE'}</td>
                    <td>{ciudadano.participacionesRegistradas ?? 0}</td>
                    <td>
                      <time>{formatearFecha(ciudadano.fechaRegistro)}</time>
                      {ciudadano.fechaResolucion && <><br /><time>{formatearFecha(ciudadano.fechaResolucion)}</time></>}
                    </td>
                    <td>{ciudadano.motivoRechazo ?? '—'}</td>
                    <td className="acciones-tabla">
                      {pendiente && (
                        <>
                          <button className="button small aprobar" type="button" disabled={resolviendo === id} onClick={() => aprobar(ciudadano)}>
                            Aprobar
                          </button>
                          <button className="button small rechazar" type="button" disabled={resolviendo === id} onClick={() => abrirRechazo(ciudadano)}>
                            Rechazar
                          </button>
                        </>
                      )}
                      <button className="button small secondary" type="button" onClick={() => void verHistorial(id)}>Ver historial</button>
                    </td>
                  </tr>
                );
              })}
              {!solicitudes.length && <tr><td colSpan={8}>No hay solicitudes para este estado.</td></tr>}
            </tbody>
          </table>
        </div>
      )}
      {rechazando && (
        <section className="modal-admin-fondo" role="presentation" onMouseDown={(evento) => {
          if (evento.target === evento.currentTarget) establecerRechazando(null);
        }}>
          <form className="modal-admin" role="dialog" aria-modal="true" aria-labelledby="titulo-rechazo" onSubmit={confirmarRechazo}>
            <h2 id="titulo-rechazo">Rechazar solicitud</h2>
            <p>Vas a rechazar la solicitud de <strong>{rechazando.nombre}</strong>. El motivo quedará registrado en el historial.</p>
            <label htmlFor="motivo-rechazo">Motivo del rechazo</label>
            <textarea id="motivo-rechazo" value={motivoRechazo} maxLength={500} rows={4} required autoFocus onChange={(evento) => establecerMotivoRechazo(evento.target.value)} />
            <div className="actions">
              <button className="button rechazar" type="submit" disabled={!motivoRechazo.trim() || resolviendo !== null}>Confirmar rechazo</button>
              <button className="button secondary" type="button" onClick={() => establecerRechazando(null)}>Cancelar</button>
            </div>
          </form>
        </section>
      )}
      {historialId !== null && (
        <section aria-label="Historial de verificación">
          <h3>Historial de verificación</h3>
          {historial.map((registro, indice) => (
            <p key={`${registro.fechaResolucion}-${indice}`}>
              {registro.estadoAnterior} → {registro.estadoNuevo} · {registro.administrador} · {formatearFecha(registro.fechaResolucion)}
              {registro.motivo ? ` · ${registro.motivo}` : ''}
            </p>
          ))}
          {!historial.length && <p>No hay resoluciones registradas.</p>}
        </section>
      )}
    </section>
  );
}

function formatearFecha(fecha?: string): string {
  if (!fecha) return '—';
  const valor = new Date(fecha);
  return Number.isNaN(valor.getTime()) ? '—' : valor.toLocaleString();
}
