# Ejecución local de AlmaVota (demostración)

Datos y cuentas de esta guía son **ficticios**. No usar con datos reales.

## 1. Sistema completo con Docker Compose

Requisitos: Docker Desktop (o Docker Engine con plugin Compose v2).

```
cp .env.example .env
# Editar .env: reemplazar POSTGRES_PASSWORD y ALMAVOTA_JWT_SECRET (al menos 32 caracteres).
docker compose up -d --build --wait
```

Servicios y puertos (en el host):

| Servicio | URL |
|---|---|
| Backend (API) | http://localhost:8080 |
| Portal administrador | http://localhost:5173 |
| Portal ciudadano | http://localhost:5174 |
| Portal auditor | http://localhost:5175 |

PostgreSQL no publica puerto: solo es accesible desde la red de Compose.

Apagar sin borrar datos: `docker compose down`. Borrar datos de demostración: `docker compose down -v` (elimina solo los volúmenes de este proyecto).

## 2. Suite E2E real

Requiere el stack en ejecución (sección 1).

```
npm ci
npx playwright install --with-deps chromium
set -a; . ./.env; set +a
E2E_ADMIN_EMAIL="$ALMAVOTA_ADMIN_EMAIL" E2E_ADMIN_PASSWORD="$ALMAVOTA_ADMIN_PASSWORD" \
E2E_AUDITOR_EMAIL="$ALMAVOTA_AUDITOR_EMAIL" E2E_AUDITOR_PASSWORD="$ALMAVOTA_AUDITOR_PASSWORD" \
npx playwright test -c e2e-real/playwright.config.ts
```

En PowerShell, definir las mismas variables con `$env:NOMBRE='valor'`. La persistencia se verifica consultando el PostgreSQL del servicio `postgres` mediante `docker compose exec`.

Escenarios cubiertos: autenticación (API y UI), autorización por rol, aprobación de propuestas, votación válida, duplicada, cerrada, no autorizada y de opción inválida, consistencia de la auditoría, comentarios, moderación, inicio de sesión del auditor y accesibilidad básica del registro.

Pendientes: resultados visualizados en la UI del auditor, creación de propuestas y debates desde la interfaz, y pruebas de la pantalla móvil.

## 3. Aplicación móvil en dispositivo físico

Requisitos: Expo Go instalado en el teléfono, teléfono y computadora en la misma red Wi-Fi, stack de la sección 1 en ejecución.

1. Averiguar la IP local de la computadora (`ipconfig`, adaptador Wi-Fi). No usar `localhost`: en el teléfono apunta al propio teléfono.
2. En `AppMovil/`, crear `.env` con `EXPO_PUBLIC_API_URL=http://<IP-LOCAL>:8080`.
3. Permitir en el firewall de Windows el puerto 8080 de la red privada (el backend está publicado en el host).
4. Ejecutar `npx expo start` y escanear el código QR con Expo Go.
5. Comprobar: inicio de sesión con una cuenta ciudadana verificada, visualización de propuestas, voto y mensaje de confirmación sin "Comprobante", y mensaje claro al repetir el voto.

Limitaciones: Expo Go no es una compilación nativa de producción. No se ha probado la compilación Android/iOS ni la publicación.

## 4. Verificaciones rápidas

```
curl http://localhost:8080/auth/login -X POST -H "Content-Type: application/json" -d '{"email":"x","password":"y"}'   # 401 esperado
```
