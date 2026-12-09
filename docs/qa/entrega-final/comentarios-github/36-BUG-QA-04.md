# Actualización QA — 09/11/2026

_Comentario preparado para el issue #36 (BUG-QA-04 — Newman: eliminación de propuesta devuelve 401). No publicado._

**Caso/Bug:** CP-PRP-05 (#51) / BUG-QA-04

## 1. Resultado original
DELETE /propuestas/eliminar/{id} devolvió 401 (113 ms); esperado 200 con permisos válidos (colección histórica, 27/10/2026).

## 2. Causa del fallo
Colección antigua sin token/rol correcto; sin diagnóstico definitivo en el reporte original.

## 3. Corrección aplicada
Colección corregida; el backend responde 401 sin sesión, 403 ciudadano, 200 admin (propuesta descartable) y 404 posterior.

## 4. Fecha de reejecución
31/10/2026 (H2); 01/11/2026 (PostgreSQL, según planilla).

## 5. Resultado de reejecución
401 / 403 / 200 / 404 según el caso.

## 6. Entorno utilizado
Newman H2 y PostgreSQL (históricos).

## 7. Evidencias
- Newman: https://drive.google.com/file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link
- Informe: https://docs.google.com/document/d/17Bll5j8Rnbv2NvAIEI_TZHBqiTc3e9Vh/edit?usp=drive_link

## 8. Pruebas de regresión relacionadas
- PropuestaAdjuntoIntegrationTest (borrado de propuesta con DELETE /propuestas/eliminar, H2)
- e2e/tests/roles.spec.ts::FrontAdmin elimina propuestas con el JWT administrativo sin cerrar la sesión (mocks) — PASS 07/11

## 9. Estado recomendado del issue
Mantener cerrado: problema de autenticación/colección.

## 10. Pendientes no verificados
- Newman no ejecutado el 07/11.
- La planilla lo describía como «issue abierto»; está cerrado.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
