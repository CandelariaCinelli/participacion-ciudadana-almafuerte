import { useEffect, useState } from 'react';
import { solicitarAuditoria } from '../servicios/apiAuditoria';
import HistorialCambios, { type RegistroCambio as Cambio } from './HistorialCambios';

export default function HistorialPropuesta({ id, tipo = 'propuestas' }: { id: number; tipo?: 'propuestas' | 'debates' }) {
  const [cambios, establecerCambios] = useState<Cambio[]>([]);
  const [error, establecerError] = useState('');
  const [cargando, establecerCargando] = useState(true);

  useEffect(() => {
    let vigente = true;
    const controlador = new AbortController();
    solicitarAuditoria(    `/${tipo}/${id}/historial`, controlador.signal)
      .then(async (respuesta) => {
            if (!respuesta.ok) throw new Error(`No se pudo consultar el historial ${tipo === 'debates' ? 'del debate' : 'de la propuesta'}.`);
        return await respuesta.json() as Cambio[];
      })
      .then((registros) => {
        if (vigente) establecerCambios(registros);
      })
      .catch((fallo: Error) => {
        if (vigente && fallo.name !== 'AbortError') establecerError(fallo.message);
      })
      .finally(() => {
        if (vigente) establecerCargando(false);
      });
    return () => {
      vigente = false;
      controlador.abort();
    };
  }, [id, tipo]);

  return (
    <section aria-label="Historial de modificaciones">
      <h3>Historial de modificaciones</h3>
      {cargando && <p role="status">Cargando historial…</p>}
      {error && <p className="mensaje error" role="alert">{error}</p>}
      <HistorialCambios registros={cambios} />
      {!cargando && !error && !cambios.length && <p>No hay modificaciones registradas.</p>}
    </section>
  );
}
