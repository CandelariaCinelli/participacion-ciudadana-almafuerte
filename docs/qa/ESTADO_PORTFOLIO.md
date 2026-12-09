# Estado del portfolio: AlmaVota, Etapa 3 (backend)

Fecha: 01/12/2026. Alcance: `Backend/`. Documento de continuidad: no repetir auditorías de etapas anteriores.

## 1. Línea base (etapa 2)

- 209 pruebas (144 unitarias, 65 integración H2), 0 fallos, 0 omitidas, `mvn verify` código 0.
- Paquete `service`: 88,4 % líneas, 68,3 % ramas.

## 2. Resultados actuales (ejecución real)

| Comando | Código de salida | Resultado |
|---|---|---|
| `Backend\mvnw.cmd verify` | 0 | 270 pruebas, 0 fallos, 0 errores, 0 omitidas (209 previas + 61 nuevas) |
| `Backend\mvnw.cmd -Ppostgres verify` | 0 | 23 pruebas PostgreSQL reales (`postgres:17.6-alpine`), 0 fallos |

Cobertura (JaCoCo, suite rápida):

| Ámbito | Antes | Ahora |
|---|---|---|
| Paquete `service`, líneas | 88,4 % | 90,8 % |
| Paquete `service`, ramas | 68,3 % | 72,0 % |
| `ComentarioService`, líneas / ramas | 69,4 % / 46,7 % | 100 % / 90,0 % |
| `VotoService`, líneas / ramas | 93,8 % / 80,0 % | 97,5 % / 86,7 % |
| `PropuestaService`, líneas / ramas | 92,6 % / 67,6 % | sin cambios |
| `AuthService`, ramas | — | 64,7 % |

## 3. Hallazgos

### Resueltos

| ID | Hallazgo | Resolución | Prueba |
|---|---|---|---|
| P1-07 | Concurrencia de votación sin validación real | Pruebas con PostgreSQL, hilos coordinados y transacciones independientes | `ConcurrenciaVotacionPostgresIT` (10) |
| G1 | `POST /notificaciones/dispositivos` anónimo | Exige autenticación. No hay consumidores en Frontend ni AppMovil. El modelo no asocia dispositivos a usuarios, así que no se añadió esa validación | `Etapa3SeguridadIntegrationTest`, `Etapa2SeguridadIntegrationTest` (ajustada) |
| G2 | Enumeración por tiempo en login | BCrypt se ejecuta en ambos caminos con un hash ficticio del mismo coste. Sin `Thread.sleep` | `AuthServiceMitigacionEnumeracionTest` |
| G3 | Límite de 20 caracteres del DNI | Coherencia DTO (`@Size`) y `VARCHAR(20)` | `RegistroRequestDTODniTest`, `EsquemaYPersistenciaPostgresIT` |
| G4-a | `LazyInitializationException` al editar, eliminar o leer un comentario por id (500 en producción con `open-in-view=false`). Lo ocultaba `@Transactional` en la prueba existente | `@Transactional` en `editarComentario`, `eliminarComentario` y lecturas | `Etapa3SeguridadIntegrationTest` |
| G4-b | `/comentarios/crear` y `/comentarios/editar` deserializaban la entidad JPA | Ahora reciben `ComentarioRequestDTO` (mismo contrato JSON para los campos válidos) | `Etapa3SeguridadIntegrationTest` |
| G4-c | `PUT /ciudadanos/editar/{id}` sin nombre o con nombre en blanco producía 500 (violación `NOT NULL`) | Validación previa, responde 400 | `Etapa3SeguridadIntegrationTest` |
| F1 | Inyección por campo | `ComentarioService`, `ResultadoController`, `PropuestaController`, `DebateController`, `ComentarioController`, `CiudadanoController` usan constructor y campos `final` | Pruebas existentes (sin cambio funcional) |
| F2 | Riesgo de 400/401/403/404/405/409 convertidos en 500 | Sin nueva jerarquía de excepciones. Regresiones añadidas. El 429 ya lo cubre `Etapa2SeguridadIntegrationTest` | `Etapa3SeguridadIntegrationTest` |
| I | Advertencia de agente de Mockito | `argLine` con `byte-buddy-agent` (versión gestionada por Boot). Sin advertencias en las ejecuciones | Suite rápida completa |

### Analizados, pendientes de decisión

| ID | Hallazgo | Estado |
|---|---|---|
| P1-04 | `tbl_voto` conserva la asociación ciudadano-opción | Decisión en `docs/qa/TBL_VOTO_DECISION.md`. Borrador V3 en `Backend/db/borradores/` validado en base efímera. **No aplicado** |
| Nuevo | Correlación por orden de inserción entre `participacion_debate` y `voto_debate` | Demostrado por `documentaLaCorrelacionPorOrdenDeInsercionEnVotosDeDebate`. Mitigación pendiente |

### Pendientes

- **F3 (ObjectMapper)**: no modificado. `AppConfig` declara `new ObjectMapper()` (Jackson 2), usado por `PropuestaService` y `DebateService` para el historial JSON. Spring Boot 4 usa Jackson 3 en MVC. Cambiarlo exige primero pruebas de caracterización de fechas, campos desconocidos y contratos de frontend. Los DTO ya impiden modificar atributos sensibles (`DatosCuentaDTO`, `RegistroRequestDTO` sin campos de identidad).
- **F4**: sin cambios. No se extrajeron servicios artificiales.
- **H, PropuestaService**: ramas de estado y permisos sin cubrir (67,6 %). Pendiente.
- **G2 (límite)**: el registro duplicado responde 409 y sigue permitiendo comprobar si un correo existe. La mitigación de tiempo no elimina esa enumeración.
- **Verificación sin Docker**: la suite falla por código si Docker no está disponible (excepción en el bloque `static`, sin `assume`), pero **no se ha comprobado empíricamente**. Simularlo exige detener Docker Desktop.
- **Dependencia de votos legados**: una cuenta con filas en `tbl_voto` no puede borrarse físicamente (FK sin `ON DELETE`). `eliminarCiudadano` responde 409 con un mensaje sobre participaciones.

## 4. Decisiones técnicas

- **Dos suites separadas**: `*Test` con Surefire (`mvn verify`); `*PostgresIT` con Failsafe, activada con `-Ppostgres`, que desactiva Surefire para no mezclarlas.
- **Testcontainers 2.0.5**, gestionado por el BOM de Spring Boot 4.0.6. Solo se añadieron `testcontainers-junit-jupiter` y `testcontainers-postgresql`, con alcance `test`.
- **PostgreSQL `17.6-alpine`** (versión fijada, nunca `latest`). Datos en `tmpfs`, sin volúmenes. Puerto dinámico. Credenciales generadas en cada ejecución, ficticias.
- **Base de datos nueva y vacía por clase de prueba**, verificada antes de arrancar Spring. Contenedor único por JVM, parada por shutdown hook y limpieza de Ryuk.
- **Guarda de aislamiento** (`AislamientoPostgres`): `BeanFactoryPostProcessor` que comprueba la configuración efectiva antes de crear `DataSource` o Flyway. Verifica URL, usuario, contraseña, Flyway (URL, `clean-disabled`, `locations`), `ddl-auto=validate`, directorios temporales y URL de push local. No imprime valores sensibles. No es escaneable por la suite H2.
- **Concurrencia**: `CyclicBarrier` con tiempo máximo, un hilo por ciudadano, transacción propia en cada hilo, datos confirmados fuera de la transacción de prueba, ejecutor liberado en `@AfterEach`.
- **Sin mocks para restricciones**: unicidad, CHECK, NOT NULL, FK y rollback se comprueban con PostgreSQL real. El rollback usa un trigger de fallo en la base de prueba.
- **Migraciones**: V1 y V2 sin cambios. El borrador V3 vive fuera de `db/migration`.
- **Bloqueo pesimista**: sin cambios. Una prueba verifica que `findByIdForUpdate` sigue con `PESSIMISTIC_WRITE`.

## 5. Comandos

```
cd Backend
.\mvnw.cmd verify                                   # suite rápida (sin Docker)
.\mvnw.cmd -Ppostgres verify                        # suite PostgreSQL (requiere Docker)
.\mvnw.cmd -Ppostgres verify -Dit.test=EsquemaYPersistenciaPostgresIT -Dfailsafe.failIfNoSpecifiedTests=false
```

Informes: `Backend\target\qa-reports\jacoco\index.html`, `Backend\target\qa-reports\surefire`, `Backend\target\qa-reports\failsafe`.

Verificación de limpieza: `docker ps -a` no debe mostrar contenedores `postgres:*` tras la ejecución. Ryuk es el auxiliar de Testcontainers y se apaga solo.

## 6. Limitaciones

- La suite PostgreSQL verifica un nodo PostgreSQL local. No mide carga ni concurrencia a escala.
- La concurrencia se valida con PostgreSQL real, pero la duración de la suite de concurrencia es de unos 40 a 50 s.
- El agente de Mockito depende de la ruta de `settings.localRepository` y de `byte-buddy.version`.
- Sin Docker, la suite PostgreSQL falla, pero esa rama no se ha ejecutado.
- El anonimato no es criptográfico. La separación de tablas no impide correlacionar identidad y voto.
- No se han revisado frontends ni la aplicación móvil, por alcance.

## 7. Etapa 4: clientes web y móvil (01/12/2026)

### Backend (sin cambios de código en esta etapa)

- A1 privacidad: la correlación por orden de inserción queda probada con `documentaLaCorrelacionPorOrdenDeInsercionEnVotosDeDebate`. Se repite en propuestas por código (`VotoService.votarPropuesta` inserta participación y voto en la misma transacción), sin prueba dedicada. Un UUID no basta: el orden físico del heap y el orden de confirmación conservan la correlación. No se implementa migración. Mitigación futura: publicación por lotes aleatorizada, decisión de producto.
- A2 `tbl_voto`: en instalación nueva, V1 y V2 corren sin filas legadas (prueba de la etapa 3). El borrador V3 solo aplica en actualizaciones con datos, tras respaldo. No se ha ejecutado sobre bases reales.
- A3 ObjectMapper: sin cambios. Caracterización pendiente.
- A4 PropuestaService: pendiente.
- A5 SOLID: sin nuevas refactorizaciones.
- No se ha modificado backend en esta etapa; por tanto no se han vuelto a ejecutar `mvnw verify` ni `mvnw -Ppostgres verify`. Última ejecución válida: etapa 3.

### Clientes: tabla de estado

| Módulo | Lint | Typecheck | Build/export | Tests | Estado |
|---|---|---|---|---|---|
| FrontCiud (React 19, Vite 8, TS 6) | 0 | 0 (`tsc -b` dentro de build) | 0 | 11/11 (Vitest + RTL) | Aprobado |
| FrontAdmin | 0 | 0 | 0 | 6/6 (Vitest) | Aprobado |
| FrontAuditor | 0 | 0 (`tsc -b` dentro de build) | 0 | 3/3 (Vitest + RTL) | Aprobado |
| AppMovil (Expo 58, RN 0.88, TS 6) | 0 | 0 (`tsc --noEmit`) | `expo export --platform web` 0 | 12/12 (Vitest, entorno node) | Aprobado para JS; sin ejecución en dispositivo ni compilación nativa |
| E2E Playwright (API simulada) | — | — | — | 33/33 | Aprobado (no es E2E real) |

### Cambios funcionales y de contrato

- P1-05: `ConfirmacionVoto` = `{ mensaje }`, igual que `VotoResponseDTO`. Se eliminó `Comprobante: undefined`. Un único punto de emisión de voto en la app.
- P1-05 (defensa): envíos repetidos bloqueados con `useRef` y botones deshabilitados durante el envío.
- Errores HTTP de voto y login móviles traducidos a mensajes (400/401/403/404/409/423/429). Ya no se muestra el cuerpo técnico.
- P2-01: URLs de API centralizadas en `src/configuracion.ts` por portal (`VITE_API_URL`, `VITE_FRONTEND_*_URL`). Login y registro usaban `localhost:8080` fijo. Móvil: `EXPO_PUBLIC_API_URL` con comentario sobre dispositivo físico. Ficheros `.env.example` sin secretos.
- Login ciudadano: la contraseña se enviaba recortada (`trim`), mientras el registro la guardaba sin recortar. Corregido.
- D2: 429 traducido en los tres portales y en la app. Fallo de red sin texto técnico en los logins.
- Registro ciudadano: validación previa espejo de la política (12 caracteres, 72 bytes UTF-8, DNI de 20).
- Dependencias: `npm audit fix` sin `--force` en los cuatro proyectos. Antes: admin prod 1 alta + 1 moderada; móvil prod 1 crítica, 1 alta, 5 moderadas, 1 baja. Ahora: web 0 en producción y desarrollo; móvil 3 moderadas en producción, todas ligadas a `expo` 58.

### Pruebas nuevas

- Herramientas: Vitest 5.1 + jsdom 31 + @testing-library/react 16 + @testing-library/dom 10 en los tres portales web. Vitest 5.1 solo en la app móvil (entorno node) para servicios: evita una segunda cadena de herramientas (Jest + jest-expo) para lógica sin render.
- Componentes (con API simulada por `fetch` stub): login ciudadano (11 con validación), login auditor (3 incluidos en su suite).
- Servicios: validación de contraseña, sesión del administrador (token vencido, rol desconocido, fragmento de transferencia), autenticación móvil (contrato del voto, 409/423/403/429, sesión vencida, rol no ciudadano).
- Pendiente: pruebas de propuestas, debates, comentarios, votación en el portal ciudadano; gestión de ciudadanos, propuestas, debates y moderación en administrador; resultados y filtros en auditor; favoritos y pantalla móvil (requiere renderer de React Native, no configurado).
- No se mide cobertura en clientes (no hay herramienta de cobertura configurada).

### Seguridad de clientes (F)

- Sin `dangerouslySetInnerHTML`, sin `console.*` en código fuente, sin secretos en `VITE_*` o `EXPO_PUBLIC_*`.
- Web: JWT en `localStorage` (riesgo residual frente a XSS, documentado; no se cambia el mecanismo). El token viaja entre portales en el fragmento de la URL (`#sesion=`), que se limpia con `replaceState`. Riesgo: historial del navegador y acceso desde scripts del mismo origen durante la transferencia.
- Móvil: token en `expo-secure-store`. Sin contraseñas almacenadas.

### Pendientes de la etapa 4

- E (refactorización): no realizada. `Tableros.tsx` (31 KB), `PanelParticipacion.tsx` (28 KB) y `FrontAuditor/src/App.tsx` (22 KB) siguen sin dividir.
- G (accesibilidad): sin evaluación específica. No se declara cumplimiento WCAG.
- Móvil: sin pruebas de pantalla, sin compilación nativa, sin verificación en dispositivo.
- Dependencias: `expo`, `@expo/fingerprint` y `minimatch` (3 moderadas de producción). La única corrección sugerida baja a Expo 52: no se aplica.
- Backend A1 (mitigación), A3 (ObjectMapper), A4 (PropuestaService).

## 8. Etapa 5: E2E real, Docker Compose y CI/CD (09/12/2026)

- **Docker Compose** (`docker-compose.yml`): PostgreSQL 17.6-alpine, backend (Temurin 21, usuario no root, healthcheck TCP), tres portales servidos por nginx 1.27 con `Frontend/Dockerfile.web`. Versiones fijadas. Puerto de PostgreSQL no publicado. Secretos obligatorios (`:?`). `.env.example` con valores de demostración. Validado: `docker compose up -d --build --wait` con los cinco servicios en `healthy`; Flyway aplicó V1 y V2 sobre base vacía; el administrador de demostración inicia sesión.
- **E2E real** (`e2e-real/`, script `npm run test:e2e-real`): 24 pruebas contra backend y PostgreSQL reales, sin interceptar respuestas. Autenticación, autorización por rol, aprobación de propuestas, votación (válida, duplicada 409, cerrada 423, no verificada 403, opción nula 400), consistencia de auditoría, comentarios y moderación, login del auditor en UI, accesibilidad del registro. Persistencia verificada con consultas al PostgreSQL del stack. La suite anterior con mocks (33) se mantiene.
- **Seguridad de transferencia de JWT**: los tres portales solo guardan el token recibido si tiene forma de JWT; el fragmento se sigue limpiando; nginx envía `Referrer-Policy: no-referrer`. Riesgo residual: el token permanece en `localStorage` y en el fragmento durante la transferencia; se mantiene JWT (decisión de etapa 4).
- **Accesibilidad**: las cuatro etiquetas del registro ciudadano no estaban asociadas a sus campos; corregido. Probado por prueba de componente y por recorrido de teclado en E2E. No se ha evaluado WCAG en su totalidad.
- **GitHub Actions** (`.github/workflows/`): backend (Maven verify y perfil postgres con Testcontainers), portales (matriz lint, build y pruebas), móvil (tsc, lint, pruebas, export web) y E2E con Compose (secretos aleatorios por ejecución, apagado con `down -v`). Permisos `contents: read`. Validado solo como YAML (js-yaml); no ejecutado en GitHub.
- **Dispositivo físico**: instrucciones en `docs/qa/EJECUCION_LOCAL.md`. No ejecutado.
- **Bloqueantes para publicación**: ejecución real de los workflows en GitHub; prueba en dispositivo físico; compilación nativa móvil; decisión sobre `tbl_voto` y mitigación de correlación (etapa 4); vulnerabilidades residuales de `expo` (3 moderadas de producción).

## 9. Etapa 6: preparación para publicación

- **Workflows**: se comprobó que todas las rutas y lockfiles referenciados existen. Correcciones: `concurrency` en E2E (evita dos stacks compitiendo por los puertos) y `CI=1` en la job móvil. Los cuatro YAML son válidos (js-yaml). **No ejecutados en GitHub.**
- **Escaneo final**: sin correos reales (solo dominios reservados `example.*`), sin claves ni tokens en el código. Única coincidencia de patrón: constante ficticia en una prueba. `.env`, `target/`, `node_modules/`, `dist/` y reportes están en `.gitignore`. Las 90 imágenes son de demostración según `docs/seguridad/INVENTARIO_IMAGENES_DEMO.md`. `.env.example` contiene contraseñas de demostración intencionadas.
- **README**: `README.md` (inglés) y `README.es.md` (español) con diagrama Mermaid, stack, instalación con Compose, pruebas, métricas ya registradas (sin nuevas mediciones), seguridad y limitaciones. Autoría, contribuciones y licencia marcadas como pendientes.
- **Capturas y video**: estructura en `docs/media/` sin contenido.
- **Integración**: procedimiento en `docs/qa/INTEGRACION_GITHUB.md` (rama `portfolio/v1`, copia sin `/MIR`, sin `--force`).
- **Bloqueantes reales**:
  1. El repositorio remoto responde 404 sin autenticación: no pude comprobar su historial. Comprobar con los comandos de `INTEGRACION_GITHUB.md` sección 1.
  2. `.gitignore` excluye `.hg/` porque el proyecto se originó en Mercurial. Si el historial de GitHub contiene `.hg/` o artefactos binarios, requiere decisión antes de publicar; no se reescribe el historial.
  3. Sin licencia definida y autoría grupal pendiente de confirmar.
  4. Workflows no ejecutados en GitHub.
  5. Sin prueba en dispositivo físico ni compilación nativa móvil.
  6. Decisión sobre `tbl_voto` y vulnerabilidades residuales de `expo` (etapas 4 y 5).

## 10. Etapa 7: multimedia para el portfolio

- **Inventario**: 2 capturas (`PortalCiudadano.png`, `InicioSesion.png`, 0,22 MB en total) y 3 videos (`PanelAdministrador.mp4` 26,0 MB, `PanelAuditor.mp4` 15,8 MB, `DetalleDePropuesta.mp4` 12,4 MB). Videos totales: 54 MB.
- **Revisión de capturas**: sin correos ni credenciales visibles; el campo de contraseña muestra solo el placeholder; la portada muestra cifras agregadas.
- **Videos**: no revisados fotograma a fotograma (no hay `ffmpeg`). Pendiente antes de publicarlos.
- **Integración**: capturas enlazadas con rutas relativas en `README.md` y `README.es.md`. Verificadas: todas las rutas existen y las imágenes se decodifican.
- **Videos fuera del historial**: `.gitignore` excluye `docs/media/video/*.mp4` y `*.mov`. Publicación propuesta como adjuntos de GitHub Release.
- **Pendiente**: revisión de videos, recorte a menos de 3 minutos si se enlazan en el README, y textos de README sin reestructuración adicional.

## 11. Etapa 8: saneamiento del historial y README final

- **Copia de trabajo saneada** (local, sin tocar el remoto): 4 commits, 0 rutas `.hg` alcanzables, autoría conservada. Rama `portfolio/v1` preparada (460 ficheros; 6 obsoletos eliminados: `.idea/`, `Voto.java`, `VotoRepository.java`). Sin commit ni push.
- **Respaldos verificados**: `original-espejo-sin-sanear.bundle` y `saneado-main-y-portfolio.bundle` en `%LOCALAPPDATA%\opencode\almafuerte-saneamiento\backup`.
- **Secretos**: 12 coincidencias en el índice, todas revisadas (demo, prueba o código). Sin valores reales. Correos no reservados: 2, dominios de ejemplo.
- **Limitación**: el contenido comprimido de `.hg/store` no se ha podido inspeccionar; `.hg/` se excluye por completo.
- **Decisión pendiente**: opción A (publicar `portfolio/v1` sin reescribir `main`, `.hg/` sigue en `main`) u opción B (reescribir `main`, requiere autorización explícita y coordinación). Detalles en `docs/qa/SANEAMIENTO_HISTORIAL.md`.
- **README**: `README.md` y `README.es.md` reescritos para lectura rápida, con capturas reales, arquitectura, métricas (384 pruebas en las últimas ejecuciones registradas, 90,8 % de cobertura de servicios) y limitaciones. Detalle en `docs/DETALLE_TECNICO.md`.
- **CI**: definida, no ejecutada en GitHub.
- **Pendiente**: autorización de publicación, decisión sobre correo de autoría (noreply), licencia, autoría grupal, `.gitattributes`.

## 12. Etapa 9: publicación autorizada (opción B)

- Decisiones del equipo: publicación autorizada; sin licencia open source general; licencias de terceros conservadas (AppMovil/LICENSE); reconocimiento de todos los integrantes originales (lista pendiente de confirmar); profesionalización posterior atribuida a Candelaria Cinelli con asistencia de IA; reescritura de main (opción B).
- Remoto (solo lectura): main = a114e66; sin otras ramas, etiquetas ni PR visibles.
- READMEs actualizados (autoría, licencia, permiso del equipo original); bloque en inglés duplicado en README.es.md fusionado.
- Integración preparada en la copia saneada: commit local en portfolio/v1, sin push. Procedimiento en docs/qa/SANEAMIENTO_HISTORIAL.md, sección 10.
- Pendiente: lista de integrantes originales; push (requiere autorización explícita en el momento); ejecución de workflows en GitHub.

## 13. Próxima etapa recomendada

1. Mitigar la correlación por orden de inserción en `voto_debate` (UUID o publicación por lotes aleatorizada al cierre).
2. Decidir P1-04: aplicar V3 (retiro del vínculo) tras respaldo cifrado y conciliación, y evaluar V4.
3. Cubrir ramas de `PropuestaService` (estados, permisos y reglas de votación).
4. Caracterizar el ObjectMapper (F3) antes de cualquier cambio.
5. Comprobar el fallo sin Docker en un entorno donde pueda detenerse el motor.
