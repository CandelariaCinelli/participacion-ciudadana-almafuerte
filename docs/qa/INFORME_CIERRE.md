# Informe de cierre — Auditoría QA Parcial 1

**Corte:** 2026-11-07. Este cierre resume exclusivamente verificaciones realizadas en esta sesión.

## Resultado por fase

| Fase | Resultado | Evidencia / límite |
|---|---|---|
| 1. Inventario técnico | Completa | Ver [AUDITORIA_INICIAL.md](./AUDITORIA_INICIAL.md). Inventariados backend, frontends, Maven, H2/PostgreSQL, Newman, Playwright, reportes y contratos. |
| 2. Newman | BLOCKED | No había backend en `8080`; `5432` escucha pero no está verificado como QA. No se enviaron requests ni se escribieron datos. No se generaron HTML/JSON/assertion summary nuevos. |
| 3. JUnit/JaCoCo | Completa para H2; PostgreSQL bloqueado | 66/66 aprobadas, 0 fallos/errores/omitidas. JaCoCo HTML/XML y Surefire XML/TXT nuevos. H2 en memoria; ninguna afirmación de ejecución integrada en PostgreSQL. |
| 4. Playwright | UI aislada completa; E2E real BLOCKED | 33/33 aprobadas con mocks. No se creó una suite integrada sin infraestructura y cuentas QA verificadas. No se usaron mocks como evidencia E2E. |
| 5. Accesibilidad | Automatizada parcial, revisión humana pendiente | 6 tests axe/teclado/responsive pasan. Se corrigieron problemas confirmados en el login y el modal/tarjeta de participación. NVDA/JAWS no ejecutados. |
| 6. Documentación/trazabilidad | Documentos locales creados; fuentes externas sin editar | Issues y links se inspeccionaron de forma selectiva. No se modificaron issues, planilla, wiki ni evidencia de Drive. |

## Tests ejecutados

- `Backend`: 66 JUnit, 66 aprobados, 0 fallos, 0 errores, 0 omitidos. Perfil test/H2.
- Playwright completo: 33 aprobados, 0 fallidos; API simulada. Incluye seis tests de accesibilidad y comprobaciones responsive a 375, 767, 768 y 1024 px.
- `Frontend/FrontCiud`: `npm run build` (TypeScript y Vite) aprobado.
- Newman: 0 requests ejecutados.
- E2E React + Spring Boot + PostgreSQL QA: 0 casos ejecutados.

## Reportes nuevos efectivamente generados

- [JUnit Surefire](../../qa/evidence/2026-11-07/backend/surefire/): 11 XML de suite y reportes TXT.
- [JaCoCo HTML](../../qa/evidence/2026-11-07/backend/jacoco/index.html) y [JaCoCo XML](../../qa/evidence/2026-11-07/backend/jacoco/jacoco.xml).
- [Playwright HTML UI aislada](../../qa/evidence/2026-11-07/playwright-ui-final/html/index.html) y resultados de ejecución en el mismo directorio `test-results`.
- Newman HTML/JSON: **no generados** en esta sesión. El reporte HTML de Playwright no es un reporte Newman.
- Trazas/video de la suite Playwright final: no generados; el reporter no produjo adjuntos en una corrida aprobada, `trace` está en `on-first-retry` y no hay configuración de video.

## Cobertura medida por JaCoCo

| Área aproximada por clases JaCoCo | Líneas cubiertas / totales | Cobertura |
|---|---:|---:|
| Global | 749 / 1272 | 58,88% |
| Ciudadano/Usuario | 48 / 125 | 38,40% |
| Autenticación | 144 / 173 | 83,24% |
| Propuesta | 324 / 397 | 81,61% |
| Debate | 2 / 142 | 1,41% |
| Comentarios | 50 / 78 | 64,10% |
| Votación | 75 / 111 | 67,57% |
| Administrador | 3 / 32 | 9,38% |
| Auditor | 3 / 32 | 9,38% |
| Resultados | 18 / 51 | 35,29% |

Las áreas se agruparon por nombres de clases; se pueden solapar conceptualmente. Los valores provienen del XML JaCoCo, no de estimaciones. Debate, administrador, auditor y resultados requieren pruebas focalizadas.

## Defectos confirmados y correcciones

- Login ciudadano: labels sin asociación explícita, errores sin anuncio `role=alert`, contraste insuficiente en botón/error/foco. Se asociaron controles, se añadió anuncio y se sustituyeron colores por valores medidos ≥ 6,25:1 para texto/control. El error pasó de 2,82:1 a 7,86:1.
- Tarjeta de propuesta: `aria-label` reemplazaba el texto visible y axe reportó `label-content-name-mismatch`. Se removió el override para que el nombre accesible incluya el texto visible.
- El grupo de botones de voto ahora tiene semántica `role=group`; el test comprueba nombre, orden de tabulación y activación con Enter.
- Newman: el script npm apuntaba a una colección y un environment inexistentes. Se corrigió el path de colección y se dejó de cargar por defecto un environment local con valores de credenciales.
- No se confirmó ningún defecto funcional del backend en esta sesión; las llamadas contra API real fueron deliberadamente omitidas.

## Incidente de evidencia

La primera ejecución JaCoCo/Surefire sobrescribió los reportes Surefire locales previos del 05/11 porque Maven ignoró el parámetro de destino pasado por CLI. Esa corrida aprobó 66 tests, pero el artefacto histórico original no pudo recuperarse desde el workspace ni Mercurial. La segunda ejecución se guardó en un directorio dedicado; el incidente queda registrado para no atribuir fecha histórica a resultados nuevos.

## Pendientes bloqueantes y manuales

1. Crear/confirmar una instancia PostgreSQL QA descartable en `127.0.0.1:55432`; no reutilizar el servicio no identificado de `5432`.
2. Arrancar Spring Boot con `SPRING_DATASOURCE_URL` explícita hacia esa instancia y cuentas sintéticas; confirmar `current_database()` antes de cualquier escritura.
3. A partir de esa infraestructura, ejecutar Newman con tokens autenticados, resultado HTML/JSON fechado y resumen de aserciones; separar 401, 403, 400 y 409.
4. Implementar y validar E2E real, incluyendo CRUD administrativo de ciudadanos. Hoy no existe esa evidencia.
5. Agregar y ejecutar en la colección Newman un caso de borrado exitoso de ciudadano sin participaciones; hoy solo se encontró el caso de bloqueo 409 cuando tiene participaciones.
6. Revalidar los casos `not run` y casos sin etiqueta en GitHub con fecha y artefacto enlazados; revisar la contradicción de los issues #54 y #61.
7. Confirmar con mantenedores el contrato DELETE de votos: el controller no publica ruta, pero la issue #37 mezcla 405 y 404/403.
8. Revisión humana NVDA/JAWS y criterios visuales/zoom/responsive completos.
9. Revisión humana de la planilla/issues/wiki; esta auditoría no los alteró.

Ver [BUGS_POR_REVALIDAR.md](./BUGS_POR_REVALIDAR.md), [COMANDOS_REPRODUCCION.md](./COMANDOS_REPRODUCCION.md) y [PROPUESTA_ACTUALIZACION_WIKI.md](./PROPUESTA_ACTUALIZACION_WIKI.md).
