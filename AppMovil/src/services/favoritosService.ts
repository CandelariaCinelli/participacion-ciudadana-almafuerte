
import AsyncStorage from '@react-native-async-storage/async-storage';

const CLAVE_FAVORITOS = '@almavota/favoritos';

export async function obtenerFavoritos(): Promise<number[]> {
  const favoritosGuardados = await AsyncStorage.getItem(CLAVE_FAVORITOS);

  if (!favoritosGuardados) {
    return [];
  }

  const favoritos: unknown = JSON.parse(favoritosGuardados);
  if (!Array.isArray(favoritos) || !favoritos.every((id) => Number.isInteger(id))) {
    throw new Error('La lista local de favoritos tiene un formato inválido.');
  }
  return favoritos as number[];
}

export async function guardarFavorito(idPropuesta: number): Promise<void> {
  const favoritos = await obtenerFavoritos();

  if (!favoritos.includes(idPropuesta)) {
    favoritos.push(idPropuesta);

    await AsyncStorage.setItem(
      CLAVE_FAVORITOS,
      JSON.stringify(favoritos)
    );
  }
}

export async function quitarFavorito(idPropuesta: number): Promise<void> {
  const favoritos = await obtenerFavoritos();

  const favoritosActualizados = favoritos.filter(
    (id) => id !== idPropuesta
  );

  await AsyncStorage.setItem(
    CLAVE_FAVORITOS,
    JSON.stringify(favoritosActualizados)
  );
}
