import { URL_API } from '../configuracion';
import React, { useState } from 'react';
import { registrarInicioSesion } from '../servicios/sesion';

// Interfaz que mapea el RegistroRequestDTO del backend
interface RegistroRequestDTO {
  nombre: string;
  email: string;
  dni: string;
  password?: string;
}

interface Props {
  onRegistroExitoso?: (token: string) => void;
}

const MENSAJE_EMAIL = 'Ingresá un correo electrónico válido, por ejemplo nombre@dominio.com';
// Exige usuario@dominio.tld sin espacios; no restringe caracteres legítimos del usuario ni dominios nuevos.
import { cumplePoliticaPassword } from '../servicios/validaciones';

const FORMATO_EMAIL = /^[^@\s]+@[^@\s.]+(\.[^@\s.]+)*\.[^@\s.]{2,}$/;
const MENSAJE_PASSWORD = 'La contraseña debe tener al menos 12 caracteres y no superar 72 bytes en UTF-8.';

/** Registra una cuenta ciudadana y entrega al panel la sesión recién creada. */
export const CrearCiudadano: React.FC<Props> = ({ onRegistroExitoso }) => {
  const [formData, setFormData] = useState<RegistroRequestDTO>({
    nombre: '',
    email: '',
    dni: '',
    password: '',
  });

  const [cargando, setCargando] = useState<boolean>(false);
  const [mensajeExito, setMensajeExito] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [errorEmail, setErrorEmail] = useState<string | null>(null);

  const handleChange = (
    e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>
  ) => {
    const { name, value } = e.target;
    if (name === 'email') setErrorEmail(null);
    setFormData((prev) => ({
      ...prev,
      [name]: value,
    }));
  };

  /** Envía los datos de registro y muestra mensajes orientados a la persona usuaria. */
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setMensajeExito(null);
    const email = formData.email.trim();
    if (!FORMATO_EMAIL.test(email) || email.length > 254) {
      setErrorEmail(MENSAJE_EMAIL);
      return;
    }
    setErrorEmail(null);
    const dni = formData.dni.trim();
    if (!dni || dni.length > 20) {
      setError('Ingresá un documento de hasta 20 caracteres.');
      return;
    }
    if (!cumplePoliticaPassword(formData.password ?? '')) {
      setError(MENSAJE_PASSWORD);
      return;
    }
    setCargando(true);

    try {
      const response = await fetch(`${URL_API}/auth/registro`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ ...formData, email }),
      });

      if (!response.ok) {
        if (response.status === 409) throw new Error('Ya existe una cuenta con ese correo o documento.');
        if (response.status === 400) {
          const cuerpo = await response.json().catch(() => null) as { mensaje?: string } | null;
          if (cuerpo?.mensaje === MENSAJE_EMAIL) {
            setErrorEmail(MENSAJE_EMAIL);
            return;
          }
          throw new Error('Revisá los datos ingresados e intentá nuevamente.');
        }
        throw new Error('No se pudo crear la cuenta. Intentá nuevamente más tarde.');
      }

      const respuesta = (await response.json()) as { token?: string };
      if (!respuesta.token) throw new Error('El backend no devolvió un token de sesión.');
      localStorage.setItem('almavota_token', respuesta.token);
      registrarInicioSesion();
      setFormData({ nombre: '', email: '', dni: '', password:'' });
      setMensajeExito('Tu cuenta se creó correctamente.');
      onRegistroExitoso?.(respuesta.token);
    } catch (err) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('Ocurrió un error inesperado al registrar el ciudadano.');
      }
    } finally {
      setCargando(false);
    }
  };

  return (
    <div style={{ maxWidth: '480px', margin: '20px auto', padding: '20px', border: '1px solid #ccc', borderRadius: '8px' }}>
      <h2>Registrar Ciudadano</h2>

      <form onSubmit={handleSubmit} noValidate>
        <div style={{ marginBottom: '15px' }}>
          <label htmlFor="registro-nombre" style={{ display: 'block', marginBottom: '5px', fontWeight: 'bold' }}>Nombre Completo:</label>
          <input
            id="registro-nombre"
            type="text"
            name="nombre"
            value={formData.nombre}
            onChange={handleChange}
            placeholder="Ej: Juan Pérez"
            required
            style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }}
          />
        </div>

        <div style={{ marginBottom: '15px' }}>
          <label htmlFor="registro-email" style={{ display: 'block', marginBottom: '5px', fontWeight: 'bold' }}>Email:</label>
          <input
            id="registro-email"
            type="email"
            name="email"
            value={formData.email}
            onChange={handleChange}
            placeholder="ejemplo@correo.com"
            required
            autoComplete="email"
            aria-invalid={errorEmail ? true : undefined}
            aria-describedby={errorEmail ? 'error-email' : undefined}
            style={{ width: '100%', padding: '8px', boxSizing: 'border-box', ...(errorEmail ? { borderColor: '#b23b3b' } : {}) }}
          />
          {errorEmail && <p id="error-email" role="alert" style={{ margin: '6px 0 0', color: '#b23b3b', fontSize: '0.9rem' }}>{errorEmail}</p>}
        </div>

        <div style={{ marginBottom: '15px' }}>
          <label htmlFor="registro-dni" style={{ display: 'block', marginBottom: '5px', fontWeight: 'bold' }}>DNI / Documento:</label>
          <input
            id="registro-dni"
            type="text"
            name="dni"
            value={formData.dni}
            onChange={handleChange}
            placeholder="Número de documento"
            required
            style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }}
          />
        </div>

        <div style={{ marginBottom: '15px' }}>
          <label htmlFor="registro-password" style={{ display: 'block', marginBottom: '5px', fontWeight: 'bold'}}>Contraseña</label>
          <input
            id="registro-password"
            type="password"
            name="password"
            value={formData.password}
            onChange={handleChange}
            placeholder='Ingresá una contraseña'
            required
            style={{ width: '100%', padding: '8px', boxSizing: 'border-box'}}
          />
        </div>


        <button
          type="submit"
          disabled={cargando}
          style={{
            width: '100%',
            padding: '10px',
            backgroundColor: cargando ? '#ccc' : '#28a745',
            color: '#fff',
            border: 'none',
            borderRadius: '4px',
            cursor: cargando ? 'not-allowed' : 'pointer',
            fontWeight: 'bold',
          }}
        >
          {cargando ? 'Registrando...' : 'Registrar Ciudadano'}
        </button>
      </form>

      {/* Cartel de confirmación de éxito */}
      {mensajeExito && (
        <div style={{ marginTop: '15px', padding: '10px', backgroundColor: '#d4edda', color: '#155724', borderRadius: '4px' }}>
          {mensajeExito}
        </div>
      )}

      {/* Cartel de error */}
      {error && (
        <div style={{ marginTop: '15px', padding: '10px', backgroundColor: '#f8d7da', color: '#721c24', borderRadius: '4px' }}>
          {error}
        </div>
      )}
    </div>
  );
};

export default CrearCiudadano;