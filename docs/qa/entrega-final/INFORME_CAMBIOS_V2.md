# Informe de cambios — segunda pasada de consistencia (v1 → v2)

Base: `PLANILLA_QA_ACTUALIZADA_2026-11-09_v1.xlsx` (copia congelada de la planilla antes de esta pasada). Resultado: `PLANILLA_QA_ACTUALIZADA_2026-11-09_v2.xlsx`. Cambios locales; Drive y GitHub no fueron modificados.

## Verificaciones
| Hoja | Hipervínculos v1/v2/copia 14:22 | Validaciones v1/v2 | Form. condicionales v1/v2 | Combinadas iguales | Fórmulas v2 |
|---|---|---|---|---|---|
| Autenticación y Roles | 10/10/10 | 2/2 | 1/1 | sí | 0 |
| Consultas y Propuestas | 8/8/8 | 2/2 | 1/1 | sí | 0 |
| Votación | 11/11/11 | 2/2 | 1/1 | sí | 0 |
| Resultados y Auditoría | 6/6/6 | 2/2 | 1/1 | sí | 0 |
| Comunicación y Comentarios | 7/7/7 | 2/2 | 1/1 | sí | 0 |
| Bugs y reejecuciones | 0/0/0 | 0/0 | 0/0 | sí | 0 |
| Trazabilidad | 6/6/6 | 0/0 | 0/0 | sí | 0 |
| Checklist entrega | 0/0/0 | 0/0 | 0/0 | sí | 0 |
| Reejecuciones finales | 0/0/— | 0/0 | 0/0 | sí | 0 |

- Casos: v1 32, v2 32 (idénticos: True).
- Hojas v2 (9): Autenticación y Roles, Consultas y Propuestas, Votación, Resultados y Auditoría, Comunicación y Comentarios, Bugs y reejecuciones, Trazabilidad, Checklist entrega, Reejecuciones finales
- Status (M), Evidencia (Q) y Fecha (T) idénticos entre v1 y v2: True. FAIL en Status v2: 3.
- Residuos operativos contradictorios en G/J de «Bugs y reejecuciones»: ninguno (los originales están preservados en R y S).
- Historial R/S igual al contenido G/J de v1: True.

## Celdas existentes modificadas (28)
| Hoja | Celda | Antes (v1) | Después (v2) |
|---|---|---|---|
| Votación | V7 | Reformulado por el modelo de voto privado; el test Playwright citado en la versión anterior ya no existe. ⏎ [Actualización QA 09/11/2026] Referencia de test actualizada al nombre real (la versión anterior citaba un test inexistente). | Reformulado por el modelo de voto privado; el test Playwright citado en la versión anterior ya no existe. ⏎ [Actualización QA 09/11/2026] Referencia de test actualizada al nombre real (la versión anterior citaba un test inexistente). ⏎ [Actualización QA 09/11/2026 — v2] Revisión de correspondencia: el título «voto en contra» SÍ corresponde al test asociado, que es un voto en un DEBATE con la opción «En contra»: Playwright (mocks) participacion.spec.ts hace clic en «En contra» y verifica el cuerpo {idDebate: 21, voto: EN_CONTRA} (líneas 292-294); la colección Newman envía EN_CONTRA al debate (línea 206); VotoServiceTest.registraVotoDeDebateSeparandoParticipacionYOpcion usa TipoVoto.EN_CONTRA  |
| Votación | V8 | Reemplaza al caso 'Nombre visible del votante' (FAIL 16/10), que contradice el diseño actual.  ⏎ [Actualización QA 09/11/2026] Status FAIL original (16/10) conservado: correspondía al caso «Nombre visible del votante», contrario al diseño de voto privado. El caso fue reformulado a privacidad (sin identidad ni opción). Resultados posteriores: Newman | Reemplaza al caso 'Nombre visible del votante' (FAIL 16/10), que contradice el diseño actual.  ⏎ [Actualización QA 09/11/2026 — v2] DOS RESULTADOS DISTINTOS, NO INTERCAMBIABLES. (1) FAIL (col. M, 16/10/2026) = caso/requisito ANTIGUO «Nombre visible del votante» (el votante aparece con nombre), que contradice el voto privado; se conserva como antecedente y NO se convirtió en PASS. (2) PASS posteriores = requisito VIGENTE de privacidad (sin identidad ni opción del votante). Automatizados el 07/11/2026: JUnit/H2 FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir (la respuesta no expone idVoto/voto/comprobante) y Playwright con mocks «vota una propuesta, la ve en «Mis votacion |
| Bugs y reejecuciones | J2 | Crear Issue histórico y cerrarlo con captura de reejecución; no afirmar causa raíz sin trace. | Sin acción de crear/cerrar: Issue #32 ya cerrado. Pendiente: E2E real y revalidación en PostgreSQL QA. No afirmar causa raíz sin trace. |
| Bugs y reejecuciones | J3 | Crear Issue histórico y cerrarlo con captura de reejecución; no afirmar causa raíz sin trace. | Sin acción de crear/cerrar: Issue #33 ya cerrado. Pendiente: autorización real en E2E. No afirmar causa raíz sin trace. |
| Bugs y reejecuciones | G4 | Resuelto en la colección (401 sin sesión / 403 con rol insuficiente) | Resuelto en la colección (401 sin sesión / 403 con rol insuficiente). Issue #35 CERRADO en GitHub (01/11/2026). |
| Bugs y reejecuciones | J4 | Cerrar con la evidencia de Newman. | Issue #35 ya cerrado con evidencia Newman histórica. Pendiente: reejecutar Newman vigente (no ejecutado 07/11). |
| Bugs y reejecuciones | G5 | Resuelto en la colección (Issue #34 sigue abierto en GitHub) | Resuelto en la colección. Issue #34 CERRADO en GitHub (01/11/2026; ver historial en col. R). |
| Bugs y reejecuciones | J5 | Cerrar Issue #34 con la evidencia. | Issue #34 ya cerrado con evidencia Newman histórica. Pendiente: reejecutar duplicado 409 y unicidad en PostgreSQL QA. |
| Bugs y reejecuciones | G6 | Resuelto: contrato actualizado | Resuelto: contrato actualizado. Issue #37 CERRADO en GitHub (01/11/2026). |
| Bugs y reejecuciones | J6 | Cerrar Issue #37 con la evidencia. | Issue #37 ya cerrado. Pendiente: verificar HTTP 404/403 de la ruta retirada en PostgreSQL QA (no ejecutado) y unificar 405 vs 404/403 en el issue. |
| Bugs y reejecuciones | G7 | Resuelto en la colección (Issue #36 sigue abierto en GitHub) | Resuelto en la colección. Issue #36 CERRADO en GitHub (01/11/2026; ver historial en col. R). |
| Bugs y reejecuciones | J7 | Cerrar Issue #36 con la evidencia. | Issue #36 ya cerrado con evidencia Newman histórica. Pendiente: reejecutar Newman vigente (no ejecutado 07/11). |
| Bugs y reejecuciones | G8 | Resuelto en la colección (sin Issue) | Resuelto en la colección. Issue #38 CERRADO en GitHub (01/11/2026; ver historial en col. R). |
| Bugs y reejecuciones | J8 | Cerrar Issue #38 con la evidencia. | Issue #38 ya cerrado. Pendiente: caso de borrado exitoso sin participaciones en Newman y reejecución vigente. |
| Bugs y reejecuciones | J9 | Reejecutar CP-COM-04. | CP-COM-04 ya reejecutado manualmente el 01/11/2026 (PASS); #29 cerrado. Pendiente: test UI automatizado y enlace de la reejecución en #29. |
| Bugs y reejecuciones | Q9 | Control actual: enlace textual, no icono. | Control actual: enlace textual, no icono. La col. H cita DetallesIniciativa.tsx:176 (texto histórico); la línea verificada el 09/11 es :178. |
| Bugs y reejecuciones | J10 | Reejecutar CP-RES-01. | CP-RES-01 ya reejecutado manualmente (PASS); #28 cerrado. Pendiente: unificar fecha 31/10 vs 01/11 y E2E real. |
| Bugs y reejecuciones | J11 | Reejecutar CP-COM-05. | CP-COM-05 ya reejecutado manualmente 01/11/2026 con observaciones; #25 cerrado. Pendiente: botones de voto a 375 px y automatizar el modal. |
| Reejecuciones finales | K6 | UI mocks / H2 / PostgreSQL (histórico) | UI mocks / H2 / PostgreSQL (solo Newman 01/11, histórico) |
| Reejecuciones finales | K8 | H2 / PostgreSQL (histórico) | H2 / PostgreSQL (solo Newman 01/11, histórico) |
| Reejecuciones finales | K9 | H2 / PostgreSQL (histórico) | H2 / PostgreSQL (solo Newman 01/11, histórico) |
| Reejecuciones finales | K10 | H2 / PostgreSQL (histórico) | H2 / PostgreSQL (solo Newman 01/11, histórico) |
| Reejecuciones finales | K11 | H2 / PostgreSQL (histórico) | H2 / PostgreSQL (solo Newman 01/11, histórico) |
| Reejecuciones finales | K12 | H2 / PostgreSQL (histórico) | H2 / PostgreSQL (solo Newman 01/11, histórico) |
| Reejecuciones finales | K13 | UI mocks / H2 / PostgreSQL (histórico) | UI mocks / H2 / PostgreSQL (solo Newman 01/11, histórico) |
| Reejecuciones finales | D14 | FAIL | FAIL (requisito antiguo «nombre visible»; caso reemplazado por privacidad) |
| Reejecuciones finales | I14 | Aserciones de privacidad PASS (histórico, H2 y PostgreSQL). 07/11 H2: la respuesta de voto no expone idVoto/voto/comprobante. | PASS del requisito VIGENTE de privacidad: JUnit/H2 y Playwright mocks (07/11, automatizados); Newman H2 31/10 y PostgreSQL 01/11 (históricos). No es una reejecución del requisito antiguo, cuyo FAIL se conserva. |
| Reejecuciones finales | K14 | manual / H2 / PostgreSQL (histórico) | manual / H2 / PostgreSQL (solo Newman 01/11, histórico) |

## Celdas nuevas
- Bugs y reejecuciones: cabeceras R1 y S1; R2:S11 con el estado y la acción originales (columnas G y J de v1).
