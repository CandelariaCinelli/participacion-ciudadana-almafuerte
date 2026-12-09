import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useEffect } from 'react';
import { obtenerRolSesion, cerrarSesion } from '../autenticacion';
import logo from '../assets/logo.jpeg';
import TemporizadorSesion from './TemporizadorSesion';

/** Proporciona navegación pública y herramientas de sesión comunes al frontend administrativo. */
export default function Plantilla() {
  const rol = obtenerRolSesion();
  const navigate = useNavigate();

  useEffect(() => {
    function alExpirarSesion(evento: Event) {
      cerrarSesion();
      const motivo = (evento as CustomEvent<{ motivo?: string }>).detail?.motivo;
      navigate('/login', {
        replace: true,
        state: {
          mensajeSesion: motivo === 'inactividad'
            ? 'Tu sesión finalizó por inactividad.'
            : motivo === 'otra_pestana'
              ? 'La sesión se cerró en otra pestaña.'
            : 'Tu sesión expiró. Iniciá sesión nuevamente para continuar.',
        },
      });
    }

    window.addEventListener('almavota:sesion-expirada', alExpirarSesion);
    return () => window.removeEventListener('almavota:sesion-expirada', alExpirarSesion);
  }, [navigate]);

  return (
    <div className="app-shell">
      <header className="topbar">
        <Link to={rol === 'ADMINISTRADOR' ? '/admin' : '/'} className="brand brand-logo" aria-label="AlmaVota - Inicio">
          <img src={logo} alt="AlmaVota: Tu voz, tu ciudad, nuestro futuro" />
          <span className="brand-name">AlmaVota</span>
        </Link>
        <nav>
          {rol === 'ADMINISTRADOR' && <NavLink to="/admin">Panel de administración</NavLink>}
          {!rol && <Link to="/login">Iniciar sesión</Link>}
          {rol && 
          <button className="link-button" 
                  onClick={() => { cerrarSesion(); navigate('/'); }}>
          Cerrar sesión</button>}
        </nav>
      </header>
      <main className="content">
      <Outlet />
      </main>
      <TemporizadorSesion activo={Boolean(rol)} />
    </div>
  );
}
