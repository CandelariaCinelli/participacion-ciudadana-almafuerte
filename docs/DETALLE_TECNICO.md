# Detalle técnico de AlmaVota

Documento de referencia. El resumen está en [README.es.md](../README.es.md). Historial de decisiones y resultados por etapa: [docs/qa/ESTADO_PORTFOLIO.md](./qa/ESTADO_PORTFOLIO.md).

## 1. Pruebas automatizadas

| Suite | Cantidad | Última ejecución registrada | Qué cubre |
|---|---:|---|---|
| Backend rápida (unitarias + H2) | 270 | Etapa 3 | Servicios, controladores con MockMvc, seguridad, reglas de dominio |
| Backend PostgreSQL (Testcontainers) | 23 | Etapa 3 | Migraciones Flyway V1–V2, restricciones reales, concurrencia de votos, rollback |
| Portal ciudadano (Vitest + RTL) | 13 | Etapa 7 | Login, registro, validación, transferencia de sesión |
| Portal administrador (Vitest) | 6 | Etapa 4 | Sesión, rol, expiración, destino de portal |
| Portal auditor (Vitest + RTL) | 3 | Etapa 4 | Login y errores de comunicación |
| App móvil (Vitest, servicios) | 12 | Etapa 4 | Contrato de voto, errores 409/423/403/429, sesión |
| E2E con stack real (Playwright) | 24 | Etapa 5 | Backend y PostgreSQL reales; autorización, votación, comentarios, auditoría |
| E2E con API simulada (Playwright) | 33 | Etapa 4 | Flujos de interfaz con respuestas simuladas (no es end-to-end real) |
| **Total** | **384** | | |

Cobertura medida: paquete `service` del backend, 90,8 % de líneas y 72,0 % de ramas (JaCoCo, etapa 3). No hay cobertura medida para portales ni para la app móvil.

Las cifras corresponden a las últimas ejecuciones registradas. Tras las etapas 4 a 7 no se han vuelto a ejecutar las suites de backend.

## 2. Comandos

```bash
cd Backend && ./mvnw verify                       # suite rápida
cd Backend && ./mvnw -Ppostgres verify            # PostgreSQL con Testcontainers (requiere Docker)
npm test                                          # en cada portal
cd AppMovil && npm test
npm run test:e2e-real                             # requiere el stack Compose en ejecución
npm run test:e2e                                  # API simulada
```

## 3. Concurrencia e integridad

- Voto y participación en una transacción, con bloqueo pesimista sobre la propuesta o el debate (`findByIdForUpdate`).
- Restricciones únicas en PostgreSQL (`uq_participacion_ciudadano_propuesta`, `uq_participacion_ciudadano_debate`) como segunda barrera, independiente de Java.
- Pruebas: 25 ciudadanos simultáneos sobre una propuesta, solicitudes duplicadas simultáneas, rollback por fallo del registro del voto mediante un disparador de prueba.
- La separación entre participación y voto no garantiza anonimato criptográfico (ver sección 7).

## 4. Seguridad

- Contraseñas con BCrypt. Política: 12 caracteres como mínimo y 72 bytes UTF-8 como máximo.
- Login: límite de intentos por cuenta y por origen; verificación con hash equivalente cuando la cuenta no existe; respuesta 401 genérica.
- Autorización por rol en el backend. Los portales solo ocultan vistas: la autorización efectiva está en la API.
- Los DTO impiden escribir campos sensibles (rol, estado de verificación, identificadores, hashes).
- Registro de dispositivos push con autenticación obligatoria.
- Cabeceras nginx: `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy: no-referrer`.

Riesgos residuales documentados:

- JWT en `localStorage` en los portales web (exposición ante XSS).
- Transferencia de sesión entre portales mediante fragmento de URL (historial del navegador). Mitigación aplicada: solo se guarda un valor con forma de JWT y el fragmento se limpia al recibirlo.
- Sin evaluación de seguridad externa ni de penetración.

## 5. Arquitectura

- Backend: capas controlador, servicio y repositorio; DTO explícitos; excepciones HTTP con `ResponseStatusException`; migraciones Flyway versionadas (V1 y V2 inmutables).
- SOLID: inyección por constructor en todos los componentes de producción; no se extrajeron servicios sin beneficio concreto. Se decidió no migrar a Jackson 3 ni reestructurar `PropuestaService` sin necesidad demostrada.
- Portales: configuración centralizada en `src/configuracion.ts` leída desde variables `VITE_*`.
- App móvil: token en `expo-secure-store`; URL de API desde `EXPO_PUBLIC_API_URL`.

## 6. Entrega y CI

- Docker Compose: PostgreSQL 17.6-alpine, backend Temurin 21 con usuario no root, tres portales con nginx 1.27. Healthchecks en todos los servicios; secretos obligatorios vía `.env`.
- Workflows en `.github/workflows/`: backend (Maven y PostgreSQL con Testcontainers), portales (lint, build, pruebas), móvil (typecheck, lint, pruebas, exportación web) y E2E con Compose.
- **Estado de CI: definido, no ejecutado en GitHub.** No se considera aprobada hasta su primera ejecución.

## 7. Limitaciones técnicas

- Anonimato no criptográfico: las tablas de participación y voto, junto con el orden de inserción, permiten correlación. Propuesta documentada en `docs/qa/TBL_VOTO_DECISION.md`.
- Tabla legada `tbl_voto` con el vínculo ciudadano–opción en bases anteriores a V2. Retirada propuesta (V3 borrador validado en base efímera) y pendiente de autorización.
- Accesibilidad verificada en formularios principales. Sin evaluación WCAG completa.
- App móvil: sin prueba en dispositivo físico ni compilación nativa. Instrucciones en `docs/qa/EJECUCION_LOCAL.md`.
- Vulnerabilidades residuales de dependencias: 3 moderadas de producción en `expo` 58 (la corrección sugerida implica bajar a Expo 52, no aplicada).
- Sin licencia open source general; se conservan las licencias de terceros (ver README).
