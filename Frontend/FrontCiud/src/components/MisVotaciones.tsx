import { useEffect, useState } from 'react';
import { claseCategoria } from '../categorias';
import { cargarMisParticipaciones } from '../servicios/apiParticipacion';
import type { ParticipacionCiudadana } from '../servicios/apiParticipacion';

type FiltroTipo = 'TODAS' | 'PROPUESTA' | 'DEBATE';

interface Propiedades {
  alVerPropuesta: (id: number) => void;
  alVerDebate: (id: number) => void;
}

export default function MisVotaciones({ alVerPropuesta, alVerDebate }: Propiedades) {
  const [participaciones, establecerParticipaciones] = useState<ParticipacionCiudadana[]>([]);
  const [filtro, establecerFiltro] = useState<FiltroTipo>('TODAS');
  const [cargando, establecerCargando] = useState(true);
  const [error, establecerError] = useState('');

  useEffect(() => {
    let vigente = true;
    cargarMisParticipaciones()
      .then((datos) => {
        if (vigente) establecerParticipaciones(datos);
      })
      .catch((fallo: Error) => {
        if (vigente) establecerError(fallo.message);
      })
      .finally(() => {
        if (vigente) establecerCargando(false);
      });
    return () => {
      vigente = false;
    };
  }, []);

  const visibles = participaciones.filter((participacion) => filtro === 'TODAS' || participacion.tipoContenido === filtro);

  return (
    <section aria-labelledby="titulo-mis-votaciones">
      <p className="sobretitulo">Tu participación</p>
      <h1 id="titulo-mis-votaciones">Mis votaciones</h1>
      <p className="bajada">Consultá las propuestas y los debates en los que participaste. Esta lista no muestra la opción que elegiste.</p>
      <label className="filtro-categoria" htmlFor="filtro-tipo-votaciones">
        Filtrar por tipo
        <select
          id="filtro-tipo-votaciones"
          value={filtro}
          onChange={(evento) => establecerFiltro(evento.target.value as FiltroTipo)}
        >
          <option value="TODAS">Todas</option>
          <option value="PROPUESTA">Propuestas</option>
          <option value="DEBATE">Debates</option>
        </select>
      </label>
      {cargando && <p role="status">Cargando tus participaciones…</p>}
      {error && <p className="aviso aviso-error" role="alert">{error}</p>}
      {!cargando && !error && !participaciones.length && (
        <p className="aviso">Todavía no participaste en ninguna votación. Explorá las propuestas y los debates disponibles para comenzar.</p>
      )}
      {!cargando && !error && !!participaciones.length && !visibles.length && (
        <p className="aviso">No hay participaciones de este tipo.</p>
      )}
      <div className="rejilla-contenido">
        {visibles.map((participacion) => {
          const esPropuesta = participacion.tipoContenido === 'PROPUESTA';
          return (
            <article className="tarjeta" key={`${participacion.tipoContenido}-${participacion.idContenido}`}>
              <span className={`etiqueta-tipo tipo-${esPropuesta ? 'propuesta' : 'debate'}`}>
                {esPropuesta ? 'Propuesta' : 'Debate'}
              </span>
              {esPropuesta && (
                <span className={`etiqueta-categoria categoria-${claseCategoria(participacion.categoria)}`}>
                  {etiquetaCategoria(participacion.categoria)}
                </span>
              )}
              <h2>{participacion.titulo}</h2>
              <p>Participación registrada · {formatearFecha(participacion.fechaParticipacion)}</p>
              <p>Estado {esPropuesta ? 'de la propuesta' : 'del debate'}: <span className={`estado estado-${normalizarEstado(participacion.estado)}`}>{etiquetaEstado(participacion.estado)}</span></p>
              <button
                className="boton"
                type="button"
                onClick={() => (esPropuesta ? alVerPropuesta : alVerDebate)(participacion.idContenido)}
              >
                {esPropuesta ? 'Ver propuesta' : 'Ver debate'}
              </button>
            </article>
          );
        })}
      </div>
    </section>
  );
}

function formatearFecha(fecha: string): string {
  const valor = new Date(fecha);
  return Number.isNaN(valor.getTime()) ? 'Fecha no disponible' : valor.toLocaleString();
}

function etiquetaCategoria(categoria?: string | null): string {
  const etiquetas: Record<string, string> = {
    GENERAL: 'General',
    SALUD: 'Salud',
    EDUCACION: 'Educación',
    MEDIO_AMBIENTE: 'Medio ambiente',
    INFRAESTRUCTURA: 'Infraestructura',
  };
  return categoria ? etiquetas[categoria] ?? categoria : 'Sin categoría';
}

function etiquetaEstado(estado?: string): string {
  if (estado === 'PENDIENTE') return 'Pendiente';
  if (estado === 'TERMINADO') return 'Terminado';
  return 'En progreso';
}

function normalizarEstado(estado?: string): string {
  return (estado ?? 'EN_PROGRESO').toLowerCase().replaceAll('_', '-');
}
