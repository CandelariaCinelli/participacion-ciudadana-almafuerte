# Propuesta para actualizar la wiki de QA

**Propuesta solamente.** No se modificó la wiki, la planilla original ni los issues.

## Cambios sugeridos

1. **Separar estados por evidencia:** `Diseñado`, `Ejecutado UI-mock`, `Ejecutado H2`, `Ejecutado PostgreSQL QA`, `Fallido`, `Bloqueado`, `Pendiente reejecución`. No inferir estado ejecutado a partir de un issue cerrado.
2. **Hacer obligatoria la trazabilidad:** cada caso registra ID, HU/RF vigente, test/ruta, commit/versión, entorno y DB, fecha de ejecución, request/response anonimizado, resultado, enlace a artefacto fechado, bug asociado y reejecución posterior.
3. **Separar artefactos históricos y actuales:** no sobrescribir carpetas; usar `qa/evidence/YYYY-MM-DD_run/`, conservando HTML, JSON, XML, logs de aserciones, trace/video cuando se hayan generado.
4. **Mantener tres capas diferenciadas:** JUnit/H2, UI aislada con mocks y E2E integrado contra PostgreSQL QA. Los mocks no prueban autorización ni persistencia del backend.
5. **No reportar credenciales/tokens/PII:** usar cuentas de prueba sintéticas, sanitizar cuerpos de request/response, no exportar values de environments locales.
6. **Alinear Newman y repositorio:** documentar la ruta real de colección `qa/Almavota-Sprint4.postman_collection (1).json`, exigir URL QA explícita, tokens/roles verificados, reporter HTML instalado y JSON de salida con fecha.
7. **Alinear HU-13:** axe es evidencia automática parcial; conservar el enlace histórico existente hasta que una persona lo revise y agregar evidencia NVDA/JAWS con pasos, fecha y resultado. No cerrar criterios de lector de pantalla solo con axe.
8. **Alinear plan antiguo con contrato vigente:** retirar del criterio ejecutable la descarga PDF y el voto nominal; documentar participación privada, respuesta sin comprobante y omisión de la opción en “Mis votaciones”. La política DELETE de votos requiere una única decisión revisada por responsables.
9. **Auditar estados de issues #54/#61:** sus cuerpos declaran PASS posterior, pero la etiqueta continúa `status: not run`. Actualizar solo después de comprobar el artefacto y con revisión humana.

## Contenido propuesto para la wiki

- Cómo levantar un PostgreSQL descartable aislado en puerto independiente y verificar `current_database()`.
- Tabla de env vars por entorno, sin valores de secretos.
- Comandos exactos en [COMANDOS_REPRODUCCION.md](./COMANDOS_REPRODUCCION.md).
- Enlaces a matriz, reporte de cierre, bugs por revalidar y accesibilidad.
- Definiciones de `PASS`, `FAIL`, `BLOCKED` y `NOT RUN`, indicando si el resultado proviene de mocks, H2 o PostgreSQL.
