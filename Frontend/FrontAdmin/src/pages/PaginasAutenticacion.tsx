import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { iniciarSesion } from '../servicios/api';
import { obtenerRolSesion, obtenerUrlFrontend } from '../autenticacion';

/** Presenta el único acceso público del portal administrativo. */
export function PaginaInicioSesion() {
  const navigate = useNavigate();
  const location = useLocation();
  const mensajeSesion = (location.state as { mensajeSesion?: string } | null)?.mensajeSesion ?? '';
  const [error, setError] = useState(mensajeSesion);
  const [cargando, setCargando] = useState(false);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');

  async function enviar(event: FormEvent) {
    event.preventDefault();
    const correo = email.trim();
    const clave = password.trim();

    if (!correo) {
      setError('Ingresá un correo electrónico válido.');
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo)) {
      setError('El correo electrónico no tiene un formato válido.');
      return;
    }
    if (!clave) {
      setError('Ingresá tu contraseña para continuar.');
      return;
    }

    setCargando(true);
    setError('');
    try {
      const token = await iniciarSesion(correo, clave);
      const rol = obtenerRolSesion();
      if (!rol) throw new Error('La sesión recibida no contiene un rol válido.');
      const url = obtenerUrlFrontend(rol, token);
      if (url) window.location.assign(url);
      else navigate('/admin', { replace: true });
    } catch (fallo) {
      setError(fallo instanceof Error ? fallo.message : 'No se pudo iniciar sesión.');
    } finally {
      setCargando(false);
    }
  }

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={enviar}>
        <Link to="/login" className="brand">Alma<span>Vota</span></Link>
        <p className="eyebrow">Acceso administrativo</p>
        <h1>Iniciar sesión</h1>
        <label htmlFor="admin-email">Correo electrónico</label>
        <input id="admin-email" required type="email" autoComplete="username" placeholder="Correo electrónico" value={email} onChange={(event) => setEmail(event.target.value)} />
        <label htmlFor="admin-password">Contraseña</label>
        <input id="admin-password" required type="password" autoComplete="current-password" placeholder="Contraseña" value={password} onChange={(event) => setPassword(event.target.value)} />
        {error && <p className="alert error" role="alert">{error}</p>}
        <button className="button" disabled={cargando}>{cargando ? 'Ingresando…' : 'Ingresar'}</button>
      </form>
    </div>
  );
}
