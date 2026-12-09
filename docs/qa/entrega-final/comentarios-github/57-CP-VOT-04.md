# Actualización QA — 09/11/2026

_Comentario preparado para el issue #57 ([CP-VOT-04] No se expone identidad ni opción del votante). No publicado._

**Caso/Bug:** CP-VOT-04 / — (sin ID; FAIL de expectativa obsoleta)

## 1. Resultado original
FAIL el 16/10/2026 en el caso «Nombre visible del votante». La planilla conserva Status = FAIL.

## 2. Causa del fallo
Expectativa obsoleta: mostrar el nombre contradice el diseño de voto privado.

## 3. Corrección aplicada
El caso se reemplazó por privacidad de identidad y opción (sin nombre, sin idVoto, resultados solo agregados).

## 4. Fecha de reejecución
31/10/2026 (Newman H2) y 01/11/2026 (Newman PostgreSQL), registradas en el issue y la planilla; la privacidad del 01/11 es histórica y no fue reejecutada el 07/11.

## 5. Resultado de reejecución
Aserciones de privacidad PASS (histórico, H2 y PostgreSQL). 07/11 H2: la respuesta de voto no expone idVoto/voto/comprobante.

## 6. Entorno utilizado
H2 y PostgreSQL (histórico); UI mocks.

## 7. Evidencias
- Manual: https://drive.google.com/file/d/1WsixT1DuIWKzpCzbwdiJFj1Wsq75LwEc/view?usp=drive_link
- Newman: https://drive.google.com/file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link

## 8. Pruebas de regresión relacionadas
- FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir (H2)
- e2e/tests/participacion.spec.ts::vota una propuesta, la ve en «Mis votaciones» sin la opción elegida y no puede repetir el voto (mocks) (comprueba que «Mis votaciones» no muestra la opción)
- VotoServiceTest.registraVotoDeDebateSeparandoParticipacionYOpcion (H2) — PASS 07/11

## 9. Estado recomendado del issue
Tres señales contradictorias: label «status: not run» (vigente al 09/11), cuerpo «PASS» y planilla «FAIL». El FAIL corresponde al requisito ANTIGUO «nombre visible del votante» y se conserva como antecedente; el PASS corresponde al requisito VIGENTE de privacidad (JUnit/H2 y Playwright mocks el 07/11; Newman H2 31/10 y PostgreSQL 01/11 históricos). No son el mismo resultado.

## 10. Pendientes no verificados
- No hay prueba de privacidad en PostgreSQL ejecutada el 07/11.
- Resultados públicos agregados no revisados contra backend real en la auditoría.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
