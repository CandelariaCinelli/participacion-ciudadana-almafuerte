import { Link, Navigate, Outlet } from 'react-router-dom';
import { obtenerRolSesion, obtenerTokenSesion, obtenerUrlPortal } from '../autenticacion';
import type { Rol } from '../tipos';

/** Restringe rutas privadas y explica el 403 local sin cerrar una sesión válida. */
export default function RutaProtegida({ roles }: { roles: Rol[] }) {
  const token = obtenerTokenSesion();
  const rol = obtenerRolSesion();
  if (!rol) {
    return <Navigate to="/login" replace state={{
      mensajeSesion: token
        ? 'Tu sesión ya no es válida. Iniciá sesión nuevamente.'
        : 'Iniciá sesión para acceder a esta sección.',
    }} />;
  }
  if (roles.includes(rol)) return <Outlet />;

  return (
    <section className="auth-page" aria-labelledby="titulo-sin-permisos">
      <div className="auth-card">
        <p className="alert error" role="alert">No tenés permisos para acceder al panel administrativo.</p>
        <h1 id="titulo-sin-permisos">Acceso no autorizado</h1>
        <p>Tu sesión sigue activa. Abrí el portal correspondiente a tu rol.</p>
        <a className="button" href={obtenerUrlPortal(rol, token ?? '')}>
          Ir al portal {rol === 'CIUDADANO' ? 'ciudadano' : rol === 'AUDITOR' ? 'auditor' : 'administrativo'}
        </a>
        <Link to="/">Volver al inicio</Link>
      </div>
    </section>
  );
}
