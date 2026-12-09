# AppMovil

Aplicación móvil de AlmaVota para consultar propuestas y administrarlas como favoritas. La autenticación ciudadana y la emisión de votos existentes se conservan; las notificaciones no forman parte de la aplicación.

## Tecnologías

- React Native y TypeScript.
- Expo SDK 58 y Expo Router.
- AsyncStorage para persistir favoritos en el dispositivo.
- Expo SecureStore para conservar el token de sesión ciudadana.
- API REST de Spring Boot para consultar propuestas, iniciar sesión y emitir votos.

## Requisitos previos

- Node.js 22.12 o superior y npm.
- Android con Expo Go instalado para probar en un celular físico.
- Backend Spring Boot activo y accesible desde el dispositivo.
- Celular y computadora en una red que permita al celular conectarse a la API, o una URL de backend accesible desde ambos.

## Instalación

Desde esta carpeta:

```powershell
npm install
```

## Configuración del backend

Antes de iniciar Expo, configurá `EXPO_PUBLIC_API_URL` con la URL base de Spring Boot. En PowerShell:

```powershell
$env:EXPO_PUBLIC_API_URL = "http://<host-accesible-desde-el-celular>:8080"
```

No uses `localhost` ni una IP personal fija en el código: desde un celular, `localhost` apunta al propio teléfono. Reemplazá el host de ejemplo por una dirección accesible en tu entorno. No guardes URLs privadas ni credenciales en archivos versionados.

La aplicación obtiene las propuestas desde `GET /propuestas/traer`; el inicio de sesión usa `POST /auth/login` y la votación, si corresponde, `POST /votos/propuesta`. Los favoritos no requieren conexión ni inicio de sesión.

## Ejecución con Expo

Con `EXPO_PUBLIC_API_URL` definida en la misma terminal:

```powershell
npx expo start
```

Escaneá el QR con Expo Go. Para Android, la computadora y el teléfono deben poder comunicarse por la red local; verificá también que el firewall permita el acceso al puerto del backend. La URL de la API debe ser accesible desde el teléfono, además de la URL de Metro.

## Favoritos

- En «Propuestas», se pueden agregar o quitar propuestas de favoritos.
- «Mis favoritos» filtra las propuestas guardadas.
- AsyncStorage conserva los identificadores localmente al cerrar y volver a abrir la aplicación.
- Los favoritos son locales a la instalación/dispositivo: no se sincronizan con Spring Boot ni entre dispositivos o cuentas.

## Limitaciones conocidas

- La aplicación móvil no muestra las imágenes asociadas a las propuestas.
- Los favoritos requieren que la propuesta siga disponible en la respuesta de la API para mostrarse en la lista.
- El teléfono necesita conectividad con Spring Boot para consultar propuestas, iniciar sesión y votar.
- No hay una suite de pruebas automatizadas móvil configurada; los comandos de validación disponibles incluyen:

```powershell
npx expo install --check
npx expo-doctor
npx tsc --noEmit
npm run lint
```
