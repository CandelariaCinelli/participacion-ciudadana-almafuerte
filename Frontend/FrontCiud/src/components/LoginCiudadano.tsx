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

/** Valida las credenciales ciudadanas y comunica al contenedor el rol obtenido del token. */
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
  /** Decodifica únicamente los datos públicos del JWT y rechaza sesiones vencidas. */
  const obtenerRolDelToken = (token: string): string | null => {
    try {
      const payloadBase64 = token.split('.')[1];
      if (!payloadBase64) return null;
      const normalizado = payloadBase64.replace(/-/g, '+').replace(/_/g, '/');
      const payloadDecodificado = JSON.parse(
        atob(normalizado.padEnd(Math.ceil(normalizado.length / 4) * 4, '='))
      ) as { rol?: string; exp?: number };
      if (!payloadDecodificado.exp || payloadDecodificado.exp * 1000 <= Date.now()) return null;
      return payloadDecodificado.rol || null;
    } catch {
      return null;
    }
  };

  /** Autentica a la persona y evita mostrar detalles técnicos de la respuesta del servidor. */
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const email = formData.email.trim();
    // La contraseña se envía sin recortar: el registro la guarda tal como se ingresó.
    const password = formData.password;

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
        localStorage.setItem('almavota_token', data.token);
        registrarInicioSesion();

        const rolUsuario = obtenerRolDelToken(data.token);
        if (!rolUsuario) {
          localStorage.removeItem('almavota_token');
          throw new Error('La sesión recibida no contiene un rol válido o ya expiró.');
        }

        setMensajeExito('¡Inicio de sesión exitoso! Bienvenido/a a AlmaVota.');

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
        Ciudadano - Iniciar Sesión
      </h2>

      <form onSubmit={handleSubmit}>
        <div style={{ marginBottom: '15px' }}>
          <label htmlFor="correo-ciudadano" style={{ display: 'block', marginBottom: '6px', fontWeight: '600' }}>
            Correo Electrónico:
          </label>
          <input
            id="correo-ciudadano"
            type="email"
            name="email"
            value={formData.email}
            onChange={handleChange}
            aria-describedby={error ? 'error-login-ciudadano' : undefined}
            placeholder="usuario@almavota.com"
            required
            style={{
              width: '100%',
              padding: '10px',
              borderRadius: '6px',
              border: '1px solid #64748b',
              boxSizing: 'border-box',
            }}
          />
        </div>

        <div style={{ marginBottom: '20px' }}>
          <label htmlFor="contrasena-ciudadano" style={{ display: 'block', marginBottom: '6px', fontWeight: '600' }}>
            Contraseña:
          </label>
          <input
            id="contrasena-ciudadano"
            type="password"
            name="password"
            value={formData.password}
            onChange={handleChange}
            aria-describedby={error ? 'error-login-ciudadano' : undefined}
            placeholder="••••••••"
            required
            style={{
              width: '100%',
              padding: '10px',
              borderRadius: '6px',
              border: '1px solid #64748b',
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
            backgroundColor: cargando ? '#a0aec0' : '#216d4d',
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
          role="status"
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
          id="error-login-ciudadano"
          role="alert"
          style={{
            marginTop: '16px',
            padding: '12px',
            backgroundColor: '#fff0ee',
            color: '#8b2722',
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