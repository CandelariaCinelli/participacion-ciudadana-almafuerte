# Actualización QA — 09/11/2026

_Comentario preparado para el issue #62 ([CP-RES-01] Gráficos públicos de resultados). No publicado._

**Caso/Bug:** CP-RES-01 / BUG-002

## 1. Resultado original
FAIL en Sprint 3 (16/10/2026), BUG-002 / #28.

## 2. Causa del fallo
No documentada.

## 3. Corrección aplicada
Ver #28; contrato vigente: barras horizontales con cantidad y porcentaje.

## 4. Fecha de reejecución
01/11/2026 (este issue y la planilla); #28 indica 31/10/2026.

## 5. Resultado de reejecución
PASS manual (A favor 1 · 100.0%, En contra 0 · 0.0%, Total: 1 voto).

## 6. Entorno utilizado
Manual.

## 7. Evidencias
- ManualAntes: https://drive.google.com/file/d/1Vt4JKz3m-CGDrxVltDk0McTo_iVq6rPV/view?usp=drive_link
- ManualDespues: https://drive.google.com/file/d/1RUDMPuxnmj82JSAT8m8Y1P0RJnxZISmd/view?usp=drive_link
- Newman: https://drive.google.com/file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link
- html-report: https://drive.google.com/drive/folders/1pBGclBeq-MFkLY7hnLUk7mgEh81bFsmB?usp=drive_link

## 8. Pruebas de regresión relacionadas
- e2e/tests/participacion.spec.ts::una visita consulta resultados agregados sin sesión y necesita ingresar para votar (mocks) (PASS 07/11, mocks)
- ComentarioAuthorizationIntegrationTest.resultadosAgregadosSonPublicosYLaTrazabilidadSigueRestringida (H2)

## 9. Estado recomendado del issue
Mantener cerrado con status pass; conservar BUG-002 y su FAIL inicial. Actualizar el nombre del test citado.

## 10. Pendientes no verificados
- Sin E2E real; el test mock no comprueba el tipo de gráfico.
- Newman no ejecutado el 07/11.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
