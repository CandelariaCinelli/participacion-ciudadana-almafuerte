# Actualización QA — 09/11/2026

_Comentario preparado para el issue #29 ([BUG-001] El Administrador no dispone de opción para moderar/eliminar comentarios). No publicado._

**Caso/Bug:** CP-COM-04 (#70) / BUG-001

## 1. Resultado original
FAIL (Sprint 3, 16/10/2026): el modal de detalle no ofrecía control de moderación al Administrador. Captura: https://github.com/user-attachments/assets/740fbd6d-c723-400b-9c2d-a07218bfa054

## 2. Causa del fallo
Funcionalidad de moderación ausente en la UI del administrador (según el reporte).

## 3. Corrección aplicada
Hoy FrontAdmin muestra el enlace textual «Eliminar comentario» (Frontend/FrontAdmin/src/components/DetallesIniciativa.tsx, línea 178 verificada en el código el 09/11). El issue esperaba «icono/botón»; el control vigente es un enlace de texto rojo.

## 4. Fecha de reejecución
01/11/2026 (reejecución manual registrada en CP-COM-04/#70).

## 5. Resultado de reejecución
PASS manual: el administrador ve el enlace, el comentario se elimina, aparece «El comentario se eliminó correctamente», el contador queda en (0) y persiste al reabrir.

## 6. Entorno utilizado
Manual (frontend). Backend: JUnit/H2.

## 7. Evidencias
- Evidencia 1 (#70): https://drive.google.com/file/d/1I8VBkNpd4K8AP_7KpfXZhyQYJmbLETTh/view
- JUnit (carpeta Drive): https://drive.google.com/drive/folders/1gggHHfW_aoALPgyl88NlIu1p54aKplpg?usp=drive_link
- Archivos citados en #70 (sin URL): VistadeComentarioAdmin.png, EliminacionComentario.png, ComentarioYaEliminado.png

## 8. Pruebas de regresión relacionadas
- ComentarioAuthorizationIntegrationTest.administradorPuedeEliminarComentarioDeModeracion
- ComentarioAuthorizationIntegrationTest.ciudadanoNoPuedeEliminarComentarioAjeno
- ComentarioAuthorizationIntegrationTest.visitanteNoPuedeEliminarComentarios
- ComentarioServiceTest.permiteAlAdministradorEliminarComentarioAjeno (todos H2/Mockito, PASS 07/11)

## 9. Estado recomendado del issue
Mantener cerrado; este issue no contiene enlace a la reejecución: agregarla (o referenciar #70).

## 10. Pendientes no verificados
- No hay test Playwright de moderación en la UI.
- La «Evidencia 2» de #70 apunta a un enlace inválido (http://cp-com-04/).
- Newman/PostgreSQL no reejecutados el 07/11.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
