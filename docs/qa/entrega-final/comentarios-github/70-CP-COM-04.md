# Actualización QA — 09/11/2026

_Comentario preparado para el issue #70 ([CP-COM-04] Moderación comentario administrador). No publicado._

**Caso/Bug:** CP-COM-04 / BUG-001

## 1. Resultado original
FAIL en Sprint 3 (16/10/2026), BUG-001 / #29.

## 2. Causa del fallo
Ver #29: ausencia del control de moderación.

## 3. Corrección aplicada
Enlace textual rojo «Eliminar comentario» en FrontAdmin (DetallesIniciativa.tsx:178; el caso citaba :176).

## 4. Fecha de reejecución
01/11/2026

## 5. Resultado de reejecución
PASS manual (tania baez): eliminación confirmada con mensaje y contador (0) persistente.

## 6. Entorno utilizado
Manual + JUnit/H2.

## 7. Evidencias
- Evidencia 1: https://drive.google.com/file/d/1I8VBkNpd4K8AP_7KpfXZhyQYJmbLETTh/view
- JUnit: https://drive.google.com/drive/folders/1gggHHfW_aoALPgyl88NlIu1p54aKplpg?usp=drive_link
- Newman: https://drive.google.com/file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link

## 8. Pruebas de regresión relacionadas
- ComentarioAuthorizationIntegrationTest.administradorPuedeEliminarComentarioDeModeracion y relacionados
- ComentarioServiceTest.permiteAlAdministradorEliminarComentarioAjeno (H2/Mockito, PASS 07/11)

## 9. Estado recomendado del issue
Mantener cerrado. Reparar el enlace inválido «Evidencia 2» (http://cp-com-04/).

## 10. Pendientes no verificados
- Sin test de UI automatizado.
- Newman no ejecutado el 07/11.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
