
export interface Propuesta {
  idPropuesta: number;
  id_propuesta?: number;
  titulo: string;
  descripcion: string;
  estado: string;
}

const URL_API_CONFIGURADA = process.env.EXPO_PUBLIC_API_URL?.trim();

export function obtenerUrlApi(): string {
  if (!URL_API_CONFIGURADA) {
    throw new Error(
      'Configurá EXPO_PUBLIC_API_URL con la URL accesible del backend Spring Boot.'
    );
  }
  return URL_API_CONFIGURADA.replace(/\/+$/, '');
}

export async function obtenerPropuestas(): Promise<Propuesta[]> {
  const respuesta = await fetch(`${obtenerUrlApi()}/propuestas/traer`);

  if (!respuesta.ok) {
    throw new Error(
      `No se pudieron obtener las propuestas. Estado: ${respuesta.status}`
    );
  }

  const propuestas = await respuesta.json() as Propuesta[];
  return propuestas.map((propuesta) => {
    const idPropuesta = propuesta.idPropuesta ?? propuesta.id_propuesta;
    if (typeof idPropuesta !== 'number') {
      throw new Error('El backend devolvió una propuesta sin identificador.');
    }
    return { ...propuesta, idPropuesta };
  });
}
