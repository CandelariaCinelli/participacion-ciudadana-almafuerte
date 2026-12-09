import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { api } from '../servicios/api';
import type { CuentaAdministrativa } from '../tipos';
import Icono from './Icono';

type RolCuenta = 'ADMINISTRADOR' | 'AUDITOR';

const formularioVacio = { nombre: '', email: '', password: '' };

/** Crea, edita, elimina y lista las cuentas con permisos de administración o auditoría. */
export function GestionUsuariosAdministrativos() {
  const [administradores, establecerAdministradores] = useState<CuentaAdministrativa[]>([]);
  const [auditores, establecerAuditores] = useState<CuentaAdministrativa[]>([]);
  const [rol, establecerRol] = useState<RolCuenta>('ADMINISTRADOR');
  const [formulario, establecerFormulario] = useState(formularioVacio);
  const [cuentaEnEdicion, establecerCuentaEnEdicion] = useState<{ id: number; rol: RolCuenta } | null>(null);
  const [error, establecerError] = useState('');
  const [mensaje, establecerMensaje] = useState('');
  const [cargando, establecerCargando] = useState(true);

  /** Actualiza ambas listas de cuentas y deja el estado de carga coherente ante errores. */
  const cargarCuentas = async () => {
    try {
      const [listaAdministradores, listaAuditores] = await Promise.all([
        api.administradores(),
        api.auditores(),
      ]);
      establecerAdministradores(listaAdministradores);
      establecerAuditores(listaAuditores);
      establecerError('');
    } catch (e) {
      establecerError(e instanceof Error ? e.message : 'No se pudieron cargar las cuentas.');
    } finally {
      establecerCargando(false);
    }
  };

  useEffect(() => {
    let vigente = true;
    Promise.all([api.administradores(), api.auditores()])
      .then(([listaAdministradores, listaAuditores]) => {
        if (!vigente) return;
        establecerAdministradores(listaAdministradores);
        establecerAuditores(listaAuditores);
        establecerError('');
      })
      .catch((e: Error) => {
        if (vigente) establecerError(e.message);
      })
      .finally(() => {
        if (vigente) establecerCargando(false);
      });
    return () => {
      vigente = false;
    };
  }, []);

  /** Persiste altas o cambios de cuenta y solo envía contraseña cuando se modificó. */
  const guardarCuenta = async (evento: FormEvent) => {
    evento.preventDefault();
    establecerError('');
    establecerMensaje('');
    const datos: CuentaAdministrativa = {
      nombre: formulario.nombre.trim(),
      email: formulario.email.trim(),
      ...(formulario.password ? { password: formulario.password } : {}),
    };

    if (!/^[^@\s]+@[^@\s.]+(\.[^@\s.]+)*\.[^@\s.]{2,}$/.test(datos.email)) {
      establecerError('Ingresá un correo electrónico válido, por ejemplo nombre@dominio.com');
      return;
    }

    try {
      if (cuentaEnEdicion) {
        const actualizar = cuentaEnEdicion.rol === 'ADMINISTRADOR'
          ? api.actualizarAdministrador
          : api.actualizarAuditor;
        await actualizar(cuentaEnEdicion.id, datos);
        establecerMensaje('La cuenta se actualizó correctamente.');
      } else {
        if (!formulario.password) {
          establecerError('La contraseña es obligatoria al crear una cuenta.');
          return;
        }
        const crear = rol === 'ADMINISTRADOR' ? api.crearAdministrador : api.crearAuditor;
        await crear({ ...datos, password: formulario.password });
        establecerMensaje('La cuenta se creó correctamente.');
      }
      establecerFormulario(formularioVacio);
      establecerCuentaEnEdicion(null);
      establecerCargando(true);
      await cargarCuentas();
    } catch (e) {
      establecerError(e instanceof Error ? e.message : 'No se pudo guardar la cuenta.');
    }
  };

  /** Prepara el formulario de edición sin precargar ni exponer la contraseña almacenada. */
  const editarCuenta = (cuenta: CuentaAdministrativa, tipo: RolCuenta) => {
    if (!cuenta.idUsuario) return;
    establecerRol(tipo);
    establecerCuentaEnEdicion({ id: cuenta.idUsuario, rol: tipo });
    establecerFormulario({ nombre: cuenta.nombre, email: cuenta.email, password: '' });
    establecerError('');
    establecerMensaje('');
  };

  /** Solicita confirmación y elimina la cuenta usando la ruta correspondiente a su rol. */
  const eliminarCuenta = async (cuenta: CuentaAdministrativa, tipo: RolCuenta) => {
    if (!cuenta.idUsuario || !window.confirm(`¿Eliminar la cuenta de ${cuenta.nombre}?`)) return;
    establecerError('');
    establecerMensaje('');
    try {
      const eliminar = tipo === 'ADMINISTRADOR' ? api.eliminarAdministrador : api.eliminarAuditor;
      await eliminar(cuenta.idUsuario);
      establecerMensaje('La cuenta se eliminó correctamente.');
      establecerCargando(true);
      await cargarCuentas();
    } catch (e) {
      establecerError(e instanceof Error ? e.message : 'No se pudo eliminar la cuenta.');
    }
  };

  /** Renderiza una tabla reutilizable para cada tipo de cuenta administrativa. */
  const mostrarCuentas = (cuentas: CuentaAdministrativa[], tipo: RolCuenta) => (
    <section className="panel" aria-labelledby={`titulo-${tipo.toLowerCase()}`}>
      <div className="section-heading">
        <h3 id={`titulo-${tipo.toLowerCase()}`}>
          {tipo === 'ADMINISTRADOR' ? 'Administradores' : 'Auditores'}
        </h3>
      </div>
      <div className="table-wrap">
        <table>
          <thead>
            <tr><th>Nombre</th><th>Email</th><th>Acciones</th></tr>
          </thead>
          <tbody>
            {cuentas.map((cuenta) => (
              <tr key={cuenta.idUsuario}>
                <td>{cuenta.nombre}</td>
                <td>{cuenta.email}</td>
                <td>
                  <button className="boton-icono" type="button" aria-label={`Editar ${cuenta.nombre}`} title="Editar" onClick={() => editarCuenta(cuenta, tipo)}><Icono nombre="editar" /></button>
                  <button
                    className="boton-icono peligro"
                    type="button"
                    aria-label={`Eliminar ${cuenta.nombre}`}
                    title="Eliminar"
                    onClick={() => void eliminarCuenta(cuenta, tipo)}
                  >
                    <Icono nombre="eliminar" />
                  </button>
                </td>
              </tr>
            ))}
            {!cuentas.length && (
              <tr><td colSpan={3}>No hay cuentas registradas.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  );

  return (
    <section className="panel" aria-labelledby="titulo-gestion-cuentas">
      <div className="section-heading">
        <h2 id="titulo-gestion-cuentas">Gestión de administradores y auditores</h2>
      </div>
      {error && <p className="alert error" role="alert">{error}</p>}
      {mensaje && <p className="alert success" role="status">{mensaje}</p>}
      <form className="form-card" onSubmit={guardarCuenta}>
        <h3>{cuentaEnEdicion ? 'Editar cuenta' : 'Crear cuenta'}</h3>
        <label htmlFor="rol-cuenta">Rol</label>
        <select
          id="rol-cuenta"
          value={cuentaEnEdicion?.rol ?? rol}
          disabled={Boolean(cuentaEnEdicion)}
          onChange={(evento) => establecerRol(evento.target.value as RolCuenta)}
        >
          <option value="ADMINISTRADOR">Administrador</option>
          <option value="AUDITOR">Auditor</option>
        </select>
        <label htmlFor="nombre-cuenta">Nombre</label>
        <input
          id="nombre-cuenta"
          autoComplete="name"
          value={formulario.nombre}
          onChange={(evento) => establecerFormulario({ ...formulario, nombre: evento.target.value })}
          required
        />
        <label htmlFor="email-cuenta">Email</label>
        <input
          id="email-cuenta"
          type="email"
          autoComplete="email"
          value={formulario.email}
          onChange={(evento) => establecerFormulario({ ...formulario, email: evento.target.value })}
          required
        />
        <label htmlFor="password-cuenta">
          {cuentaEnEdicion ? 'Nueva contraseña (opcional)' : 'Contraseña'}
        </label>
        <input
          id="password-cuenta"
          type="password"
          autoComplete="new-password"
          minLength={12}
          value={formulario.password}
          onChange={(evento) => establecerFormulario({ ...formulario, password: evento.target.value })}
          required={!cuentaEnEdicion}
          placeholder={cuentaEnEdicion ? 'Dejar vacía para conservarla' : ''}
        />
        <div className="vote-actions">
          <button className="button" type="submit">
            {!cuentaEnEdicion && <Icono nombre="crear" />}
            {cuentaEnEdicion ? 'Guardar cambios' : 'Crear cuenta'}
          </button>
          {cuentaEnEdicion && (
            <button
              type="button"
              onClick={() => {
                establecerCuentaEnEdicion(null);
                establecerFormulario(formularioVacio);
              }}
            >
              Cancelar
            </button>
          )}
        </div>
      </form>
      {cargando ? <p role="status">Cargando cuentas…</p> : (
        <>
          {mostrarCuentas(administradores, 'ADMINISTRADOR')}
          {mostrarCuentas(auditores, 'AUDITOR')}
        </>
      )}
    </section>
  );
}
