# Actualización QA — 09/11/2026

_Comentario preparado para el issue #54 ([CP-VOT-01] Voto en propuesta es privado y no devuelve comprobante). No publicado._

**Caso/Bug:** CP-VOT-01 / BUG-E2E-01

## 1. Resultado original
Manual 16/10/2026 (modelo antiguo con comprobante PDF, descartado). Bug vinculado BUG-E2E-01 (FAIL automatizado 23/10).

## 2. Causa del fallo
Expectativa obsoleta: el diseño vigente es voto privado sin comprobante PDF.

## 3. Corrección aplicada
Caso reformulado: HTTP 200 con {mensaje}; sin idVoto, sin comprobante y sin opción elegida; la participación aparece en /participaciones/mias sin la opción.

## 4. Fecha de reejecución
31/10/2026 (Playwright mocks + Newman H2) y 01/11/2026 (Newman PostgreSQL, según el issue). 07/11: solo JUnit/H2 y mocks.

## 5. Resultado de reejecución
PASS con mocks y H2; PostgreSQL histórico. 07/11: tests relacionados PASS.

## 6. Entorno utilizado
UI mocks, H2, PostgreSQL (histórico).

## 7. Evidencias
- Manual: https://drive.google.com/file/d/1OUi30LnWGe0jHiPL9kIzaZoUfYqyO-z6/view?usp=drive_link
- Newman: https://drive.google.com/file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link
- html-report: https://drive.google.com/drive/folders/1pBGclBeq-MFkLY7hnLUk7mgEh81bFsmB?usp=drive_link
- qa/evidence/2026-11-07/playwright-ui-final/html/index.html (local, 07/11)

## 8. Pruebas de regresión relacionadas
- e2e/tests/participacion.spec.ts::vota una propuesta, la ve en «Mis votaciones» sin la opción elegida y no puede repetir el voto (mocks)
- FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir (verifica ausencia de idVoto/voto/comprobante, H2)
- VotoServiceTest.registraVotoValidoEnPropuestaActiva (el mensaje contiene «participación», H2) — PASS 07/11

## 9. Estado recomendado del issue
Consulta a la API pública el 09/11/2026: #54 no muestra hoy etiqueta de resultado (la matriz del 07/11 registraba «status: not run»). Sugerido, tras revisión humana: etiqueta «pass (mocks/H2; PostgreSQL histórico)» y actualizar el nombre del test.

## 10. Pendientes no verificados
- E2E real con backend y PostgreSQL QA: no ejecutado.
- Newman no ejecutado el 07/11.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
