import { useEffect, useState } from 'react';
import { cargarResultado } from '../servicios/apiParticipacion';
import type { ResultadoVotacion, TipoContenido } from '../servicios/apiParticipacion';

const INTERVALO_ACTUALIZACION = 30_000;

/** Muestra el resumen público agregado y lo refresca mientras se consulta el detalle. */
export default function ResultadosVotacion({ id, tipo }: { id: number; tipo: TipoContenido }) {
  const [resultado, establecerResultado] = useState<ResultadoVotacion | null>(null);
  const [cargando, establecerCargando] = useState(true);
  const [error, establecerError] = useState('');
  const [intento, establecerIntento] = useState(0);

  useEffect(() => {
    let vigente = true;
    let temporizador: number | undefined;
    const controlador = new AbortController();

    async function consultar() {
      try {
        const datos = await cargarResultado(tipo, id, controlador.signal);
        if (vigente) {
          establecerResultado(datos);
          establecerError('');
        }
      } catch (fallo) {
        if (vigente) establecerError(fallo instanceof Error ? fallo.message : 'No se pudieron consultar los resultados.');
      } finally {
        if (vigente) {
          establecerCargando(false);
          temporizador = window.setTimeout(() => void consultar(), INTERVALO_ACTUALIZACION);
        }
      }
    }

    void consultar();
    return () => {
      vigente = false;
      controlador.abort();
      if (temporizador !== undefined) window.clearTimeout(temporizador);
    };
  }, [id, intento, tipo]);

  if (cargando && !resultado) return <p className="resultado-carga" role="status">Cargando resultados…</p>;
  if (!resultado && error) return (
    <div className="resultado-error" role="alert">
      <p>{error}</p>
      <button type="button" onClick={() => { establecerCargando(true); establecerIntento((actual) => actual + 1); }}>Reintentar</button>
    </div>
  );
  if (!resultado) return null;

  const favor = resultado.resultados.find((fila) => fila.voto === 'A_FAVOR');
  const contra = resultado.resultados.find((fila) => fila.voto === 'EN_CONTRA');
  const cantidadFavor = favor?.cantidadVotos ?? 0;
  const cantidadContra = contra?.cantidadVotos ?? 0;
  const porcentajeFavor = favor?.porcentaje ?? 0;
  const porcentajeContra = contra?.porcentaje ?? 0;

  return (
    <section className="resultados-votacion" aria-labelledby={`titulo-resultados-${tipo}-${id}`}>
      <h3 id={`titulo-resultados-${tipo}-${id}`}>Resultados de la votación</h3>
      {error && <p className="resultado-error" role="status">{error} Se muestran los últimos datos recibidos.</p>}
      {resultado.totalVotos === 0 ? (
        <p className="resultado-vacio">Todavía no hay votos registrados.</p>
      ) : (
        <div className="grafico-resultados" role="img" aria-label={`De ${resultado.totalVotos} votos: ${cantidadFavor} a favor, ${porcentajeFavor.toFixed(1)}%; ${cantidadContra} en contra, ${porcentajeContra.toFixed(1)}%.`}>
          <div className="fila-resultado">
            <span>A favor</span>
            <div className="pista-resultado"><i className="barra-resultado-favor" style={{ width: `${porcentajeFavor}%` }} /></div>
            <strong>{cantidadFavor} · {porcentajeFavor.toFixed(1)}%</strong>
          </div>
          <div className="fila-resultado">
            <span>En contra</span>
            <div className="pista-resultado"><i className="barra-resultado-contra" style={{ width: `${porcentajeContra}%` }} /></div>
            <strong>{cantidadContra} · {porcentajeContra.toFixed(1)}%</strong>
          </div>
          <p className="total-resultados">Total: {resultado.totalVotos} {resultado.totalVotos === 1 ? 'voto' : 'votos'}</p>
        </div>
      )}
    </section>
  );
}
