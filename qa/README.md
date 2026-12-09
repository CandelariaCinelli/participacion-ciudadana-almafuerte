# Pruebas automáticas Sprint 4

## Estado de ejecución verificado (2026-11-07)

La ejecución local más reciente del backend corrió 66 pruebas JUnit con H2 (66 aprobadas, 0 fallos, 0 errores, 0 omitidas) y generó JaCoCo HTML/XML con 58,88% de cobertura de líneas. La suite Playwright completa ejecutó 33 pruebas con respuestas API simuladas (33 aprobadas); no constituye E2E real. Los reportes fechados se guardan bajo `qa/evidence/2026-11-07/`. Newman y la suite React + Spring Boot + PostgreSQL QA quedaron bloqueados por falta de un backend activo y de una base QA confirmada. Detalle y advertencias en [docs/qa/INFORME_CIERRE.md](../docs/qa/INFORME_CIERRE.md).

## Backend (JUnit 5, Mockito, H2 y MockMvc)

Desde la raíz del repositorio:

```powershell
cd Backend
.\mvnw.cmd test
```

Los tests cargan el perfil `test` y usan una base H2 en memoria; no requieren PostgreSQL ni tocan datos locales. `ConsultasRepositoryTest` prueba búsquedas JPA, `VotoServiceTest` y `AuthServiceTest` cubren reglas de negocio y `FlujosApiIntegrationTest` comprueba autorización, voto único, creación de propuestas y respuestas HTTP 200/400/401/403/409. Las credenciales inválidas del endpoint de acceso responden 401. La última ejecución completa (2026-11-05, `.\mvnw.cmd test` en `Backend`) corrió 66 pruebas con H2: 0 fallos, 0 errores y 0 omitidas (`BUILD SUCCESS`); el aumento respecto de la corrida anterior corresponde a las 9 pruebas nuevas de `ImagenAlmacenamientoIntegrationTest` (subida y recuperación de imágenes, rechazo de archivos inválidos o mayores de 5 MB, autorización, rutas relativas existentes, path traversal, persistencia con el mismo directorio temporal y servicio de las imágenes de demostración de `Backend/seed/imagenes`; no tocan PostgreSQL ni archivos reales). La ejecución del 2026-11-01 había corrido 57 pruebas con H2 y 0 fallos (incluye 4 pruebas Mockito de `CiudadanoServiceTest` y 6 de `FlujosApiIntegrationTest` para BUG-NEW-01 y BUG-NEW-02: borrado de ciudadano permitido/409 y `GET /ciudadanos/traer/{id}` con 200/404/401/403). Las pruebas de integración H2 corren en una transacción abierta y no detectan errores de carga lazy; esos casos se confirman contra PostgreSQL. `SecretConfigurationTest` exige que `ALMAVOTA_JWT_SECRET` no esté definida en el shell que ejecuta Maven; si lo está, `noArrancaJwtSiFaltaElSecretoDeFirma` falla. Esto no sustituye una validación integrada contra PostgreSQL.

## Interfaz y accesibilidad (Playwright + axe-core)

Desde la raíz:

```powershell
npm ci
npx playwright install chromium
npm run test:e2e
npm run test:a11y
```

Playwright inicia los tres frontends Vite en los puertos 5173, 5174 y 5175. Las pruebas de navegador simulan la API para que los escenarios de rol, formularios, votos repetidos y la sección «Mis votaciones» sean deterministas. Los reportes se guardan en `playwright-report/` y los resultados temporales en `test-results/`. La última ejecución (2026-11-01) corrió 30 pruebas con mocks: 30 aprobadas. `roles.spec.ts:169` (BUG-E2E-03) fallaba por una expectativa obsoleta (140x34 px, `display:flex` centrado y colores anteriores): el rediseño del 31/10 cambió las etiquetas a `inline-flex` de ancho ajustado. Se actualizó el test al diseño vigente sin tocar el CSS. No sustituye una validación integrada contra PostgreSQL.

Las pruebas axe-core aplican los tags WCAG 2.0 A/AA, WCAG 2.1 A/AA y WCAG 2.2 AA sobre las pantallas principales. El análisis automatizado ayuda a detectar problemas, pero no reemplaza una evaluación manual con teclado y lector de pantalla.

## API (Postman/Newman)

La colección actual tiene estáticamente 60 solicitudes y 76 aserciones. El README conserva un resultado histórico que declara una ejecución PostgreSQL `almavota_qa` del 2026-11-01 con 60/60 y 76/76; no se reejecutó ni se inspeccionó el reporte Drive en esta auditoría. La corrida en H2 del 31/10 también es histórica. La colección crea ciudadanos, propuestas, debates, comentarios y votos con identificadores de prueba únicos. Los votos son inmutables; la ruta `DELETE /votos/eliminar/{id}` fue retirada en la migración al voto privado, por lo que la colección espera `404` para el administrador y `403` para el ciudadano. Nunca borra votos. `DELETE /ciudadanos/eliminar/{id}` de un ciudadano con participaciones se prueba como 409; no se encontró en la colección actual un caso de borrado exitoso de ciudadano sin participaciones. Los registros quedan en la base. **No ejecutes Newman contra nuestra base PostgreSQL compartida ni contra producción**, porque crea registros persistentes.

1. Solicitá autorización y prepará una base PostgreSQL descartable, aislada de cualquier base de desarrollo/producción. Iniciá el backend apuntando exclusivamente a esa base y verificá la URL/DB efectiva antes de seguir.
2. Configurá `ALMAVOTA_JWT_SECRET`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` y las credenciales de administrador mediante un gestor seguro. No almacenes valores en archivos versionados ni los imprimas.
3. La variable `baseUrl` del environment de ejemplo está vacía de forma intencional. Definí `ALMAVOTA_QA_API_URL` con la URL del backend aislado, además de `ALMAVOTA_ADMIN_EMAIL` y `ALMAVOTA_ADMIN_PASSWORD`.
4. Desde PowerShell, en la raíz:

```powershell
npm run test:api -- --env-var "baseUrl=$env:ALMAVOTA_QA_API_URL" --env-var "adminEmail=$env:ALMAVOTA_ADMIN_EMAIL" --env-var "adminPassword=$env:ALMAVOTA_ADMIN_PASSWORD"
```

La colección `qa/Almavota-Sprint4.postman_collection (1).json` recorre autenticación, CRUD administrativo de ciudadanos y propuestas, permisos por rol, el flujo de verificación (el ciudadano queda PENDIENTE, recibe 403 al votar, el administrador lo aprueba con `PUT /ciudadanos/verificaciones/{id}/resolver` y recién entonces vota), emisión de voto (la respuesta solo confirma la participación; no hay comprobante), consulta de `GET /participaciones/mias` (propuestas y debates, sin la opción elegida), rechazo de voto duplicado (409) en propuestas y debates, historial de debates (`GET /debates/{id}/historial`), consistencia de auditoría de debates, edición/borrado de debates con votos (409), ausencia de ruta para borrar votos (404/403) y credenciales inválidas (401). La carpeta «Registro público, comentarios y borrados» agrega el alta pública (`POST /auth/registro`: PENDIENTE, correo duplicado 409, campos vacíos 400), propuesta con votos no editable ni eliminable (409), borrados por rol (401/403/200) y comentarios (401, administrador 403, ciudadano 200, lectura pública, borrado administrativo). Los valores sensibles se pasan por variables y no se guardan en la colección. La ejecución actual no se revalidó; los resultados descritos en el resto de esta sección son históricos.

Los datos creados se conservan para respetar la inmutabilidad y las relaciones de base de datos. Para repetir pruebas, la unicidad de correo, DNI y título se obtiene con valores generados; planificá el reinicio o descarte de toda la base aislada fuera de la colección. No uses comandos de limpieza que eliminen votos.

## Validación contra PostgreSQL (copia de QA)

La validación del 2026-11-01 no tocó datos de `almavota_v2`: ahí solo se hicieron consultas de lectura (conexión con `default_transaction_read_only=on`) sobre tablas, claves foráneas, índices únicos, restricciones y `flyway_schema_history` (V1 y V2 con éxito). Antes de escribir se hizo un `pg_dump` de respaldo fuera del repositorio.

Las pruebas con escritura se ejecutaron solo en `almavota_qa`, una base de QA con esquema, índices, restricciones y checksums Flyway idénticos a `almavota_v2`. Resultados: Newman 60/60 solicitudes y 76/76 aserciones; 8 restricciones rechazadas en una transacción con `ROLLBACK`; Flyway V1/V2 aplicadas sobre un esquema vacío con huellas idénticas; CP-PER-05 (dos votos simultáneos del mismo ciudadano): 200 y 409 en propuesta y en debate, con una única participación persistida. `almavota_qa` es la base oficial de integración (no se crea `almavota_test`).

Para repetirlo, definí las variables solo en la sesión de PowerShell (sin guardarlas en archivos): `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/almavota_qa`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `ALMAVOTA_JWT_SECRET`, `SERVER_PORT=8098` y las credenciales administrativas. Antes de escribir, comprobá `select current_database();` desde el mismo destino. `GET /ciudadanos/traer/{id}` devuelve un DTO (200 para PENDIENTE y VERIFICADO, 404 si no existe; BUG-NEW-02 corregido).

## Migración manual de voto único

`Backend/src/main/resources/db/manual/voto-unico-postgresql.sql` es una propuesta de migración manual que todavía **no fue aplicada ni validada contra PostgreSQL** y no se ejecuta automáticamente. La garantía de unicidad de votos ante solicitudes concurrentes sigue pendiente de aplicar y verificar las restricciones correspondientes en PostgreSQL. El script requiere revisión, respaldo restaurado y autorización antes de ejecutarse en una base aislada; no lo ejecutes contra PostgreSQL compartido.
