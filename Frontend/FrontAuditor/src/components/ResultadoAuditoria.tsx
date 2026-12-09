import { useEffect, useState } from 'react';
import Icono from './Icono';
import { solicitarAuditoria } from '../servicios/apiAuditoria';

interface Resultado {
  idContenido: number;
  tipoContenido: string;
  titulo: string;
  totalVotos: number;
  resultados: { voto: 'A_FAVOR' | 'EN_CONTRA'; cantidadVotos: number; porcentaje: number }[];
}

interface Consistencia {
  participaciones: number;
  votosAnonimos: number;
  consistente: boolean;
}

interface Propiedades {
  tipo: 'propuestas' | 'debates';
  id: number;
  titulo: string;
}

/** Presenta resultados agregados, sin exponer elecciones individuales ni marcas de tiempo. */
export default function ResultadoAuditoria({ tipo, id, titulo }: Propiedades) {
  const [resultado, establecerResultado] = useState<Resultado | null>(null);
  const [consistencia, establecerConsistencia] = useState<Consistencia | null>(null);
  const [cargando, establecerCargando] = useState(true);
  const [error, establecerError] = useState('');
  const [intento, establecerIntento] = useState(0);

  useEffect(() => {
    let vigente = true;
    const controlador = new AbortController();
    const ruta = `/resultados/auditor/${tipo}/${id}`;
    const rutas = [
      solicitarAuditoria(ruta, controlador.signal),
      solicitarAuditoria(`${ruta}/consistencia`, controlador.signal),
    ];
    Promise.all(rutas)
      .then(async (respuestas) => {
        if (respuestas.some((respuesta) => !respuesta.ok)) {
          throw new Error('No se pudieron cargar los resultados agregados.');
        }
        const datos = await respuestas[0].json() as Resultado;
        const datosConsistencia = respuestas[1]
          ? await respuestas[1].json() as Consistencia
          : null;
        if (vigente) {
          establecerResultado(datos);
          establecerConsistencia(datosConsistencia);
          establecerError('');
        }
      })
      .catch((fallo: Error) => {
        if (vigente && fallo.name !== 'AbortError') {
          establecerError('No fue posible consultar los resultados. Intentá nuevamente.');
        }
      })
      .finally(() => {
        if (vigente) establecerCargando(false);
      });

    return () => {
      vigente = false;
      controlador.abort();
    };
  }, [tipo, id, intento]);

  function descargarReporte() {
    if (!resultado) return;
    const filas = [
      ['contenido', titulo],
      ['opcion', 'cantidad', 'porcentaje'],
      ...resultado.resultados.map((fila) => [fila.voto, fila.cantidadVotos, fila.porcentaje]),
      ['total', resultado.totalVotos],
      ...(consistencia
        ? [
            ['participaciones', consistencia.participaciones],
            ['votos_anonimos', consistencia.votosAnonimos],
            ['consistente', consistencia.consistente],
          ]
        : []),
    ];
    const csv = '\uFEFF' + filas
      .map((fila) => fila.map((valor) => `"${String(valor ?? '').replaceAll('"', '""')}"`).join(','))
      .join('\r\n');
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }));
    const enlace = document.createElement('a');
    enlace.href = url;
    enlace.download = `auditoria-${tipo}-${id}-agregada.csv`;
    document.body.appendChild(enlace);
    enlace.click();
    enlace.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  const favor = resultado?.resultados.find((fila) => fila.voto === 'A_FAVOR');
  const contra = resultado?.resultados.find((fila) => fila.voto === 'EN_CONTRA');
  const total = resultado?.totalVotos ?? 0;
  const cantidadFavor = favor?.cantidadVotos ?? 0;
  const cantidadContra = contra?.cantidadVotos ?? 0;

  return (
    <section className="reporte-auditoria" aria-labelledby="titulo-reporte-auditoria">
      <div className="encabezado-reporte">
        <div>
          <p className="eyebrow">Resultados agregados · {tipo === 'propuestas' ? 'Propuesta' : 'Debate'} #{id}</p>
          <h3 id="titulo-reporte-auditoria">{titulo}</h3>
        </div>
        <button className="boton" type="button" onClick={descargarReporte} disabled={cargando || !resultado}>
          <Icono nombre="descargar" /> Descargar resumen CSV
        </button>
      </div>
      {cargando && <p role="status">Consultando resultados…</p>}
      {error && (
        <div className="mensaje error" role="alert">
          <p>{error}</p>
          <button className="boton secundario" type="button" onClick={() => {
            establecerCargando(true);
            establecerIntento((actual) => actual + 1);
          }}>Reintentar</button>
        </div>
      )}
      {resultado && (
        <>
          <div className="resumen-votos">
            <p><strong>{total}</strong><span>votos registrados</span></p>
            <p><strong>{cantidadFavor}</strong><span>a favor</span></p>
            <p><strong>{cantidadContra}</strong><span>en contra</span></p>
          </div>
          <div className="grafico-votos" role="img" aria-label={`De ${total} votos: ${cantidadFavor} a favor, ${cantidadContra} en contra.`}>
            <div className="fila-grafico">
              <span>A favor</span>
              <div className="pista-grafico"><i className="barra-favor" style={{ width: `${favor?.porcentaje ?? 0}%` }} /></div>
              <strong>{cantidadFavor} · {(favor?.porcentaje ?? 0).toFixed(1)}%</strong>
            </div>
            <div className="fila-grafico">
              <span>En contra</span>
              <div className="pista-grafico"><i className="barra-contra" style={{ width: `${contra?.porcentaje ?? 0}%` }} /></div>
              <strong>{cantidadContra} · {(contra?.porcentaje ?? 0).toFixed(1)}%</strong>
            </div>
          </div>
          {consistencia && (
            <p className={consistencia.consistente ? 'mensaje' : 'mensaje error'} role="status">
              {consistencia.consistente
                ? `Consistencia confirmada: ${consistencia.participaciones} participaciones y votos anónimos.`
                : `Inconsistencia: ${consistencia.participaciones} participaciones y ${consistencia.votosAnonimos} votos anónimos.`}
            </p>
          )}
          <p>La auditoría muestra solo datos agregados; no expone elecciones individuales ni su asociación con personas.</p>
        </>
      )}
    </section>
  );
}
