# Actualización QA — 09/11/2026

_Comentario preparado para el issue #71 ([CP-COM-05] Responsive modal y comentarios). No publicado._

**Caso/Bug:** CP-COM-05 / BUG-003

## 1. Resultado original
FAIL en Sprint 3 (16/10/2026), BUG-003 / #25.

## 2. Causa del fallo
Ver #25.

## 3. Corrección aplicada
Ver #25 (breakpoints responsive).

## 4. Fecha de reejecución
01/11/2026

## 5. Resultado de reejecución
PASS manual con observaciones (Gerardo Gigena). La validación visual no elimina observaciones de usabilidad.

## 6. Entorno utilizado
Manual.

## 7. Evidencias
- Vista 375: https://drive.google.com/file/d/1qdnSlI_vVulzR2dos33Z7tfGxj-F4rNX/view?usp=drive_link
- Vista 778: https://drive.google.com/file/d/1Hy2oAyQRxJ3NuiklrK9ym8n8grE2svkB/view?usp=drive_link
- Vista 1024: https://drive.google.com/file/d/1T2gPiYUGJnc-5xa0NkWs_8pZqcYpxnzQ/view?usp=drive_link

## 8. Pruebas de regresión relacionadas
- accesibilidad.spec.ts: login y formulario de votación a 375/767/768/1024 px (mocks, PASS 07/11); no cubre el modal de comentarios.

## 9. Estado recomendado del issue
Mantener cerrado con la observación pendiente; la herramienta citada «Playwright viewport 375/768» está PENDIENTE para este modal.

## 10. Pendientes no verificados
- Botones de voto a 375 px.
- Video 778 px en lugar de 767 px.
- Automatización del modal de comentarios.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
