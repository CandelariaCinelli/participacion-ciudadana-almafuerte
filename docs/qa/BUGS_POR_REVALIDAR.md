# Bugs y casos por revalidar

No se abrió ni cerró ningún issue. Los estados de abajo distinguen lo reportado históricamente de la verificación actual.

| Issue | Registro histórico | Observación de consistencia | Revalidación requerida |
|---|---|---|---|
| [#32 BUG-E2E-01](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/32) | Fallo Playwright inicial al combinar voto, comprobante y duplicado; el issue dice que la captura carece de aserción/trace. Reejecución posterior declarada PASS con mocks/Newman y PostgreSQL. | El reporte local previo es del 03/11, pero esta sesión solo ejecutó UI mock. El contrato de comprobante cambió. | Ejecutar flujo real sin exigir PDF ni voto nominal y archivar trace/video. |
| [#33 BUG-E2E-02](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/33) | Fallo inicial de acceso a ruta administrativa; cerrado. | Revalidación en esta sesión fue Playwright UI mock, no API. | Validar con JWT real de ciudadano y administrador en QA. |
| [#34 BUG-QA-02](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/34) | Segundo voto histórico dio 401; issue atribuye causa a token/identidad y declara después 409 en PostgreSQL. | Cerrado, pero no reejecutado en esta sesión. | Repetir dos votos con el mismo ciudadano/token y comprobar primer 200, segundo 409 y una participación. |
| [#35 BUG-QA-01](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/35) | Acceso admin con ciudadano dio 401; el propio issue aclara que no se confirmó transmisión del token. | 401 no demuestra autorización fallida; una reejecución histórica está enlazada, no inspeccionada. | Token CIUDADANO válido a ruta admin → 403; sin token → 401. |
| [#36 BUG-QA-04](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/36) | Borrado de propuesta dio 401; issue atribuye colección antigua sin rol/token correcto. | Reejecución histórica declarada; no actual. | Admin → status de contrato y persistencia en DB QA; ciudadano → 403. Solo propuesta descartable sin votos. |
| [#37 BUG-QA-03](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/37) | Expectativa histórica de borrar voto 200; el cuerpo menciona 405, luego decisión 404 admin / 403 ciudadano. | Contradicción interna. `VotoController` no tiene mapping DELETE; `VotoService.eliminarVoto` interno lanza 405, pero no se invoca por ruta HTTP. | Confirmar contrato mediante petición autorizada en QA aislada y actualizar documentación después de revisión humana. |
| [#38 BUG-QA-05](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/38) | Borrado de ciudadano dio 401; reejecución describe rechazo 409 si hay participaciones. | No se ejecutó CRUD contra API real. | En QA aislada probar: sin participaciones puede borrarse; con participaciones 409 sin borrar participaciones/votos. |
| [#45 CP-AUT-07](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/45) | Caso para borrar ciudadano con participaciones. | La colección actual cubre el bloqueo 409, pero no se encontró un caso de borrado exitoso sin participaciones; tampoco hay CRUD de ciudadanos en Playwright. | Agregar el caso seguro de ciudadano sintético sin participaciones y ejecutarlo únicamente en QA descartable. |
| [#54 CP-VOT-01](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/54) | Cuerpo declara Newman 56/71 y luego PASS en PostgreSQL QA, y explica que ya no hay PDF. | Etiqueta aún `status: not run`. | Conciliar etiqueta/cuerpo manualmente; correr suite fechada de nuevo en QA. |
| [#61 CP-VOT-08](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/61) | Cuerpo declara Newman PASS PostgreSQL y contrato 404/403. | Etiqueta aún `status: not run`; texto también describe 405 en sección histórica. | Conciliar, confirmar ruta actual, guardar nuevo resultado. |
| [#13 HU-13](https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/13) | Cerrado con un enlace Drive titulado “PRUEBA DE NVIDIA”. | El cuerpo no detalla escenario, criterios medidos, versión, fecha ni resultado lector de pantalla. El enlace no fue accesible/verificado en esta sesión; no se supone que falte. | Revisión humana de evidencia existente y NVDA/JAWS; mantener estado bajo decisión humana. |

## Casos sin reejecución actual

Las etiquetas visibles de #39–71 incluyen 11 casos `status: not run` y los issues #44, #57 y #67 sin etiqueta de resultado; los 33 están cerrados. Esos estados se transcriben en [MATRIZ_TRAZABILIDAD.md](./MATRIZ_TRAZABILIDAD.md). No se cambió ninguna etiqueta.

## Contrato antiguo frente al actual

- Historias/plan antiguo: comprobante PDF y voto nominal/identificable.
- Contrato actual descrito por README y issue #54: la API solo devuelve un mensaje; no devuelve comprobante, id de voto ni opción asociable al ciudadano; `GET /participaciones/mias` omite la opción.
- El issue #37 y la documentación histórica divergen entre 405 y 404/403 para DELETE. No se debe cambiar la lógica del voto ni introducir una ruta para satisfacer una expectativa antigua.
