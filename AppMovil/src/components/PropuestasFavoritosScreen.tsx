import { useEffect, useRef, useState } from 'react';

import {
  ActivityIndicator,
  FlatList,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';

import {
  obtenerFavoritos,
  guardarFavorito,
  quitarFavorito,
} from '../services/favoritosService';

import {
  obtenerPropuestas,
  type Propuesta,
} from '../services/propuestasService';

import {
  cerrarSesionMovil,
  iniciarSesionMovil,
  obtenerSesionMovil,
  votarPropuestaMovil,
} from '../services/autenticacionService';

export function PropuestasFavoritosScreen() {
  const [propuestas, setPropuestas] = useState<Propuesta[]>([]);
  const [favoritos, setFavoritos] = useState<number[]>([]);
  const [mostrarFavoritos, setMostrarFavoritos] = useState(false);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [mensaje, setMensaje] = useState('');
  const [emailSesion, setEmailSesion] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [cargandoSesion, setCargandoSesion] = useState(true);
  const [votos, setVotos] = useState<Record<number, string>>({});
  const [votandoId, setVotandoId] = useState<number | null>(null);
  const votoEnCurso = useRef(false);

  useEffect(() => {
    async function cargarDatos() {
      try {
        setCargando(true);
        setError('');

        const [listaPropuestas, listaFavoritos] = await Promise.all([
          obtenerPropuestas(),
          obtenerFavoritos(),
        ]);

        setPropuestas(listaPropuestas);
        setFavoritos(listaFavoritos);
      } catch (e) {
        setError(
          e instanceof Error
            ? e.message
            : 'Ocurrió un error al cargar los datos.'
        );
      } finally {
        setCargando(false);
      }
    }

    cargarDatos();
  }, []);

  useEffect(() => {
    obtenerSesionMovil()
      .then((sesion) => setEmailSesion(sesion?.email ?? ''))
      .catch((fallo: Error) => setError(fallo.message))
      .finally(() => setCargandoSesion(false));
  }, []);

  async function ingresar() {
    try {
      setError('');
      const correo = await iniciarSesionMovil(email, password);
      setEmailSesion(correo);
      setPassword('');
    } catch (fallo) {
      setError(fallo instanceof Error ? fallo.message : 'No se pudo iniciar sesión.');
    }
  }

  async function salir() {
    try {
      await cerrarSesionMovil();
      setEmailSesion('');
      setVotos({});
      setMensaje('Se cerró la sesión.');
    } catch (fallo) {
      setError(fallo instanceof Error ? fallo.message : 'No se pudo cerrar la sesión.');
    }
  }

  async function emitirVoto(propuesta: Propuesta, voto: 'A_FAVOR' | 'EN_CONTRA') {
    if (votoEnCurso.current) return;
    votoEnCurso.current = true;
    setVotandoId(propuesta.idPropuesta);
    try {
      setError('');
      const confirmacion = await votarPropuestaMovil(propuesta.idPropuesta, voto);
      setVotos((actuales) => ({ ...actuales, [propuesta.idPropuesta]: voto }));
      setMensaje(confirmacion.mensaje);
    } catch (fallo) {
      setError(fallo instanceof Error ? fallo.message : 'No se pudo registrar el voto.');
    } finally {
      votoEnCurso.current = false;
      setVotandoId(null);
    }
  }

  async function cambiarFavorito(id: number) {
    try {
      setMensaje('');

      if (favoritos.includes(id)) {
        await quitarFavorito(id);

        setFavoritos((actuales) =>
          actuales.filter((favoritoId) => favoritoId !== id)
        );

        setMensaje('Propuesta quitada de favoritos.');
      } else {
        await guardarFavorito(id);

        setFavoritos((actuales) =>
          actuales.includes(id) ? actuales : [...actuales, id]
        );

        setMensaje('¡Propuesta guardada en favoritos!');
      }
    } catch (fallo) {
      setMensaje(
        fallo instanceof Error ? fallo.message : 'No se pudo actualizar la lista de favoritos.'
      );
    }
  }

  const propuestasVisibles = propuestas.filter((propuesta) => {
    return !mostrarFavoritos || favoritos.includes(propuesta.idPropuesta);
  });

  if (cargando) {
    return (
      <View style={estilos.centrado}>
        <ActivityIndicator size="large" color="#176B58" />
        <Text>Cargando propuestas...</Text>
      </View>
    );
  }

  return (
    <View style={estilos.contenedor}>
      <Text style={estilos.titulo}>Almavota</Text>
      <Text style={estilos.subtitulo}>Participación ciudadana</Text>

      <View style={estilos.seccionSesion}>
        {emailSesion ? (
          <>
            <Text style={estilos.etiqueta}>Sesión ciudadana: {emailSesion}</Text>
            <Pressable accessibilityRole="button" style={estilos.botonSecundario} onPress={salir}>
              <Text style={estilos.textoBotonSecundario}>Cerrar sesión</Text>
            </Pressable>
          </>
        ) : (
          <>
            <Text style={estilos.etiqueta}>Ingresá para emitir tu voto</Text>
            <TextInput
              accessibilityLabel="Correo electrónico"
              autoCapitalize="none"
              autoComplete="email"
              keyboardType="email-address"
              placeholder="Correo electrónico"
              style={estilos.campo}
              value={email}
              onChangeText={setEmail}
            />
            <TextInput
              accessibilityLabel="Contraseña"
              autoComplete="current-password"
              placeholder="Contraseña"
              secureTextEntry
              style={estilos.campo}
              value={password}
              onChangeText={setPassword}
            />
            <Pressable
              accessibilityRole="button"
              style={estilos.botonPrimario}
              onPress={ingresar}
              disabled={cargandoSesion}
            >
              <Text style={estilos.textoBotonPrimario}>
                {cargandoSesion ? 'Verificando sesión...' : 'Iniciar sesión'}
              </Text>
            </Pressable>
          </>
        )}
      </View>

      <View style={estilos.botones}>
        <Pressable
          style={[
            estilos.botonPestana,
            !mostrarFavoritos && estilos.botonActivo,
          ]}
          onPress={() => {
            setMostrarFavoritos(false);
            setMensaje('');
          }}
        >
          <Text style={estilos.textoBoton}>Propuestas</Text>
        </Pressable>

        <Pressable
          style={[
            estilos.botonPestana,
            mostrarFavoritos && estilos.botonActivo,
          ]}
          onPress={() => {
            setMostrarFavoritos(true);
            setMensaje('');
          }}
        >
          <Text style={estilos.textoBoton}>
            ♥ Mis favoritos ({favoritos.length})
          </Text>
        </Pressable>
      </View>

      {!!mensaje && <Text style={estilos.mensaje}>{mensaje}</Text>}

      {!!error && <Text style={estilos.error}>{error}</Text>}

      <FlatList
        data={propuestasVisibles}
        keyExtractor={(item) => String(item.idPropuesta)}
        contentContainerStyle={estilos.lista}
        ListEmptyComponent={
          <Text style={estilos.vacio}>
            {mostrarFavoritos
              ? 'Todavía no guardaste propuestas favoritas.'
              : 'No hay propuestas disponibles.'}
          </Text>
        }
        renderItem={({ item }) => {
            const esFavorita = favoritos.includes(item.idPropuesta);

            return (
              <View style={estilos.tarjeta}>
                <Text style={estilos.estado}>{item.estado}</Text>

                <Text style={estilos.tituloTarjeta}>
                  {item.titulo}
                </Text>

                <Text style={estilos.descripcion}>
                  {item.descripcion}
                </Text>

                <Pressable
                  style={[
                    estilos.botonFavorito,
                    esFavorita && estilos.botonQuitar,
                  ]}
                  onPress={() => cambiarFavorito(item.idPropuesta)}
                >
                  <Text style={estilos.textoFavorito}>
                    {esFavorita
                      ? '♥ Quitar de favoritos'
                      : '♡ Agregar a favoritos'}
                  </Text>
                </Pressable>

                {emailSesion && !votos[item.idPropuesta] && (
                  <View style={estilos.accionesVoto}>
                    <Pressable
                      accessibilityRole="button"
                      disabled={votandoId !== null}
                      style={estilos.botonVoto}
                      onPress={() => emitirVoto(item, 'A_FAVOR')}
                    >
                      <Text style={estilos.textoBotonPrimario}>
                        {votandoId === item.idPropuesta ? 'Registrando voto...' : 'Votar a favor'}
                      </Text>
                    </Pressable>
                    <Pressable
                      accessibilityRole="button"
                      disabled={votandoId !== null}
                      style={estilos.botonVotoSecundario}
                      onPress={() => emitirVoto(item, 'EN_CONTRA')}
                    >
                      <Text style={estilos.textoFavorito}>Votar en contra</Text>
                    </Pressable>
                  </View>
                )}

                {votos[item.idPropuesta] && (
                  <Text style={[estilos.mensaje, { marginTop: 8 }]}>Voto emitido: {votos[item.idPropuesta]}</Text>
                )}
              </View>
            );
        }}
      />
    </View>
  );
}

const estilos = StyleSheet.create({
  contenedor: {
    flex: 1,
    backgroundColor: '#F4F7F6',
    paddingTop: 48,
    paddingHorizontal: 18,
  },
  centrado: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    gap: 12,
  },
  titulo: {
    fontSize: 28,
    fontWeight: 'bold',
    color: '#176B58',
  },
  subtitulo: {
    fontSize: 15,
    color: '#53635E',
    marginTop: 4,
    marginBottom: 20,
  },
  botones: {
    flexDirection: 'row',
    gap: 8,
    marginBottom: 12,
  },
  botonPestana: {
    flex: 1,
    padding: 12,
    borderRadius: 10,
    backgroundColor: '#E0E9E5',
    alignItems: 'center',
  },
  botonActivo: {
    backgroundColor: '#B8D9CD',
    borderWidth: 1,
    borderColor: '#176B58',
  },
  textoBoton: {
    fontWeight: '600',
    color: '#173D32',
  },
  lista: {
    paddingBottom: 24,
  },
  tarjeta: {
    backgroundColor: '#FFFFFF',
    padding: 16,
    borderRadius: 14,
    marginBottom: 14,
    borderWidth: 1,
    borderColor: '#E1E8E4',
  },
  estado: {
    color: '#176B58',
    fontSize: 12,
    fontWeight: 'bold',
    marginBottom: 8,
  },
  tituloTarjeta: {
    fontSize: 18,
    fontWeight: 'bold',
    color: '#20312B',
    marginBottom: 8,
  },
  descripcion: {
    color: '#53635E',
    lineHeight: 21,
    marginBottom: 16,
  },
  botonFavorito: {
    backgroundColor: '#E0F0E9',
    padding: 12,
    borderRadius: 9,
    alignItems: 'center',
  },
  botonQuitar: {
    backgroundColor: '#F9E6E8',
  },
  textoFavorito: {
    fontWeight: '600',
    color: '#176B58',
  },
  mensaje: {
    marginBottom: 12,
    color: '#176B58',
  },
  error: {
    color: '#B42318',
    marginBottom: 12,
  },
  vacio: {
    color: '#53635E',
    textAlign: 'center',
    marginTop: 30,
  },
  etiqueta: {
    color: '#173D32',
    fontWeight: '700',
  },
  botonPrimario: {
    alignSelf: 'flex-start',
    padding: 10,
    borderRadius: 8,
    backgroundColor: '#176B58',
  },
  textoBotonPrimario: {
    color: '#FFFFFF',
    fontWeight: '700',
  },
  botonSecundario: {
    marginTop: 8,
    padding: 10,
    borderRadius: 8,
    alignItems: 'center',
    backgroundColor: '#EEF6F1',
  },
  textoBotonSecundario: {
    fontWeight: '600',
    color: '#176B58',
  },
  seccionSesion: {
    padding: 14,
    marginBottom: 14,
    borderRadius: 12,
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#E1E8E4',
    gap: 8,
  },
  campo: {
    padding: 11,
    borderRadius: 8,
    borderColor: '#C9D8D0',
    borderWidth: 1,
    backgroundColor: '#FFFFFF',
  },
  accionesVoto: {
    flexDirection: 'row',
    gap: 8,
    marginTop: 8,
  },
  botonVoto: {
    flex: 1,
    padding: 10,
    borderRadius: 8,
    alignItems: 'center',
    backgroundColor: '#176B58',
  },
  botonVotoSecundario: {
    flex: 1,
    padding: 10,
    borderRadius: 8,
    alignItems: 'center',
    backgroundColor: '#EEF6F1',
  },
});