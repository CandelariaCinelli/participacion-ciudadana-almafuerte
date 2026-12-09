# Actualización QA — 09/11/2026

_Comentario preparado para el issue #13 (HU-13 Inclusión de personas con discapacidad). No publicado._

**Caso/Bug:** CP-ACC-03 (solo en Trazabilidad) / —

## 1. Resultado original
Issue cerrado con la nota «PRUEBA DE NVIDIA» y un enlace a Drive. El cuerpo no detalla escenario, versión del lector de pantalla, fecha ni resultado. No hay FAIL registrado.

## 2. Causa del fallo
No aplica: no hay defecto registrado. «NVIDIA» parece un error de tipeo de NVDA (PENDIENTE DE VERIFICACIÓN).

## 3. Corrección aplicada
Solo para login ciudadano y formulario de votación, en la auditoría del 07/11 se corrigieron: labels asociados, anuncio de errores (role=alert), contraste de botón/error/foco/borde (medidos con la fórmula WCAG) y nombre accesible de la tarjeta de iniciativa y del grupo de voto. Detalle en docs/qa/ACCESIBILIDAD.md.

## 4. Fecha de reejecución
07/11/2026 (solo parte automatizada). Lector de pantalla: sin reejecución.

## 5. Resultado de reejecución
Automatizado: 6 tests de accesibilidad PASS (landing, login, errores/foco, formulario de voto en 4 anchos, ruta admin, login auditor), incluidos dentro de los 33 de Playwright. NVDA/JAWS: PENDIENTE DE VERIFICACIÓN.

## 6. Entorno utilizado
UI con mocks (Playwright + axe) y revisión de código. Lector de pantalla: manual, sin versión documentada.

## 7. Evidencias
- https://drive.google.com/file/d/1ZGLOhgdV2VXcnw8hdCh8mDBVfHwomZAh/view?usp=drive_link
- qa/evidence/2026-11-07/playwright-ui-final/html/index.html (local)
- docs/qa/ACCESIBILIDAD.md (local)

## 8. Pruebas de regresión relacionadas
- e2e/tests/accesibilidad.spec.ts: 6 tests (axe landing, login etiquetado en 4 anchos, errores y foco, voto en 4 anchos, ruta admin, login auditor)

## 9. Estado recomendado del issue
Recomendación para decisión humana: no considerar HU-13 validada por completo; mantener cerrado solo si se acepta la evidencia de Drive, o reabrir/etiquetar «validación pendiente» hasta revisar el video y repetir NVDA con versión y escenarios documentados.

## 10. Pendientes no verificados
- Revisión humana del video de Drive (no abierto en la auditoría).
- NVDA/JAWS con versión de navegador y lector.
- Criterios visuales (zoom, reflow, foco en todas las pantallas) fuera del alcance automático.
- El criterio de aceptación habla de interpretar «correctamente los elementos»: definir qué pantallas entran en alcance.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
