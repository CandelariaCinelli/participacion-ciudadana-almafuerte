# Actualización QA — 09/11/2026

_Comentario preparado para el issue #34 (BUG-QA-02 — Newman: segundo voto devuelve 401 en lugar de 409). No publicado._

**Caso/Bug:** CP-VOT-02 (#55) / BUG-QA-02

## 1. Resultado original
Segundo POST /votos/propuesta obtuvo 401 (30 ms); esperado 409 con token válido (colección histórica, 27/10/2026).

## 2. Causa del fallo
Token/identidad de la colección antigua (ciudadano no verificado o token incorrecto); el 401 no demostraba que se alcanzara la regla de duplicidad. No se atribuye defecto de backend.

## 3. Corrección aplicada
Se corrigió la colección (login/verificación del ciudadano y uso del token).

## 4. Fecha de reejecución
31/10/2026 (Newman H2) y 01/11/2026 (PostgreSQL almavota_qa, documentado en el issue y la planilla).

## 5. Resultado de reejecución
409 en propuesta y debate; índices únicos uq_participacion_ciudadano_propuesta/_debate rechazan el duplicado (según issue).

## 6. Entorno utilizado
Newman en H2 y PostgreSQL (históricos). 07/11: solo JUnit/H2 y mocks.

## 7. Evidencias
- Newman: https://drive.google.com/file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link
- JUnit (carpeta): https://drive.google.com/drive/folders/1gggHHfW_aoALPgyl88NlIu1p54aKplpg?usp=drive_link
- Informe: https://docs.google.com/document/d/17Bll5j8Rnbv2NvAIEI_TZHBqiTc3e9Vh/edit?usp=drive_link

## 8. Pruebas de regresión relacionadas
- VotoServiceTest.rechazaVotoDuplicadoEnPropuestaConConflicto
- VotoServiceTest.rechazaVotoDuplicadoEnDebateConConflicto
- VotoServiceTest.convierteSoloLaViolacionDelIndiceUnicoDePropuestaEn409
- FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir (H2, PASS 07/11)

## 9. Estado recomendado del issue
Mantener cerrado: problema de autenticación/colección. Validación PostgreSQL vigente pendiente.

## 10. Pendientes no verificados
- Newman no ejecutado el 07/11; duplicado en PostgreSQL no reejecutado.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
