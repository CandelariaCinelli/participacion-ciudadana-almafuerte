# Actualización QA — 09/11/2026

_Comentario preparado para el issue #37 (BUG-QA-03 — Newman: limpieza de voto incompatible con inmutabilidad). No publicado._

**Caso/Bug:** CP-VOT-08 (#61) / BUG-QA-03

## 1. Resultado original
DELETE /votos/eliminar/{id} devolvió 401 (7 ms); la colección histórica esperaba 200 (27/10/2026).

## 2. Causa del fallo
Expectativa obsoleta (los votos son inmutables y la ruta de borrado fue retirada con el voto privado) más un 401 que impedía ver el contrato.

## 3. Corrección aplicada
Decisión documentada: contrato 404 (administrador) / 403 (ciudadano); no se reintrodujo ruta. El cuerpo del issue aún menciona 405 como «contrato actual» y a la vez 404/403: contradicción interna.

## 4. Fecha de reejecución
31/10/2026 (Newman H2) y 01/11/2026 (PostgreSQL, según planilla). NO reverificado el 07/11.

## 5. Resultado de reejecución
404/403 documentado como histórico. Revisión de código 07/11: VotoController no tiene mapping DELETE; VotoService.eliminarVoto lanza 405 internamente (no accesible por HTTP).

## 6. Entorno utilizado
Newman H2/PostgreSQL (histórico). 07/11: solo análisis de código y JUnit/H2 a nivel de servicio.

## 7. Evidencias
- Newman: https://drive.google.com/file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link
- Informe: https://docs.google.com/document/d/17Bll5j8Rnbv2NvAIEI_TZHBqiTc3e9Vh/edit?usp=drive_link

## 8. Pruebas de regresión relacionadas
- VotoServiceTest.rechazaEliminarUnVotoParaConservarSuInmutabilidad (H2/Mockito, PASS 07/11; nivel servicio, no valida el status HTTP)

## 9. Estado recomendado del issue
Cierre aceptable solo como «expectativa obsoleta / decisión de diseño». Recomendado: agregar etiqueta de validación pendiente hasta confirmar el status HTTP en PostgreSQL QA.

## 10. Pendientes no verificados
- Validación HTTP 404/403 sobre PostgreSQL QA: NO ejecutada el 07/11.
- Unificar el texto 405 vs 404/403 en el issue y la wiki.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
