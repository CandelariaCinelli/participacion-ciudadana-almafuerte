# Pendientes reales — actualizado 09/11/2026 (v2)

1. Newman no ejecutado el 07/11; los resultados del 01/11 (PostgreSQL almavota_qa) y 31/10 (H2) son históricos documentados, no inspeccionados directamente. Ninguna prueba con mocks valida PostgreSQL.
2. E2E real React + Spring Boot + PostgreSQL QA: no implementado/ejecutado (BLOCKED, sin PostgreSQL QA aislada confirmada).
3. Validación HTTP de la ruta retirada de eliminación de votos (404/403) en PostgreSQL QA — BUG-QA-03 / #37 / CP-VOT-08. Unificar el texto 405 vs 404/403.
4. HU-13 / #13: revisión humana del video de Drive y NVDA/JAWS con versión y escenarios; «NVIDIA» probable error de tipeo.
5. Colección Newman sin caso de borrado exitoso de ciudadano sin participaciones; sin CRUD de ciudadanos en Playwright.
6. Fechas: CP-RES-01/#28 (31/10 vs 01/11) y BUG-E2E (27/10 vs 31/10).
7. CP-AUT-06: fecha «11/1/0206»; CP-AUT-08: Status NOT RUN con resultados declarados; totales Newman 56/71, 58/73, 60/76 inconsistentes.
8. Etiquetas en GitHub (API 09/11): #57 conserva «status: not run» con cuerpo PASS y planilla FAIL (requisito antiguo); #54 y #61 ya no tienen etiqueta de resultado (la matriz del 07/11 las registraba como «not run»; `MATRIZ_TRAZABILIDAD.md` y `BUGS_POR_REVALIDAR.md` quedan desactualizados en ese punto).
9. #25: componente «Backend - Users API» y caso «CP-PRO-05» erróneos (debe ser CP-COM-05). #70: «Evidencia 2» con enlace inválido. #32/#33 comparten el mismo enlace de captura. #35: enlace truncado.
10. Sin test automatizado: límite de 5 imágenes (CP-PRP-02), CP-RES-02/03, moderación de comentarios en UI, carga de imágenes (CP-PRP-01), voto en contra exitoso en propuesta (CP-VOT-03 cubre solo debate).
11. La planilla contiene un correo y contraseñas de prueba (columna J de un caso de ciudadano): revisar y retirar si corresponde. No se copiaron.
12. La hoja «Inventario evidencias» citada en el Checklist no existe.
13. Los enlaces de Drive no fueron abiertos; su contenido no se verificó.
14. Los Surefire históricos del 05/11 fueron sobrescritos localmente por la corrida del 07/11 (recuperar de Drive).
15. Hay 32 casos, no 25.
16. **Respaldo original ausente:** `PLANILLA_ORIGINAL_RESPALDO_2026-11-09.xlsx` (SHA256 B6026144A06698849D3239A1A4927A8B3FAE1E7654033A52032DA3AF8EFB91FC) ya no está en la carpeta y la descarga anónima de Drive devuelve ahora una página de acceso. Restaurar desde el historial de versiones de Drive. La copia `Planilla Test Case.xlsx` (14:22) es una versión anterior distinta (Status PASS en CP-VOT-04, CP-RES-01 y CP-COM-04): no es el respaldo.
17. La planilla v1 tiene fecha de modificación 22:22, posterior a su generación; la v2 se construyó sobre ese estado (copia congelada v1).
