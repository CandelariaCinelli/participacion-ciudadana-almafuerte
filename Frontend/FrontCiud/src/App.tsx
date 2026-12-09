import { useEffect, useState } from 'react';
import './interfaz.css';
import CrearCiudadano from './components/CrearCiudadano';
import CrearDebate from './components/CrearDebate';
import CrearPropuesta from './components/CrearPropuesta';
import Icono from './components/Icono';
import LoginCiudadano from './components/LoginCiudadano';
import PanelParticipacion from './components/PanelParticipacion';
import MisVotaciones from './components/MisVotaciones';
import TemporizadorSesion from './components/TemporizadorSesion';
import { CLAVE_ULTIMA_ACTIVIDAD, urlPortal } from './servicios/sesion';
import { cargarEstadoVerificacion } from './servicios/apiParticipacion';
import type { EstadoVerificacionCiudadano } from './servicios/apiParticipacion';
import logo from './assets/logo.jpeg';

type Vista = 'inicio' | 'ingreso' | 'registro' | 'panel';
type SeccionPanel = 'participar' | 'votaciones' | 'crear' | 'perfil';
type TipoCreacion = 'PROPUESTA' | 'DEBATE';
type Rol = 'CIUDADANO' | 'ADMINISTRADOR' | 'AUDITOR';

interface DatosSesion {
  rol: Rol;
  sub: string;
  exp: number;
}

/** Recupera el rol y vencimiento de la sesión local, descartando tokens ausentes o vencidos. */
function leerSesionInicial(): { sesion: DatosSesion | null; expirada: boolean } {
  const token = localStorage.getItem('almavota_token');
  if (!token) return { sesion: null, expirada: false };
  try {
    const segmento = token.split('.')[1];
    if (!segmento) throw new Error('El token no contiene datos de sesión.');
    const base64 = segmento.replace(/-/g, '+').replace(/_/g, '/');
    const sesion = JSON.parse(
      atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '=')),
    ) as Partial<DatosSesion>;
    if (!sesion.exp || !['CIUDADANO', 'ADMINISTRADOR', 'AUDITOR'].includes(sesion.rol ?? '')) {
      return { sesion: null, expirada: true };
    }
    if (sesion.exp * 1000 <= Date.now()) {
      return { sesion: null, expirada: true };
    }
    return { sesion: sesion as DatosSesion, expirada: false };
  } catch {
    return { sesion: null, expirada: true };
  }
}

function leerSesion(): DatosSesion | null {
  const { sesion, expirada } = leerSesionInicial();
  if (expirada) localStorage.removeItem('almavota_token');
  return sesion;
}

/** Organiza la landing pública y las vistas disponibles exclusivamente para la sesión ciudadana. */
export default function App() {
  const [inicio] = useState(() => leerSesionInicial());
  const [sesion, establecerSesion] = useState<DatosSesion | null>(inicio.sesion);
  const [vista, establecerVista] = useState<Vista>(
    inicio.expirada ? 'ingreso' : inicio.sesion?.rol === 'CIUDADANO' ? 'panel' : 'inicio',
  );
  const [seccion, establecerSeccion] = useState<SeccionPanel>('participar');
  const [tipoCreacion, establecerTipoCreacion] = useState<TipoCreacion | null>(null);
  const [crearAlIngresar, establecerCrearAlIngresar] = useState<TipoCreacion | null>(null);
  const [propuestaParaAbrir, establecerPropuestaParaAbrir] = useState<number | null>(null);
  const [debateParaAbrir, establecerDebateParaAbrir] = useState<number | null>(null);
  const [estadoVerificacionCargado, establecerEstadoVerificacion] = useState<EstadoVerificacionCiudadano | null>(null);
  const estadoVerificacion = sesion?.rol === 'CIUDADANO' ? estadoVerificacionCargado : null;
  const [error, establecerError] = useState(inicio.expirada
    ? 'Tu sesión expiró. Iniciá sesión nuevamente para continuar.'
    : '');

  useEffect(() => {
    if (inicio.expirada) {
      localStorage.removeItem('almavota_token');
      localStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
    }
  }, [inicio.expirada]);

  useEffect(() => {
    if (!sesion || sesion.rol !== 'CIUDADANO') return;
    let vigente = true;
    cargarEstadoVerificacion()
      .then((estado) => {
        if (vigente) establecerEstadoVerificacion(estado);
      })
      .catch(() => {
        if (vigente) {
          establecerEstadoVerificacion(null);
          establecerError('No se pudo consultar el estado de verificación de tu cuenta.');
        }
      });
    return () => {
      vigente = false;
    };
  }, [sesion]);

  useEffect(() => {
    function alExpirarSesion() {
      localStorage.removeItem('almavota_token');
      localStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
      establecerSesion(null);
      establecerVista('ingreso');
      establecerSeccion('participar');
      establecerError('Tu sesión expiró. Iniciá sesión nuevamente para continuar.');
    }

    function recibirExpiracion(evento: Event) {
      const motivo = (evento as CustomEvent<{ motivo?: string }>).detail?.motivo;
      alExpirarSesion();
      if (motivo === 'inactividad') establecerError('Tu sesión finalizó por inactividad.');
      else if (motivo === 'otra_pestana') establecerError('La sesión se cerró en otra pestaña.');
    }

    window.addEventListener('almavota:sesion-expirada', recibirExpiracion);
    return () => window.removeEventListener('almavota:sesion-expirada', recibirExpiracion);
  }, []);

  /** Acepta solo sesiones ciudadanas y deriva a los otros roles a sus aplicaciones dedicadas. */
  function iniciarSesion(rolIngresado: string) {
    const sesionNueva = leerSesionInicial().sesion;
    if (!sesionNueva) {
      localStorage.removeItem('almavota_token');
      establecerSesion(null);
      establecerVista('ingreso');
      establecerError('La sesión recibida no es válida. Iniciá sesión nuevamente.');
      return;
    }
    if (rolIngresado !== 'CIUDADANO' || sesionNueva.rol !== 'CIUDADANO') {
      establecerSesion(sesionNueva);
      establecerVista('inicio');
      establecerError('No tenés permisos para este portal. Tu sesión sigue activa; ingresá al portal de tu rol.');
      return;
    }
    establecerSesion(sesionNueva);
    establecerVista('panel');
    establecerSeccion(crearAlIngresar ? 'crear' : 'participar');
    establecerTipoCreacion(crearAlIngresar);
    establecerCrearAlIngresar(null);
    establecerError('');
  }

  /** Comprueba que el registro haya guardado una sesión antes de abrir el panel ciudadano. */
  function registrarSesion() {
    const sesionNueva = leerSesion();
    if (sesionNueva?.rol === 'CIUDADANO') {
      establecerSesion(sesionNueva);
      establecerVista('panel');
      establecerSeccion(crearAlIngresar ? 'crear' : 'participar');
      establecerTipoCreacion(crearAlIngresar);
      establecerCrearAlIngresar(null);
    } else {
      establecerError('No se pudo iniciar la sesión ciudadana. Volvé a ingresar.');
    }
  }

  /** Limpia la sesión y vuelve a la vista pública sin alterar otros datos del navegador. */
  function cerrarSesion() {
    localStorage.removeItem('almavota_token');
    localStorage.removeItem(CLAVE_ULTIMA_ACTIVIDAD);
    establecerSesion(null);
    establecerVista('inicio');
    establecerSeccion('participar');
  }

  if (sesion && sesion.rol !== 'CIUDADANO') {
    return (
      <div className="sitio">
        <header className="barra">
          <a className="marca marca-logo" href="#inicio" aria-label="AlmaVota - Inicio">
            <img src={logo} alt="AlmaVota: Tu voz, tu ciudad, nuestro futuro" />
            <span className="marca-nombre">AlmaVota</span>
          </a>
        </header>
        <main className="contenido formulario">
          <p className="aviso aviso-error" role="alert">403 · Esta cuenta no tiene permisos para el portal ciudadano.</p>
          <p>Tu sesión sigue activa. Podés continuar en el portal correspondiente a tu rol.</p>
          <a className="boton" href={urlPortal(sesion.rol, localStorage.getItem('almavota_token') ?? '')}>
            Ir al portal {sesion.rol === 'ADMINISTRADOR' ? 'administrativo' : 'auditor'}
          </a>
        </main>
        <TemporizadorSesion activo />
      </div>
    );
  }

  /** Muestra la selección de contenidos; si la persona está fuera del panel, abre el ingreso. */
  function requerirSesion() {
    establecerError('');
    establecerVista('ingreso');
  }

  /** Abre el formulario elegido o solicita autenticación con una explicación específica. */
  function solicitarCreacion(tipo: TipoCreacion) {
    if (sesion?.rol !== 'CIUDADANO') {
      establecerCrearAlIngresar(tipo);
      establecerError(`Iniciá sesión como ciudadano para crear ${tipo === 'PROPUESTA' ? 'una propuesta' : 'un debate'}.`);
      establecerVista('ingreso');
      return;
    }
    establecerTipoCreacion(tipo);
    establecerSeccion('crear');
    establecerVista('panel');
  }

  return (
    <div className="sitio">
      <header className="barra">
        <a className="marca marca-logo" href="#inicio" aria-label="AlmaVota - Inicio" onClick={() => establecerVista(sesion ? 'panel' : 'inicio')}>
          <img src={logo} alt="AlmaVota: Tu voz, tu ciudad, nuestro futuro" />
          <span className="marca-nombre">AlmaVota</span>
        </a>
        <nav aria-label="Navegación principal">
          {sesion?.rol === 'CIUDADANO' && vista === 'panel' ? (
            <>
              <button className="enlace" onClick={() => establecerSeccion('participar')}>Participar</button>
              <button className="enlace" onClick={() => establecerSeccion('votaciones')}>Mis votaciones</button>
              <button className="enlace" onClick={() => { establecerSeccion('crear'); establecerTipoCreacion('PROPUESTA'); }}>
                <Icono nombre="crear" /> Crear iniciativa
              </button>
              <button className="enlace" onClick={() => establecerSeccion('perfil')}>Mi perfil</button>
              <button className="boton boton-claro" onClick={cerrarSesion}>Cerrar sesión</button>
            </>
          ) : (
            <>
              <button className="enlace" onClick={() => establecerVista('inicio')}>Inicio</button>
              <button className="enlace" onClick={() => establecerVista('ingreso')}>Ingresar</button>
              <button className="boton" onClick={() => establecerVista('registro')}>Crear cuenta</button>
            </>
          )}
        </nav>
      </header>

      <main className="contenido">
        {vista === 'inicio' && (
          <>
            <section className="portada">
              <p className="sobretitulo">Participación ciudadana · Almafuerte</p>
              <h1>Las mejores ideas nacen cuando <span>decidimos juntos.</span></h1>
              <p>Conocé las propuestas de tu comunidad, compartí tu opinión y participá de manera directa, transparente y segura.</p>
              <button className="boton" onClick={() => establecerVista('registro')}>Sumarme a participar</button>
            </section>
            <section aria-labelledby="propuestas-publicas">
              <h2 id="propuestas-publicas">Propuestas de la comunidad</h2>
              <PanelParticipacion soloPropuestas alSolicitarSesion={requerirSesion} />
              <div className="acciones-creacion" aria-label="Crear contenido">
                <button className="boton" type="button" onClick={() => solicitarCreacion('PROPUESTA')}>Crear propuesta</button>
                <button className="boton boton-debate" type="button" onClick={() => solicitarCreacion('DEBATE')}>Crear debate</button>
              </div>
            </section>
          </>
        )}

        {vista === 'ingreso' && (
          <section className="formulario">
            <p className="sobretitulo">Espacio ciudadano</p>
            <h1>Ingresar a AlmaVota</h1>
            {error && <p className="aviso aviso-error" role="alert">{error}</p>}
            <LoginCiudadano onLoginSuccess={iniciarSesion} />
          </section>
        )}

        {vista === 'registro' && (
          <section className="formulario">
            <p className="sobretitulo">Sumate a la comunidad</p>
            <h1>Crear cuenta ciudadana</h1>
            <CrearCiudadano onRegistroExitoso={registrarSesion} />
            <button className="enlace" onClick={() => establecerVista('ingreso')}>Ya tengo una cuenta</button>
          </section>
        )}

        {vista === 'panel' && sesion?.rol === 'CIUDADANO' && (
          <section className="panel-ciudadano">
            {error && <p className="aviso aviso-error" role="alert">{error}</p>}
            {seccion === 'participar' && (
              <>
                <p className="sobretitulo">Espacio ciudadano</p>
                <h1>Propuestas y debates</h1>
                <p className="bajada">Abrí una iniciativa para conocer sus detalles, votar y conversar con la comunidad.</p>
                <div className="acciones-creacion" aria-label="Crear contenido">
                  <button className="boton" type="button" onClick={() => solicitarCreacion('PROPUESTA')}>Crear propuesta</button>
                  <button className="boton boton-debate" type="button" onClick={() => solicitarCreacion('DEBATE')}>Crear debate</button>
                </div>
                <PanelParticipacion
                  alSolicitarSesion={requerirSesion}
                  abrirPropuestaId={propuestaParaAbrir}
                  alAbrirPropuesta={() => establecerPropuestaParaAbrir(null)}
                  abrirDebateId={debateParaAbrir}
                  alAbrirDebate={() => establecerDebateParaAbrir(null)}
                />
              </>
            )}
            {seccion === 'votaciones' && (
              <MisVotaciones
                alVerDebate={(id) => {
                  establecerDebateParaAbrir(id);
                  establecerSeccion('participar');
                }}
                alVerPropuesta={(id) => {
                  establecerPropuestaParaAbrir(id);
                  establecerSeccion('participar');
                }}
              />
            )}
            {seccion === 'crear' && (
              <>
                <p className="sobretitulo">Nueva participación</p>
                <h1>Compartí una iniciativa</h1>
                <div className="acciones-creacion" aria-label="Elegir tipo de contenido">
                  <button className="boton" type="button" aria-pressed={tipoCreacion === 'PROPUESTA'} onClick={() => establecerTipoCreacion('PROPUESTA')}>Crear propuesta</button>
                  <button className="boton boton-debate" type="button" aria-pressed={tipoCreacion === 'DEBATE'} onClick={() => establecerTipoCreacion('DEBATE')}>Crear debate</button>
                </div>
                {tipoCreacion === 'PROPUESTA' && <CrearPropuesta />}
                {tipoCreacion === 'DEBATE' && <CrearDebate />}
                {!tipoCreacion && <p className="ayuda">Elegí qué contenido querés crear.</p>}
              </>
            )}
            {seccion === 'perfil' && (
              <>
                <p className="sobretitulo">Tu cuenta</p>
                <h1>Mi perfil</h1>
                <article className="tarjeta">
                  <p><strong>Correo:</strong> {sesion.sub}</p>
                  <p><strong>Rol:</strong> Ciudadano</p>
                  <p>Estado de verificación: {estadoVerificacion?.estadoVerificacion ?? 'Consultando…'}</p>
                  {estadoVerificacion?.estadoVerificacion === 'RECHAZADO' && estadoVerificacion.motivoRechazo && (
                    <p>Motivo informado: {estadoVerificacion.motivoRechazo}</p>
                  )}
                  {estadoVerificacion?.estadoVerificacion === 'PENDIENTE' && (
                    <p>Tu solicitud está siendo revisada. Podés consultar el contenido, pero todavía no votar.</p>
                  )}
                  {estadoVerificacion?.estadoVerificacion === 'VERIFICADO' && <p>Tu cuenta está verificada y habilitada para votar.</p>}
                </article>
              </>
            )}
          </section>
        )}
      </main>
      <TemporizadorSesion activo={Boolean(sesion)} />
      <footer className="pie">AlmaVota · Una comunidad que decide en conjunto</footer>
    </div>
  );
}
