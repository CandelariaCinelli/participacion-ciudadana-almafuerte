export interface RegistroCambio {
  fechaHora: string;
  responsable: string;
  accion: string;
  cambiosJson: string;
}

interface CambioCampo {
  campo: string;
  anterior: string | null;
  nuevo: string | null;
}

const ETIQUETAS: Record<string, string> = {
  titulo: 'Título',
  descripcion: 'Descripción',
  categoria: 'Categoría',
  estado: 'Estado',
  imagenes: 'Imagen',
  adjuntos: 'Documento adjunto',
  fechaCreacion: 'Fecha de creación',
};

const ACCIONES: Record<string, string> = {
  CREACION: 'Publicación',
  MODIFICACION: 'Edición',
  CAMBIO_ESTADO: 'Cambio de estado',
};

const ESTADOS: Record<string, string> = {
  PENDIENTE: 'Pendiente',
  EN_PROGRESO: 'En progreso',
  TERMINADO: 'Terminado',
};

function formatearValor(campo: string, valor: unknown): string | null {
  if (valor === null || valor === undefined) return null;
  const texto = String(valor).trim();
  if (campo === 'imagenes' || campo === 'adjuntos') {
    const elementos = texto.replace(/^\[|\]$/g, '').split(',').map((item) => item.trim()).filter(Boolean);
    if (!elementos.length) return null;
    if (campo === 'adjuntos') return elementos.join(', ');
    return elementos.length === 1 ? '1 imagen' : `${elementos.length} imágenes`;
  }
  if (campo === 'estado') return ESTADOS[texto] ?? texto;
  if (campo === 'categoria') return texto.charAt(0) + texto.slice(1).toLocaleLowerCase();
  if (campo === 'fechaCreacion') {
    const fecha = new Date(texto);
    return Number.isNaN(fecha.getTime()) ? texto : fecha.toLocaleString();
  }
  return texto || null;
}

/** Convierte el JSON de auditoría en campos legibles; solo se muestran campos conocidos. */
function interpretarCambios(cambiosJson: string): CambioCampo[] {
  try {
    const datos = JSON.parse(cambiosJson) as Record<string, { anterior?: unknown; nuevo?: unknown }>;
    return Object.entries(datos)
      .filter(([campo]) => campo in ETIQUETAS)
      .map(([campo, valores]) => ({
        campo,
        anterior: formatearValor(campo, valores?.anterior),
        nuevo: formatearValor(campo, valores?.nuevo),
      }));
  } catch {
    return [];
  }
}

export default function HistorialCambios({ registros }: { registros: RegistroCambio[] }) {
  return (
    <div className="historial-cambios">
      {registros.map((registro, indice) => {
        const campos = interpretarCambios(registro.cambiosJson);
        const inicial = registro.accion === 'CREACION';
        const fecha = new Date(registro.fechaHora);
        return (
          <article className="historial-tarjeta" key={`${registro.fechaHora}-${indice}`}>
            <header>
              <strong>{ACCIONES[registro.accion] ?? 'Modificación'}</strong>
              <time dateTime={registro.fechaHora}>
                {Number.isNaN(fecha.getTime()) ? 'Fecha no disponible' : fecha.toLocaleString()}
              </time>
            </header>
            <p className="historial-responsable">Responsable: {registro.responsable || 'No registrado'}</p>
            {inicial && <p className="historial-nota">Información inicial de la publicación.</p>}
            {campos.length === 0 && !inicial && <p className="historial-nota">Se registró una modificación.</p>}
            {campos.map((campo) => (
              <section className="historial-campo" key={campo.campo}>
                <h4>{ETIQUETAS[campo.campo]}</h4>
                {!inicial && (
                  <div>
                    <span>Valor anterior</span>
                    <p>{campo.anterior ?? 'Sin valor'}</p>
                  </div>
                )}
                <div>
                  <span>{inicial ? 'Valor publicado' : 'Valor nuevo'}</span>
                  <p>{campo.nuevo ?? 'Sin valor'}</p>
                </div>
              </section>
            ))}
          </article>
        );
      })}
    </div>
  );
}
