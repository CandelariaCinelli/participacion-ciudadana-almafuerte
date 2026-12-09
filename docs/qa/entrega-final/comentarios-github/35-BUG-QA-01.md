# Actualización QA — 09/11/2026

_Comentario preparado para el issue #35 (BUG-QA-01 — Newman: acceso administrativo con ciudadano devuelve 401 en lugar de 403). No publicado._

**Caso/Bug:** CP-AUT-05 (#43) / BUG-QA-01

## 1. Resultado original
GET /ciudadanos/traer tras login ciudadano devolvió 401 (32 ms); esperado 403 (colección histórica, 27/10/2026).

## 2. Causa del fallo
No se comprobó la transmisión del token; 401 no demuestra falla de autorización. Resuelto por ajuste de la colección (401 sin sesión / 403 sin rol). Sin defecto de backend demostrado.

## 3. Corrección aplicada
Colección corregida.

## 4. Fecha de reejecución
31/10/2026 (Newman H2); 01/11/2026 PostgreSQL (según planilla CP-AUT-05).

## 5. Resultado de reejecución
403 con token de ciudadano; 401 sin token.

## 6. Entorno utilizado
Newman H2 y PostgreSQL (históricos).

## 7. Evidencias
- Newman: https://drive.google.com/file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link
- Informe: https://docs.google.com/document/d/17Bll5j8Rnbv2NvAIEI_TZHBqiTc3e9Vh/edit?usp=drive_link
- JUnit: https://drive.google.com/drive/folders/1gggHHfW_aoALPgyl88NlIu1p54aKplpg?usp=drive_link

## 8. Pruebas de regresión relacionadas
- FlujosApiIntegrationTest.traerCiudadanoExigeRolAdministrador (H2, 401/403, PASS 07/11)
- e2e/tests/roles.spec.ts::una cuenta ciudadana no puede abrir la ruta administrativa (mocks) (mocks, PASS 07/11; solo UI)

## 9. Estado recomendado del issue
Mantener cerrado: problema de autenticación/colección.

## 10. Pendientes no verificados
- Newman no ejecutado el 07/11.
- El enlace «Newmna» del cuerpo del issue está truncado.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
