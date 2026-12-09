import { URL_API } from '../configuracion';
import React, { useState } from 'react';
import { registrarInicioSesion } from '../servicios/sesion';

interface LoginRequestDTO {
  email: string;
  password: string;
}

// 2. Respuesta que devuelve el AuthController tras validar contra JwtService
interface AuthResponseDTO {
  token: string;
}

interface LoginProps {
  onLoginSuccess?: (rol: string) => void;
}

/** Valida las credenciales ingresadas y comunica el rol recibido a la aplicación auditora. */
export const Login: React.FC<LoginProps> = ({ onLoginSuccess }) => {
  const [formData, setFormData] = useState<LoginRequestDTO>({
    email: '',
    password: '',
  });

  const [cargando, setCargando] = useState<boolean>(false);
  const [mensajeExito, setMensajeExito] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: value,
    }));
  };

  // Función helper para extraer el claim ("rol") del payload del JWT sin librerías externas
  const obtenerRolDelToken = (token: string): string | null => {
    try {
      const payloadBase64 = token.split('.')[1];
      if (!payloadBase64) return null;
      const base64 = payloadBase64.replace(/-/g, '+').replace(/_/g, '/');
      const payloadDecodificado = JSON.parse(
        atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '='))
      ) as { rol?: string; exp?: number };
      if (!payloadDecodificado.exp || payloadDecodificado.exp * 1000 <= Date.now()) return null;
      return payloadDecodificado.rol || null;
    } catch {
      return null;
    }
  };

  /** Envía el acceso y normaliza los fallos para no mostrar mensajes internos del servidor. */
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const email = formData.email.trim();
    const password = formData.password.trim();

    if (!email) {
      setError('Ingresá un correo electrónico válido.');
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      setError('El correo electrónico no tiene un formato válido.');
      return;
    }
    if (!password) {
      setError('Ingresá tu contraseña para continuar.');
      return;
    }

    setCargando(true);
    setError(null);
    setMensajeExito(null);

    try {
      const response = await fetch(`${URL_API}/auth/login`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ email, password }),
      });

      if (!response.ok) {
        if (response.status === 401 || response.status === 403) {
          throw new Error('El correo electrónico o la contraseña son incorrectos.');
        }
        if (response.status === 429) {
          throw new Error('Hiciste demasiados intentos. Esperá unos minutos antes de volver a intentarlo.');
        }
        if (response.status >= 500) {
          throw new Error('No pudimos conectar con el servidor. Intentá nuevamente en unos momentos.');
        }
        throw new Error('No se pudo autenticar en AlmaVota. Intentá nuevamente.');
      }

      // Procesamos la respuesta JSON que contiene el token de JwtService
      const data: AuthResponseDTO = await response.json();

      if (data.token) {
        const rolUsuario = obtenerRolDelToken(data.token);
        if (!rolUsuario) {
          throw new Error('La sesión recibida no contiene un rol válido o ya expiró.');
        }
        if (!['CIUDADANO', 'ADMINISTRADOR', 'AUDITOR'].includes(rolUsuario)) {
          throw new Error('La sesión recibida contiene un rol no reconocido.');
        }

        localStorage.setItem('almavota_token', data.token);
        registrarInicioSesion();
        setMensajeExito(rolUsuario === 'AUDITOR'
          ? '¡Inicio de sesión exitoso! Bienvenido/a a AlmaVota.'
          : 'La sesión es válida, pero esta cuenta no tiene permisos para el portal auditor.');

        if (onLoginSuccess) {
          onLoginSuccess(rolUsuario);
        }
      } else {
        throw new Error('El backend no retornó un token de sesión válido.');
      }

      // Limpiamos la clave del formulario
      setFormData((prev) => ({ ...prev, password: '' }));

    } catch (err) {
      if (err instanceof TypeError) {
        setError('No pudimos conectar con el servidor. Intentá nuevamente en unos momentos.');
      } else if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Ocurrió un error inesperado durante el inicio de sesión.');
      }
    } finally {
      setCargando(false);
    }
  };

  return (
    <div
      style={{
        maxWidth: '400px',
        margin: '40px auto',
        padding: '24px',
        border: '1px solid #e0e0e0',
        borderRadius: '8px',
        boxShadow: '0 4px 12px rgba(0, 0, 0, 0.08)',
        backgroundColor: '#ffffff',
      }}
    >
      <h2 style={{ textAlign: 'center', marginBottom: '20px', color: '#1a202c' }}>
        Auditor 
      </h2>

      <form onSubmit={handleSubmit}>
        <div style={{ marginBottom: '15px' }}>
          <label htmlFor="correo-auditor" style={{ display: 'block', marginBottom: '6px', fontWeight: '600' }}>
            Correo Electrónico:
          </label>
          <input
            id="correo-auditor"
            type="email"
            name="email"
            value={formData.email}
            onChange={handleChange}
            placeholder="usuario@almavota.com"
            required
            style={{
              width: '100%',
              padding: '10px',
              borderRadius: '6px',
              border: '1px solid #cbd5e0',
              boxSizing: 'border-box',
            }}
          />
        </div>

        <div style={{ marginBottom: '20px' }}>
          <label htmlFor="contrasena-auditor" style={{ display: 'block', marginBottom: '6px', fontWeight: '600' }}>
            Contraseña:
          </label>
          <input
            id="contrasena-auditor"
            type="password"
            name="password"
            value={formData.password}
            onChange={handleChange}
            placeholder="••••••••"
            required
            style={{
              width: '100%',
              padding: '10px',
              borderRadius: '6px',
              border: '1px solid #cbd5e0',
              boxSizing: 'border-box',
            }}
          />
        </div>

        <button
          type="submit"
          disabled={cargando}
          style={{
            width: '100%',
            padding: '12px',
            backgroundColor: cargando ? '#a0aec0' : '#2b6cb0',
            color: '#ffffff',
            border: 'none',
            borderRadius: '6px',
            fontWeight: 'bold',
            fontSize: '1rem',
            cursor: cargando ? 'not-allowed' : 'pointer',
          }}
        >
          {cargando ? 'Autenticando...' : 'Iniciar Sesión'}
        </button>
      </form>

      {/* Cartel de Exito */}
      {mensajeExito && (
        <div
          style={{
            marginTop: '16px',
            padding: '12px',
            backgroundColor: '#c6f6d5',
            color: '#22543d',
            borderRadius: '6px',
            textAlign: 'center',
            fontSize: '0.95rem',
          }}
        >
          {mensajeExito}
        </div>
      )}

      {/* Cartel de Error */}
      {error && (
        <div
          style={{
            marginTop: '16px',
            padding: '12px',
            backgroundColor: '#fed7d7',
            color: '#742a2a',
            borderRadius: '6px',
            textAlign: 'center',
            fontSize: '0.95rem',
          }}
        >
          {error}
        </div>
      )}
    </div>
  );
};

export default Login;