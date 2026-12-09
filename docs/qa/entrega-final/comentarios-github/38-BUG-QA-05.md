# Actualización QA — 09/11/2026

_Comentario preparado para el issue #38 (BUG-QA-05 — Newman: eliminación de ciudadano devuelve 401). No publicado._

**Caso/Bug:** CP-AUT-07 (#45) / BUG-QA-05

## 1. Resultado original
DELETE /ciudadanos/eliminar/{id} devolvió 401 (38 ms); esperado 200 con permisos válidos (colección histórica, 27/10/2026).

## 2. Causa del fallo
No se confirmó el estado del token ni los permisos en la colección antigua.

## 3. Corrección aplicada
Colección corregida. Además el servicio verifica participaciones en propuestas y debates antes de borrar y traduce la violación de integridad a 409 (documentado como BUG-NEW-01 y verificado por JUnit/H2).

## 4. Fecha de reejecución
31/10/2026 (H2); 01/11/2026 (PostgreSQL, según planilla).

## 5. Resultado de reejecución
403 ciudadano; 409 con participaciones; 200 sin participaciones (histórico).

## 6. Entorno utilizado
Newman H2/PostgreSQL (histórico) y JUnit/H2.

## 7. Evidencias
- Newman: https://drive.google.com/file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link
- Informe: https://docs.google.com/document/d/17Bll5j8Rnbv2NvAIEI_TZHBqiTc3e9Vh/edit?usp=drive_link

## 8. Pruebas de regresión relacionadas
- CiudadanoServiceTest.eliminaElCiudadanoSinParticipaciones / rechazaEliminarCiudadanoConParticipacionEnPropuesta / ...EnDebate / traduceLaViolacionDeIntegridadReferencialAConflicto
- FlujosApiIntegrationTest.administradorNoPuedeEliminarCiudadanoConParticipacionesYSeConservanLosDatos / administradorPuedeEliminarCiudadanoSinParticipaciones (H2, PASS 07/11)

## 9. Estado recomendado del issue
Mantener cerrado. La hoja «Bugs y reejecuciones» decía «sin Issue»: la referencia correcta es este issue.

## 10. Pendientes no verificados
- La colección actual no tiene un caso de borrado exitoso sin participaciones (inspección estática 07/11).
- Newman no ejecutado el 07/11; no existe CRUD de ciudadanos en Playwright.
- Clasificar con revisión humana: autenticación de la colección vs defecto funcional BUG-NEW-01.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
