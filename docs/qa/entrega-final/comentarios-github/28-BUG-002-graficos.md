# Actualización QA — 09/11/2026

_Comentario preparado para el issue #28 ([BUG-002] Visualización pública de gráficos de resultados). No publicado._

**Caso/Bug:** CP-RES-01 (#62) / BUG-002

## 1. Resultado original
FAIL (Sprint 3, 16/10/2026): no se muestran los gráficos de barras con porcentajes. Evidencia: https://github.com/user-attachments/assets/48c2ec92-26fc-470a-82cc-d274399cf71a

## 2. Causa del fallo
No documentada en el issue. En la planilla se aclara que el asunto es de gráficos públicos, no del nombre del votante.

## 3. Corrección aplicada
No hay commit enlazado. El diseño vigente usa barras horizontales (cantidad y porcentaje) visibles aun con la propuesta «En progreso»; el resultado esperado del issue («barras/circulares interactivos») es más amplio que el contrato actual.

## 4. Fecha de reejecución
31/10/2026 según este issue; 01/11/2026 según planilla y #62. Fecha definitiva: PENDIENTE DE VERIFICACIÓN.

## 5. Resultado de reejecución
PASS manual: invitado ve «A favor 1 · 100.0%», «En contra 0 · 0.0%», «Total: 1 voto» e «Iniciar sesión para votar».

## 6. Entorno utilizado
Manual.

## 7. Evidencias
- Reejecución (ManualDespues): https://drive.google.com/file/d/1RUDMPuxnmj82JSAT8m8Y1P0RJnxZISmd/view?usp=drive_link
- ManualAntes: https://drive.google.com/file/d/1Vt4JKz3m-CGDrxVltDk0McTo_iVq6rPV/view?usp=drive_link
- Captura inicial: https://github.com/user-attachments/assets/48c2ec92-26fc-470a-82cc-d274399cf71a

## 8. Pruebas de regresión relacionadas
- e2e/tests/participacion.spec.ts::una visita consulta resultados agregados sin sesión y necesita ingresar para votar (mocks; verifica 3 · 75.0% y 1 · 25.0%, sin token; PASS 07/11; no verifica el tipo de gráfico)
- ComentarioAuthorizationIntegrationTest.resultadosAgregadosSonPublicosYLaTrazabilidadSigueRestringida (H2, PASS 07/11)

## 9. Estado recomendado del issue
Mantener cerrado; el FAIL original se conserva como antecedente. Unificar la fecha de reejecución y ajustar el texto esperado a «barras».

## 10. Pendientes no verificados
- Validación de barras en una prueba con backend real.
- Cobertura JaCoCo del área de resultados: 35,29 % (07/11).
- Resolver 31/10 vs 01/11.

_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._

## Aclaración de entornos (segunda pasada, 09/11/2026)
Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 (resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.
