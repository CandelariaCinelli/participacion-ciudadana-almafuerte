# Actualización QA — 09/11/2026

_Comentario preparado para el issue #25 ([BUG-003] Adaptabilidad del diseño responsive en dispositivos móviles). No publicado._

**Caso/Bug:** CP-COM-05 (#71) / BUG-003

## 1. Resultado original
Sprint 3 (planilla: 16/10/2026): la interfaz no se adapta correctamente en móviles. Evidencia inicial: https://drive.google.com/file/d/1rZrRDPlWf6XyPOD9VUVg8tKPnJo7pl0P/view?usp=sharing

## 2. Causa del fallo
No identificada en el issue. Inconsistencias de metadatos: componente «Backend - Users API» (el problema es de frontend) y «Vinculado a: CP-PRO-05» (el caso real es CP-COM-05).

## 3. Corrección aplicada
Según la planilla existen breakpoints responsive en FrontCiud y FrontAdmin; no se identificó un cambio puntual enlazado al issue.

## 4. Fecha de reejecución
31/10/2026 (videos enlazados en este issue); 01/11/2026 (PASS manual de CP-COM-05 en la planilla y #71).

## 5. Resultado de reejecución
PASS manual con observaciones: modal en 375 px en una columna y sin desborde horizontal; a 375 px los botones de voto no se aprecian con claridad en los cuadros revisados; el video «778» supera el umbral < 768 (sirve solo de control).

## 6. Entorno utilizado
Manual; navegador/dispositivo no documentados.

## 7. Evidencias
- Vista 778: https://drive.google.com/file/d/1Hy2oAyQRxJ3NuiklrK9ym8n8grE2svkB/view?usp=drive_link
- Vista 375: https://drive.google.com/file/d/1qdnSlI_vVulzR2dos33Z7tfGxj-F4rNX/view?usp=drive_link
- Vista 1024: https://drive.google.com/file/d/1T2gPiYUGJnc-5xa0NkWs_8pZqcYpxnzQ/view?usp=drive_link
- Evidencia inicial: https://drive.google.com/file/d/1rZrRDPlWf6XyPOD9VUVg8tKPnJo7pl0P/view?usp=sharing

## 8. Pruebas de regresión relacionadas
- e2e/tests/accesibilidad.spec.ts::formulario de acceso ciudadano expone controles etiquetados y se adapta a cuatro anchos (mocks)
- e2e/tests/accesibilidad.spec.ts::formulario de votación tiene controles accesibles y no desborda en cuatro anchos (mocks) — ambos 375/767/768/1024 px, PASS 07/11; no cubren el modal de comentarios ni toda la app.

## 9. Estado recomendado del issue
Se puede mantener cerrado con la observación de usabilidad registrada; corregir en el issue el componente y el caso vinculado.

## 10. Pendientes no verificados
- Revisión visual humana de los botones de voto a 375 px.
- Prueba a 767 px real (el video corresponde a 778 px).
- Automatizar el modal de comentarios en móvil.
- Aclarar breakpoints/commit de la corrección.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
