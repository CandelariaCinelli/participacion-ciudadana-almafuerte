# -*- coding: utf-8 -*-
"""Datos comprobados para la actualización de planilla y comentarios (09/11/2026).
Todo dato proviene de: planilla respaldada, cuerpos de issues leídos por la API pública de GitHub,
código/tests del repositorio y reportes locales de qa/evidence/2026-11-07."""

GH = 'https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte/issues/'
PV = 'PENDIENTE DE VERIFICACIÓN'

D = 'https://drive.google.com/'
NEWMAN = D + 'file/d/1QlzwAls9nu1qyHOLtP6MC3I1aQEpGXjv/view?usp=drive_link'
JUNIT_F = D + 'drive/folders/1gggHHfW_aoALPgyl88NlIu1p54aKplpg?usp=drive_link'
PW_F = D + 'drive/folders/1pBGclBeq-MFkLY7hnLUk7mgEh81bFsmB?usp=drive_link'
INFORME = 'https://docs.google.com/document/d/17Bll5j8Rnbv2NvAIEI_TZHBqiTc3e9Vh/edit?usp=drive_link'
E2E01_CAP = D + 'file/d/1VwRFLhEVVsowORc-LBZidWqeAV1GvdNs/view?usp=drive_link'
E2E02_REEX = D + 'file/d/1vXdAtaEOPpZAWfpqXbZ65iPs0JJY4A8z/view?usp=drive_link'
RES_REEX = D + 'file/d/1RUDMPuxnmj82JSAT8m8Y1P0RJnxZISmd/view?usp=drive_link'
RES_ANTES = D + 'file/d/1Vt4JKz3m-CGDrxVltDk0McTo_iVq6rPV/view?usp=drive_link'
RES_IMG = 'https://github.com/user-attachments/assets/48c2ec92-26fc-470a-82cc-d274399cf71a'
V375 = D + 'file/d/1qdnSlI_vVulzR2dos33Z7tfGxj-F4rNX/view?usp=drive_link'
V778 = D + 'file/d/1Hy2oAyQRxJ3NuiklrK9ym8n8grE2svkB/view?usp=drive_link'
V1024 = D + 'file/d/1T2gPiYUGJnc-5xa0NkWs_8pZqcYpxnzQ/view?usp=drive_link'
BUG003_EV = D + 'file/d/1rZrRDPlWf6XyPOD9VUVg8tKPnJo7pl0P/view?usp=sharing'
COM04_EV1 = D + 'file/d/1I8VBkNpd4K8AP_7KpfXZhyQYJmbLETTh/view'
BUG001_IMG = 'https://github.com/user-attachments/assets/740fbd6d-c723-400b-9c2d-a07218bfa054'
HU13_EV = D + 'file/d/1ZGLOhgdV2VXcnw8hdCh8mDBVfHwomZAh/view?usp=drive_link'
VOT01_MAN = D + 'file/d/1OUi30LnWGe0jHiPL9kIzaZoUfYqyO-z6/view?usp=drive_link'
VOT04_MAN = D + 'file/d/1WsixT1DuIWKzpCzbwdiJFj1Wsq75LwEc/view?usp=drive_link'

L_PW = 'qa/evidence/2026-11-07/playwright-ui-final/html/index.html'
L_JU = 'qa/evidence/2026-11-07/backend/surefire/'
L_JA = 'qa/evidence/2026-11-07/backend/jacoco/index.html'
L_ACC = 'docs/qa/ACCESIBILIDAD.md'

PW = 'e2e/tests/'
T_VOTO_PROP = PW + 'participacion.spec.ts::vota una propuesta, la ve en «Mis votaciones» sin la opción elegida y no puede repetir el voto (mocks)'
T_VOTO_DEB = PW + 'participacion.spec.ts::vota un debate, lo ve en «Mis votaciones» sin la opción elegida y no puede repetir el voto (mocks)'
T_RES = PW + 'participacion.spec.ts::una visita consulta resultados agregados sin sesión y necesita ingresar para votar (mocks)'
T_403 = PW + 'participacion.spec.ts::un 403 de votación explica que se requiere cuenta verificada y mantiene la sesión (mocks)'
T_ADM_RUTA = PW + 'roles.spec.ts::una cuenta ciudadana no puede abrir la ruta administrativa (mocks)'

# Reemplazos de referencias de test en columna G de hojas de casos y columna C de Trazabilidad.
G_REPL = [
    ('qa/postman/AlmaVota-Sprint4.postman_collection.json', 'qa/Almavota-Sprint4.postman_collection (1).json'),
    ("Playwright participacion.spec.ts (403 'cuenta verificada', mocks)", 'Playwright ' + T_403),
    ('e2e/tests/participacion.spec.ts::ciudadanía completa el formulario de propuesta (mocks)',
     'e2e/tests/participacion.spec.ts::ciudadanía completa y valida el formulario de creación de propuestas (mocks; no adjunta imágenes)'),
    ('e2e/tests/participacion.spec.ts::ciudadano vota una propuesta de forma privada (mocks)', T_VOTO_PROP),
    ('e2e/tests/participacion.spec.ts::ciudadano vota un debate (mocks)', T_VOTO_DEB),
    ('e2e/tests/participacion.spec.ts::visitante ve resultados y debe iniciar sesión para votar',
     T_RES.replace(' (mocks)', '')),
    ('e2e/tests/participacion.spec.ts::visitante ve resultados (mocks)', T_RES),
    ('DetallesIniciativa.tsx:176', 'DetallesIniciativa.tsx:178'),
    ('PENDIENTE | filtro categoría',
     'Playwright (cobertura parcial) | e2e/tests/participacion.spec.ts::el filtro de participación separa propuestas y debates con el mismo ID y se combina con otros filtros '
     '(incluye categoría SALUD/TODAS, mocks; no cubre «Infraestructura»)'),
]

NOTAS = {
    'CP-AUT-01': 'Revisión de pruebas: el test citado existe (roles.spec.ts). Es UI con mocks; no valida autenticación contra backend real. Las credenciales de la columna J ya estaban en la planilla original; se recomienda revisarlas (ver PENDIENTES_REALES.md).',
    'CP-AUT-02': 'Ruta Newman corregida a la colección real del repo. El PASS PostgreSQL citado en la columna U es resultado histórico documentado (01/11); no fue reejecutado ni inspeccionado el 07/11. AuthServiceTest.devuelve401AnteCredencialesIncorrectas pasó en la suite JUnit/H2 del 07/11.',
    'CP-AUT-04': 'Título verificado: corresponde a login de auditor (roles.spec.ts::ingreso auditor deriva al portal de auditoría, mocks, comprueba redirección y encabezado «Resultados y trazabilidad»). No se modifica el título. Gráficos y exportación se evalúan en CP-RES-02/03.',
    'CP-AUT-05': 'Ruta Newman corregida. En el repo hay dos tests con el mismo título (roles.spec.ts y accesibilidad.spec.ts), ambos con mocks; no demuestran autorización de servidor. El 403 real está respaldado por Newman histórico (PostgreSQL 01/11, no reejecutado el 07/11) y por JUnit/H2 (FlujosApiIntegrationTest.traerCiudadanoExigeRolAdministrador).',
    'CP-AUT-06': 'La fecha de la columna T figura como «11/1/0206» en la planilla original (probable error de tipeo de 2026-11-01). No se corrigió el valor histórico: PENDIENTE DE VERIFICACIÓN por quien ejecutó.',
    'CP-AUT-07': 'La colección Newman actual (inspección estática 07/11: 60 solicitudes/76 aserciones) cubre el bloqueo 409 con participaciones, pero no se encontró un caso de borrado exitoso sin participaciones; ese comportamiento está cubierto por JUnit/H2 (FlujosApiIntegrationTest.administradorPuedeEliminarCiudadanoSinParticipaciones). Los totales «58/73» (columna U) y «56/71»/«60/76» en otras filas son inconsistentes entre sí: PENDIENTE DE VERIFICACIÓN.',
    'CP-AUT-08': 'Inconsistencia: Status (M) = NOT RUN pero la columna U declara resultados JUnit/Newman del 01/11. Se conserva el valor original; estado final PENDIENTE DE VERIFICACIÓN.',
    'CP-PRP-01': 'Referencia de test corregida al nombre real. Ese test (mocks) completa y valida el formulario y la categoría; NO adjunta imágenes (no usa setInputFiles). La creación con imágenes no tiene automatización específica. En backend, PropuestaAdjuntoIntegrationTest cubre adjuntos Word/PDF, no imágenes.',
    'CP-PRP-02': 'Revisión del repo 09/11: no existe test automatizado del límite de 5 imágenes. Resultado manual 16/10 conservado.',
    'CP-PRP-03': 'Referencia corregida: existe cobertura parcial con mocks (categoría SALUD/TODAS combinada con otros filtros). No hay test dedicado ni caso «Infraestructura».',
    'CP-PRP-05': 'Ruta Newman corregida. El borrado de propuesta está en PropuestaAdjuntoIntegrationTest (JUnit/H2, cerca de la línea 254). roles.spec.ts::FrontAdmin elimina propuestas con el JWT administrativo… es UI con mocks. PASS PostgreSQL 01/11 es histórico.',
    'CP-VOT-01': 'Contrato vigente (voto privado): respuesta 200 con {mensaje}; sin idVoto, sin comprobante PDF y sin opción elegida (FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir verifica la ausencia de idVoto/voto/comprobante en H2). Referencias de test actualizadas a los nombres reales. El PASS manual del 16/10 corresponde al modelo antiguo con comprobante y no se reutiliza. Resultados H2/PostgreSQL históricos (31/10 y 01/11) no fueron reejecutados el 07/11.',
    'CP-VOT-02': 'Entornos separados: (a) Playwright mocks: test «vota una propuesta… no puede repetir el voto» (07/11 PASS); (b) H2/JUnit 07/11 PASS: VotoServiceTest.rechazaVotoDuplicadoEnPropuestaConConflicto / ...EnDebateConConflicto y FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir; (c) Newman H2 31/10 y PostgreSQL almavota_qa 01/11: resultados históricos documentados, NO reejecutados el 07/11.',
    'CP-VOT-03': 'Referencia de test actualizada al nombre real (la versión anterior citaba un test inexistente).',
    'CP-VOT-04': 'Status FAIL original (16/10) conservado: correspondía al caso «Nombre visible del votante», contrario al diseño de voto privado. El caso fue reformulado a privacidad (sin identidad ni opción). Resultados posteriores: Newman H2 31/10 y PostgreSQL 01/11 (históricos documentados); 07/11: FlujosApiIntegrationTest verifica en H2 que la respuesta no expone idVoto/voto/comprobante, y el test Playwright con mocks comprueba que «Mis votaciones» no muestra la opción. El issue #57 tiene label «status: not run» y cuerpo «Status: PASS»: inconsistente.',
    'CP-VOT-05': 'Referencia de test actualizada al nombre real. El test comprueba resultados agregados sin token y botón «Iniciar sesión para votar» (mocks); el 401 de la API proviene de Newman histórico.',
    'CP-VOT-06': 'Referencia de test Playwright actualizada al nombre real.',
    'CP-VOT-08': 'Contrato documentado: 404 (administrador) / 403 (ciudadano). Revisión de código 07/11: VotoController no publica DELETE; VotoService.eliminarVoto lanza 405 internamente y VotoServiceTest.rechazaEliminarUnVotoParaConservarSuInmutabilidad lo verifica a nivel de servicio (no HTTP). La validación HTTP de la ruta retirada NO se reejecutó en PostgreSQL QA el 07/11: PENDIENTE DE VERIFICACIÓN.',
    'CP-RES-01': 'Status FAIL original conservado (Sprint 3, BUG-002 / #28). Reejecución manual PASS documentada con fecha 01/11 en esta planilla y en #62, mientras #28 la rotula 31/10: fecha PENDIENTE DE VERIFICACIÓN. Contrato vigente: barras horizontales. El test Playwright citado (mocks) verifica textos de cantidad y porcentaje en el diálogo, no el tipo de gráfico. Evidencias: ManualAntes y ManualDespues (Drive, ver #62).',
    'CP-RES-02': 'Revisión del repo 09/11: sin test automatizado. Resultado manual 16/10 conservado.',
    'CP-RES-03': 'Revisión del repo 09/11: sin test automatizado de la exportación CSV.',
    'CP-COM-02': 'JUnit citado verificado por nombre en el repo; pasó en la suite H2 del 07/11 (66/66).',
    'CP-COM-04': 'Status FAIL original conservado (BUG-001 / #29). Reejecución manual 01/11 documentada (tania baez). El control actual es el enlace textual «Eliminar comentario» (FrontAdmin DetallesIniciativa.tsx:178; la planilla citaba :176). Respaldo backend H2 (07/11): ComentarioAuthorizationIntegrationTest.administradorPuedeEliminarComentarioDeModeracion y ComentarioServiceTest.permiteAlAdministradorEliminarComentarioAjeno. No existe test Playwright de moderación en UI. En #70 la «Evidencia 2» apunta a http://cp-com-04/ (enlace inválido).',
    'CP-COM-05': 'PASS manual con observaciones del 01/11 (Gerardo Gigena); videos 375/778/1024 en Drive (ver #25/#71). La observación sobre botones de voto a 375 px sigue abierta; la validación visual no elimina observaciones de usabilidad. Relación parcial con automatización 07/11: accesibilidad.spec.ts comprueba, con mocks, ausencia de desborde del login y del formulario de votación a 375/767/768/1024 px; no cubre el modal de comentarios.',
}

HOJAS_CASOS = ['Autenticación y Roles', 'Consultas y Propuestas', 'Votación', 'Resultados y Auditoría', 'Comunicación y Comentarios']


def issue_de(caso):
    pref, n = caso.split('-')[1], int(caso.split('-')[2])
    base = {'AUT': 38, 'PRP': 46, 'VOT': 53, 'RES': 61, 'COM': 66}
    return base[pref] + n if pref in base else None


H2J = 'JUnit/H2 07/11: PASS (suite completa 66/66)'
PWM = 'Playwright mocks 07/11: PASS (suite 33/33)'
HIST_PG = 'Newman PostgreSQL almavota_qa 01/11: histórico documentado, no reejecutado'
TR = {
    'CP-AUT-01': ('UI mocks', PWM + '; manual 16/10 PASS (histórico)'),
    'CP-AUT-02': ('JUnit H2 + Newman', H2J + '; ' + HIST_PG),
    'CP-AUT-03': ('UI mocks', PWM),
    'CP-AUT-04': ('UI mocks', PWM + ' (redirección y encabezado del portal; no valida gráficos)'),
    'CP-AUT-05': ('UI mocks + Newman/JUnit', PWM + '; 403 de servidor: ' + HIST_PG + '; JUnit/H2 PASS'),
    'CP-AUT-06': ('Newman', HIST_PG + '; sin test JUnit específico localizado'),
    'CP-AUT-07': ('JUnit H2 + Newman', H2J + '; Newman: 409 con participaciones (histórico); borrado exitoso sin participaciones solo en JUnit/H2'),
    'CP-AUT-08': ('JUnit H2 + Newman', H2J + '; Newman 01/11 histórico; Status M de la hoja = NOT RUN (inconsistente)'),
    'CP-PRP-01': ('UI mocks', PWM + '; sin carga de imágenes en la automatización'),
    'CP-PRP-02': ('Manual', 'Manual 16/10 PASS (histórico); sin automatización'),
    'CP-PRP-03': ('UI mocks (parcial)', PWM + ' cobertura parcial del filtro; manual 16/10 PASS'),
    'CP-PRP-04': ('Newman', HIST_PG),
    'CP-PRP-05': ('JUnit H2 + Newman', H2J + '; Newman 401/403/200/404: ' + HIST_PG),
    'CP-PRP-06': ('JUnit H2 + Newman', H2J + '; ' + HIST_PG),
    'CP-PRP-07': ('UI mocks', PWM),
    'CP-VOT-01': ('UI mocks + JUnit H2 + Newman', PWM + '; ' + H2J + '; ' + HIST_PG),
    'CP-VOT-02': ('UI mocks + JUnit H2 + Newman', PWM + '; ' + H2J + '; ' + HIST_PG),
    'CP-VOT-03': ('UI mocks + Newman', PWM + '; ' + HIST_PG),
    'CP-VOT-04': ('UI mocks + JUnit H2 + Newman', 'FAIL original 16/10 conservado (expectativa obsoleta); ' + PWM + '; ' + H2J + '; ' + HIST_PG),
    'CP-VOT-05': ('UI mocks + Newman', PWM + '; 401 sin sesión: ' + HIST_PG),
    'CP-VOT-06': ('UI mocks + Newman', PWM + '; 403 de servidor: ' + HIST_PG),
    'CP-VOT-07': ('Newman', HIST_PG),
    'CP-VOT-08': ('Newman + JUnit H2 (servicio)', 'JUnit/H2 verifica el 405 interno del servicio; HTTP 404/403 de la ruta retirada: ' + HIST_PG + '. PENDIENTE DE VERIFICACIÓN en PostgreSQL QA'),
    'CP-RES-01': ('Manual + UI mocks', 'FAIL original conservado; reejecución manual PASS (01/11 en planilla; 31/10 en #28); ' + PWM),
    'CP-RES-02': ('Manual', 'Manual 16/10 PASS (histórico); sin automatización'),
    'CP-RES-03': ('Manual', 'Manual 16/10 PASS (histórico); sin automatización'),
    'CP-RES-04': ('Manual', 'BLOCKED para automatización; manual 16/10 PASS (histórico)'),
    'CP-RES-05': ('Manual', 'Manual 16/10 PASS (histórico); sin automatización'),
    'CP-COM-01': ('Newman', HIST_PG + '; el caso no tiene fila en las hojas de casos'),
    'CP-COM-02': ('JUnit H2 + Newman', H2J + '; ' + HIST_PG),
    'CP-COM-03': ('Newman', HIST_PG),
    'CP-COM-04': ('Manual + JUnit H2', 'FAIL original conservado; manual PASS 01/11; ' + H2J + ' (clases relacionadas); sin test de UI'),
    'CP-COM-05': ('Manual', 'Manual PASS con observaciones 01/11; mocks 07/11 solo para login y formulario de voto (no el modal de comentarios)'),
}

EVID = {
    'CP-VOT-01': NEWMAN + ' | ' + VOT01_MAN, 'CP-VOT-02': NEWMAN, 'CP-VOT-03': NEWMAN, 'CP-VOT-04': VOT04_MAN + ' | ' + NEWMAN,
    'CP-RES-01': RES_ANTES + ' | ' + RES_REEX, 'CP-COM-04': COM04_EV1 + ' | ' + JUNIT_F,
    'CP-COM-05': V375 + ' | ' + V778 + ' | ' + V1024,
}

ISSUES = [
    dict(n=13, slug='HU-13-accesibilidad', titulo='HU-13 Inclusión de personas con discapacidad', bug='—', caso='CP-ACC-03 (solo en Trazabilidad)',
         orig='Issue cerrado con la nota «PRUEBA DE NVIDIA» y un enlace a Drive. El cuerpo no detalla escenario, versión del lector de pantalla, fecha ni resultado. No hay FAIL registrado.',
         causa='No aplica: no hay defecto registrado. «NVIDIA» parece un error de tipeo de NVDA (PENDIENTE DE VERIFICACIÓN).',
         correccion='Solo para login ciudadano y formulario de votación, en la auditoría del 07/11 se corrigieron: labels asociados, anuncio de errores (role=alert), contraste de botón/error/foco/borde (medidos con la fórmula WCAG) y nombre accesible de la tarjeta de iniciativa y del grupo de voto. Detalle en ' + L_ACC + '.',
         fecha='07/11/2026 (solo parte automatizada). Lector de pantalla: sin reejecución.',
         resultado='Automatizado: 6 tests de accesibilidad PASS (landing, login, errores/foco, formulario de voto en 4 anchos, ruta admin, login auditor), incluidos dentro de los 33 de Playwright. NVDA/JAWS: PENDIENTE DE VERIFICACIÓN.',
         entorno='UI con mocks (Playwright + axe) y revisión de código. Lector de pantalla: manual, sin versión documentada.',
         evid=[HU13_EV, L_PW + ' (local)', L_ACC + ' (local)'],
         regr=['e2e/tests/accesibilidad.spec.ts: 6 tests (axe landing, login etiquetado en 4 anchos, errores y foco, voto en 4 anchos, ruta admin, login auditor)'],
         estado='Recomendación para decisión humana: no considerar HU-13 validada por completo; mantener cerrado solo si se acepta la evidencia de Drive, o reabrir/etiquetar «validación pendiente» hasta revisar el video y repetir NVDA con versión y escenarios documentados.',
         pend=['Revisión humana del video de Drive (no abierto en la auditoría).', 'NVDA/JAWS con versión de navegador y lector.', 'Criterios visuales (zoom, reflow, foco en todas las pantallas) fuera del alcance automático.', 'El criterio de aceptación habla de interpretar «correctamente los elementos»: definir qué pantallas entran en alcance.'],
         tipo='Manual (NVDA) + automatizado parcial', entorno_hoja='manual / UI mocks', resp='PENDIENTE DE VERIFICACIÓN', estado_actual='Issue cerrado; validación de lector de pantalla PENDIENTE DE VERIFICACIÓN'),
    dict(n=25, slug='BUG-003-responsive', titulo='[BUG-003] Adaptabilidad del diseño responsive en dispositivos móviles', bug='BUG-003', caso='CP-COM-05 (#71)',
         orig='Sprint 3 (planilla: 16/10/2026): la interfaz no se adapta correctamente en móviles. Evidencia inicial: ' + BUG003_EV,
         causa='No identificada en el issue. Inconsistencias de metadatos: componente «Backend - Users API» (el problema es de frontend) y «Vinculado a: CP-PRO-05» (el caso real es CP-COM-05).',
         correccion='Según la planilla existen breakpoints responsive en FrontCiud y FrontAdmin; no se identificó un cambio puntual enlazado al issue.',
         fecha='31/10/2026 (videos enlazados en este issue); 01/11/2026 (PASS manual de CP-COM-05 en la planilla y #71).',
         resultado='PASS manual con observaciones: modal en 375 px en una columna y sin desborde horizontal; a 375 px los botones de voto no se aprecian con claridad en los cuadros revisados; el video «778» supera el umbral < 768 (sirve solo de control).',
         entorno='Manual; navegador/dispositivo no documentados.',
         evid=['Vista 778: ' + V778, 'Vista 375: ' + V375, 'Vista 1024: ' + V1024, 'Evidencia inicial: ' + BUG003_EV],
         regr=['e2e/tests/accesibilidad.spec.ts::formulario de acceso ciudadano expone controles etiquetados y se adapta a cuatro anchos (mocks)', 'e2e/tests/accesibilidad.spec.ts::formulario de votación tiene controles accesibles y no desborda en cuatro anchos (mocks) — ambos 375/767/768/1024 px, PASS 07/11; no cubren el modal de comentarios ni toda la app.'],
         estado='Se puede mantener cerrado con la observación de usabilidad registrada; corregir en el issue el componente y el caso vinculado.',
         pend=['Revisión visual humana de los botones de voto a 375 px.', 'Prueba a 767 px real (el video corresponde a 778 px).', 'Automatizar el modal de comentarios en móvil.', 'Aclarar breakpoints/commit de la corrección.'],
         tipo='Manual (video responsive)', entorno_hoja='manual', resp='Gerardo Gigena (CP-COM-05 en planilla)', estado_actual='Issue cerrado; PASS manual con observaciones'),
    dict(n=28, slug='BUG-002-graficos', titulo='[BUG-002] Visualización pública de gráficos de resultados', bug='BUG-002', caso='CP-RES-01 (#62)',
         orig='FAIL (Sprint 3, 16/10/2026): no se muestran los gráficos de barras con porcentajes. Evidencia: ' + RES_IMG,
         causa='No documentada en el issue. En la planilla se aclara que el asunto es de gráficos públicos, no del nombre del votante.',
         correccion='No hay commit enlazado. El diseño vigente usa barras horizontales (cantidad y porcentaje) visibles aun con la propuesta «En progreso»; el resultado esperado del issue («barras/circulares interactivos») es más amplio que el contrato actual.',
         fecha='31/10/2026 según este issue; 01/11/2026 según planilla y #62. Fecha definitiva: PENDIENTE DE VERIFICACIÓN.',
         resultado='PASS manual: invitado ve «A favor 1 · 100.0%», «En contra 0 · 0.0%», «Total: 1 voto» e «Iniciar sesión para votar».',
         entorno='Manual.',
         evid=['Reejecución (ManualDespues): ' + RES_REEX, 'ManualAntes: ' + RES_ANTES, 'Captura inicial: ' + RES_IMG],
         regr=['e2e/tests/participacion.spec.ts::una visita consulta resultados agregados sin sesión y necesita ingresar para votar (mocks; verifica 3 · 75.0% y 1 · 25.0%, sin token; PASS 07/11; no verifica el tipo de gráfico)', 'ComentarioAuthorizationIntegrationTest.resultadosAgregadosSonPublicosYLaTrazabilidadSigueRestringida (H2, PASS 07/11)'],
         estado='Mantener cerrado; el FAIL original se conserva como antecedente. Unificar la fecha de reejecución y ajustar el texto esperado a «barras».',
         pend=['Validación de barras en una prueba con backend real.', 'Cobertura JaCoCo del área de resultados: 35,29 % (07/11).', 'Resolver 31/10 vs 01/11.'],
         tipo='Manual', entorno_hoja='manual', resp='Candelaria Cinelli (CP-RES-01 en planilla)', estado_actual='Issue cerrado; PASS manual; E2E real pendiente'),
    dict(n=29, slug='BUG-001-moderacion', titulo='[BUG-001] El Administrador no dispone de opción para moderar/eliminar comentarios', bug='BUG-001', caso='CP-COM-04 (#70)',
         orig='FAIL (Sprint 3, 16/10/2026): el modal de detalle no ofrecía control de moderación al Administrador. Captura: ' + BUG001_IMG,
         causa='Funcionalidad de moderación ausente en la UI del administrador (según el reporte).',
         correccion='Hoy FrontAdmin muestra el enlace textual «Eliminar comentario» (Frontend/FrontAdmin/src/components/DetallesIniciativa.tsx, línea 178 verificada en el código el 09/11). El issue esperaba «icono/botón»; el control vigente es un enlace de texto rojo.',
         fecha='01/11/2026 (reejecución manual registrada en CP-COM-04/#70).',
         resultado='PASS manual: el administrador ve el enlace, el comentario se elimina, aparece «El comentario se eliminó correctamente», el contador queda en (0) y persiste al reabrir.',
         entorno='Manual (frontend). Backend: JUnit/H2.',
         evid=['Evidencia 1 (#70): ' + COM04_EV1, 'JUnit (carpeta Drive): ' + JUNIT_F, 'Archivos citados en #70 (sin URL): VistadeComentarioAdmin.png, EliminacionComentario.png, ComentarioYaEliminado.png'],
         regr=['ComentarioAuthorizationIntegrationTest.administradorPuedeEliminarComentarioDeModeracion', 'ComentarioAuthorizationIntegrationTest.ciudadanoNoPuedeEliminarComentarioAjeno', 'ComentarioAuthorizationIntegrationTest.visitanteNoPuedeEliminarComentarios', 'ComentarioServiceTest.permiteAlAdministradorEliminarComentarioAjeno (todos H2/Mockito, PASS 07/11)'],
         estado='Mantener cerrado; este issue no contiene enlace a la reejecución: agregarla (o referenciar #70).',
         pend=['No hay test Playwright de moderación en la UI.', 'La «Evidencia 2» de #70 apunta a un enlace inválido (http://cp-com-04/).', 'Newman/PostgreSQL no reejecutados el 07/11.'],
         tipo='Manual + JUnit H2', entorno_hoja='manual / H2', resp='tania baez (CP-COM-04 en planilla)', estado_actual='Issue cerrado; PASS manual; sin test UI automatizado'),
    dict(n=32, slug='BUG-E2E-01', titulo='BUG-E2E-01 — Fallo inicial en flujo de votación, comprobantes y bloqueo de duplicados', bug='BUG-E2E-01', caso='CP-VOT-01/02/03 (#54, #55, #56)',
         orig='FAIL el 23/10/2026 tras 30,1 s en la prueba Playwright «vota a favor y en contra, descarga comprobantes y presenta el bloqueo de duplicados en el modal». Captura: ' + E2E01_CAP,
         causa='No determinada: la captura no contiene aserción ni trace. No se demostró un defecto funcional. La expectativa de comprobantes quedó obsoleta al adoptarse el voto privado.',
         correccion='El caso se reformuló (HU-04): voto privado, sin comprobante PDF. Los tests actuales usan otros nombres (ver regresión).',
         fecha='27/10/2026 (planilla: 3 pruebas de participación PASS) y 31/10/2026 (issue: Playwright mocks + Newman H2). Newman en PostgreSQL 01/11/2026 documentado. Fecha definitiva: PENDIENTE DE VERIFICACIÓN.',
         resultado='PASS con mocks y H2 (según issue/planilla); PostgreSQL: histórico documentado. En la auditoría del 07/11 los tests de votación con mocks pasaron.',
         entorno='UI con mocks (Playwright), Newman H2 y PostgreSQL almavota_qa (histórico).',
         evid=['Captura del fallo: ' + E2E01_CAP, 'Newman: ' + NEWMAN, 'Playwright: ' + PW_F, L_PW + ' (local, 07/11)'],
         regr=[T_VOTO_PROP, T_VOTO_DEB, 'VotoServiceTest.rechazaVotoDuplicadoEnPropuestaConConflicto / rechazaVotoDuplicadoEnDebateConConflicto (H2)', 'FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir (H2) — todos PASS 07/11'],
         estado='Mantener cerrado, clasificado como error de automatización / expectativa obsoleta (sin causa raíz). Actualizar el nombre del test en el issue.',
         pend=['E2E real React + Spring Boot + PostgreSQL QA: no implementado.', 'Trace/video del flujo de voto: no generados.', 'Newman no ejecutado el 07/11.'],
         tipo='Playwright (mocks) / Newman', entorno_hoja='UI mocks / H2 / PostgreSQL (histórico)', resp='PENDIENTE DE VERIFICACIÓN', estado_actual='Issue cerrado; E2E real pendiente'),
    dict(n=33, slug='BUG-E2E-02', titulo='BUG-E2E-02 — Fallo inicial en comprobación de acceso a ruta administrativa', bug='BUG-E2E-02', caso='CP-AUT-05 (#43)',
         orig='FAIL el 23/10/2026 tras 12,4 s en roles.spec.ts::una cuenta ciudadana no puede abrir la ruta administrativa. La captura no indica la aserción fallida.',
         causa='No confirmada (el propio issue lo declara).',
         correccion='No se identificó un cambio específico; cierre por reejecución satisfactoria.',
         fecha='27/10/2026',
         resultado='roles.spec.ts 10/10 PASS; el caso pasó en 940 ms (según el issue).',
         entorno='UI con mocks (sesión ciudadana con token de prueba).',
         evid=['Reejecución: ' + E2E02_REEX, 'Captura original citada en el issue: ' + E2E01_CAP, L_PW + ' (local, 07/11)'],
         regr=[T_ADM_RUTA + ' y su homónimo en accesibilidad.spec.ts — PASS 07/11', 'FlujosApiIntegrationTest.traerCiudadanoExigeRolAdministrador y protegeLosVotosContraSesionesAusentesYRolesIncorrectos (H2, PASS 07/11)'],
         estado='Mantener cerrado como error de automatización de causa no determinada.',
         pend=['Autorización real (JWT del backend) en E2E: no implementada.', 'El enlace de la captura citada coincide con el de #32: revisar si es la captura correcta.'],
         tipo='Playwright (mocks)', entorno_hoja='UI mocks', resp='PENDIENTE DE VERIFICACIÓN', estado_actual='Issue cerrado; E2E real pendiente'),
    dict(n=34, slug='BUG-QA-02', titulo='BUG-QA-02 — Newman: segundo voto devuelve 401 en lugar de 409', bug='BUG-QA-02', caso='CP-VOT-02 (#55)',
         orig='Segundo POST /votos/propuesta obtuvo 401 (30 ms); esperado 409 con token válido (colección histórica, 27/10/2026).',
         causa='Token/identidad de la colección antigua (ciudadano no verificado o token incorrecto); el 401 no demostraba que se alcanzara la regla de duplicidad. No se atribuye defecto de backend.',
         correccion='Se corrigió la colección (login/verificación del ciudadano y uso del token).',
         fecha='31/10/2026 (Newman H2) y 01/11/2026 (PostgreSQL almavota_qa, documentado en el issue y la planilla).',
         resultado='409 en propuesta y debate; índices únicos uq_participacion_ciudadano_propuesta/_debate rechazan el duplicado (según issue).',
         entorno='Newman en H2 y PostgreSQL (históricos). 07/11: solo JUnit/H2 y mocks.',
         evid=['Newman: ' + NEWMAN, 'JUnit (carpeta): ' + JUNIT_F, 'Informe: ' + INFORME],
         regr=['VotoServiceTest.rechazaVotoDuplicadoEnPropuestaConConflicto', 'VotoServiceTest.rechazaVotoDuplicadoEnDebateConConflicto', 'VotoServiceTest.convierteSoloLaViolacionDelIndiceUnicoDePropuestaEn409', 'FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir (H2, PASS 07/11)'],
         estado='Mantener cerrado: problema de autenticación/colección. Validación PostgreSQL vigente pendiente.',
         pend=['Newman no ejecutado el 07/11; duplicado en PostgreSQL no reejecutado.'],
         tipo='Newman / JUnit', entorno_hoja='H2 / PostgreSQL (histórico)', resp='PENDIENTE DE VERIFICACIÓN', estado_actual='Issue cerrado; revalidación PostgreSQL pendiente'),
    dict(n=35, slug='BUG-QA-01', titulo='BUG-QA-01 — Newman: acceso administrativo con ciudadano devuelve 401 en lugar de 403', bug='BUG-QA-01', caso='CP-AUT-05 (#43)',
         orig='GET /ciudadanos/traer tras login ciudadano devolvió 401 (32 ms); esperado 403 (colección histórica, 27/10/2026).',
         causa='No se comprobó la transmisión del token; 401 no demuestra falla de autorización. Resuelto por ajuste de la colección (401 sin sesión / 403 sin rol). Sin defecto de backend demostrado.',
         correccion='Colección corregida.',
         fecha='31/10/2026 (Newman H2); 01/11/2026 PostgreSQL (según planilla CP-AUT-05).',
         resultado='403 con token de ciudadano; 401 sin token.',
         entorno='Newman H2 y PostgreSQL (históricos).',
         evid=['Newman: ' + NEWMAN, 'Informe: ' + INFORME, 'JUnit: ' + JUNIT_F],
         regr=['FlujosApiIntegrationTest.traerCiudadanoExigeRolAdministrador (H2, 401/403, PASS 07/11)', T_ADM_RUTA + ' (mocks, PASS 07/11; solo UI)'],
         estado='Mantener cerrado: problema de autenticación/colección.',
         pend=['Newman no ejecutado el 07/11.', 'El enlace «Newmna» del cuerpo del issue está truncado.'],
         tipo='Newman / JUnit', entorno_hoja='H2 / PostgreSQL (histórico)', resp='PENDIENTE DE VERIFICACIÓN', estado_actual='Issue cerrado; revalidación PostgreSQL pendiente'),
    dict(n=36, slug='BUG-QA-04', titulo='BUG-QA-04 — Newman: eliminación de propuesta devuelve 401', bug='BUG-QA-04', caso='CP-PRP-05 (#51)',
         orig='DELETE /propuestas/eliminar/{id} devolvió 401 (113 ms); esperado 200 con permisos válidos (colección histórica, 27/10/2026).',
         causa='Colección antigua sin token/rol correcto; sin diagnóstico definitivo en el reporte original.',
         correccion='Colección corregida; el backend responde 401 sin sesión, 403 ciudadano, 200 admin (propuesta descartable) y 404 posterior.',
         fecha='31/10/2026 (H2); 01/11/2026 (PostgreSQL, según planilla).',
         resultado='401 / 403 / 200 / 404 según el caso.',
         entorno='Newman H2 y PostgreSQL (históricos).',
         evid=['Newman: ' + NEWMAN, 'Informe: ' + INFORME],
         regr=['PropuestaAdjuntoIntegrationTest (borrado de propuesta con DELETE /propuestas/eliminar, H2)', 'e2e/tests/roles.spec.ts::FrontAdmin elimina propuestas con el JWT administrativo sin cerrar la sesión (mocks) — PASS 07/11'],
         estado='Mantener cerrado: problema de autenticación/colección.',
         pend=['Newman no ejecutado el 07/11.', 'La planilla lo describía como «issue abierto»; está cerrado.'],
         tipo='Newman / JUnit', entorno_hoja='H2 / PostgreSQL (histórico)', resp='PENDIENTE DE VERIFICACIÓN', estado_actual='Issue cerrado; revalidación PostgreSQL pendiente'),
    dict(n=37, slug='BUG-QA-03', titulo='BUG-QA-03 — Newman: limpieza de voto incompatible con inmutabilidad', bug='BUG-QA-03', caso='CP-VOT-08 (#61)',
         orig='DELETE /votos/eliminar/{id} devolvió 401 (7 ms); la colección histórica esperaba 200 (27/10/2026).',
         causa='Expectativa obsoleta (los votos son inmutables y la ruta de borrado fue retirada con el voto privado) más un 401 que impedía ver el contrato.',
         correccion='Decisión documentada: contrato 404 (administrador) / 403 (ciudadano); no se reintrodujo ruta. El cuerpo del issue aún menciona 405 como «contrato actual» y a la vez 404/403: contradicción interna.',
         fecha='31/10/2026 (Newman H2) y 01/11/2026 (PostgreSQL, según planilla). NO reverificado el 07/11.',
         resultado='404/403 documentado como histórico. Revisión de código 07/11: VotoController no tiene mapping DELETE; VotoService.eliminarVoto lanza 405 internamente (no accesible por HTTP).',
         entorno='Newman H2/PostgreSQL (histórico). 07/11: solo análisis de código y JUnit/H2 a nivel de servicio.',
         evid=['Newman: ' + NEWMAN, 'Informe: ' + INFORME],
         regr=['VotoServiceTest.rechazaEliminarUnVotoParaConservarSuInmutabilidad (H2/Mockito, PASS 07/11; nivel servicio, no valida el status HTTP)'],
         estado='Cierre aceptable solo como «expectativa obsoleta / decisión de diseño». Recomendado: agregar etiqueta de validación pendiente hasta confirmar el status HTTP en PostgreSQL QA.',
         pend=['Validación HTTP 404/403 sobre PostgreSQL QA: NO ejecutada el 07/11.', 'Unificar el texto 405 vs 404/403 en el issue y la wiki.'],
         tipo='Newman / análisis de código', entorno_hoja='H2 / PostgreSQL (histórico)', resp='PENDIENTE DE VERIFICACIÓN', estado_actual='Issue cerrado; validación HTTP pendiente'),
    dict(n=38, slug='BUG-QA-05', titulo='BUG-QA-05 — Newman: eliminación de ciudadano devuelve 401', bug='BUG-QA-05', caso='CP-AUT-07 (#45)',
         orig='DELETE /ciudadanos/eliminar/{id} devolvió 401 (38 ms); esperado 200 con permisos válidos (colección histórica, 27/10/2026).',
         causa='No se confirmó el estado del token ni los permisos en la colección antigua.',
         correccion='Colección corregida. Además el servicio verifica participaciones en propuestas y debates antes de borrar y traduce la violación de integridad a 409 (documentado como BUG-NEW-01 y verificado por JUnit/H2).',
         fecha='31/10/2026 (H2); 01/11/2026 (PostgreSQL, según planilla).',
         resultado='403 ciudadano; 409 con participaciones; 200 sin participaciones (histórico).',
         entorno='Newman H2/PostgreSQL (histórico) y JUnit/H2.',
         evid=['Newman: ' + NEWMAN, 'Informe: ' + INFORME],
         regr=['CiudadanoServiceTest.eliminaElCiudadanoSinParticipaciones / rechazaEliminarCiudadanoConParticipacionEnPropuesta / ...EnDebate / traduceLaViolacionDeIntegridadReferencialAConflicto', 'FlujosApiIntegrationTest.administradorNoPuedeEliminarCiudadanoConParticipacionesYSeConservanLosDatos / administradorPuedeEliminarCiudadanoSinParticipaciones (H2, PASS 07/11)'],
         estado='Mantener cerrado. La hoja «Bugs y reejecuciones» decía «sin Issue»: la referencia correcta es este issue.',
         pend=['La colección actual no tiene un caso de borrado exitoso sin participaciones (inspección estática 07/11).', 'Newman no ejecutado el 07/11; no existe CRUD de ciudadanos en Playwright.', 'Clasificar con revisión humana: autenticación de la colección vs defecto funcional BUG-NEW-01.'],
         tipo='Newman / JUnit', entorno_hoja='H2 / PostgreSQL (histórico)', resp='PENDIENTE DE VERIFICACIÓN', estado_actual='Issue cerrado; revalidación y automatización E2E pendientes'),
    dict(n=54, slug='CP-VOT-01', titulo='[CP-VOT-01] Voto en propuesta es privado y no devuelve comprobante', bug='BUG-E2E-01', caso='CP-VOT-01',
         orig='Manual 16/10/2026 (modelo antiguo con comprobante PDF, descartado). Bug vinculado BUG-E2E-01 (FAIL automatizado 23/10).',
         causa='Expectativa obsoleta: el diseño vigente es voto privado sin comprobante PDF.',
         correccion='Caso reformulado: HTTP 200 con {mensaje}; sin idVoto, sin comprobante y sin opción elegida; la participación aparece en /participaciones/mias sin la opción.',
         fecha='31/10/2026 (Playwright mocks + Newman H2) y 01/11/2026 (Newman PostgreSQL, según el issue). 07/11: solo JUnit/H2 y mocks.',
         resultado='PASS con mocks y H2; PostgreSQL histórico. 07/11: tests relacionados PASS.',
         entorno='UI mocks, H2, PostgreSQL (histórico).',
         evid=['Manual: ' + VOT01_MAN, 'Newman: ' + NEWMAN, 'html-report: ' + PW_F, L_PW + ' (local, 07/11)'],
         regr=[T_VOTO_PROP, 'FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir (verifica ausencia de idVoto/voto/comprobante, H2)', 'VotoServiceTest.registraVotoValidoEnPropuestaActiva (el mensaje contiene «participación», H2) — PASS 07/11'],
         estado='La label «status: not run» contradice el cuerpo (PASS histórico). Conciliar manualmente: sugerido «pass (mocks/H2; PostgreSQL histórico)» y actualizar el nombre del test.',
         pend=['E2E real con backend y PostgreSQL QA: no ejecutado.', 'Newman no ejecutado el 07/11.'],
         tipo='Manual / Playwright mocks / Newman', entorno_hoja='UI mocks / H2 / PostgreSQL (histórico)', resp='Candelaria Cinelli (planilla)', estado_actual='Issue cerrado; label inconsistente'),
    dict(n=57, slug='CP-VOT-04', titulo='[CP-VOT-04] No se expone identidad ni opción del votante', bug='— (sin ID; FAIL de expectativa obsoleta)', caso='CP-VOT-04',
         orig='FAIL el 16/10/2026 en el caso «Nombre visible del votante». La planilla conserva Status = FAIL.',
         causa='Expectativa obsoleta: mostrar el nombre contradice el diseño de voto privado.',
         correccion='El caso se reemplazó por privacidad de identidad y opción (sin nombre, sin idVoto, resultados solo agregados).',
         fecha='31/10/2026 (Newman H2) y 01/11/2026 (Newman PostgreSQL), registradas en el issue y la planilla; la privacidad del 01/11 es histórica y no fue reejecutada el 07/11.',
         resultado='Aserciones de privacidad PASS (histórico, H2 y PostgreSQL). 07/11 H2: la respuesta de voto no expone idVoto/voto/comprobante.',
         entorno='H2 y PostgreSQL (histórico); UI mocks.',
         evid=['Manual: ' + VOT04_MAN, 'Newman: ' + NEWMAN],
         regr=['FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir (H2)', T_VOTO_PROP + ' (comprueba que «Mis votaciones» no muestra la opción)', 'VotoServiceTest.registraVotoDeDebateSeparandoParticipacionYOpcion (H2) — PASS 07/11'],
         estado='Tres señales contradictorias: label «not run», cuerpo «PASS» y planilla «FAIL». Conciliar manualmente conservando el FAIL como antecedente.',
         pend=['No hay prueba de privacidad en PostgreSQL ejecutada el 07/11.', 'Resultados públicos agregados no revisados contra backend real en la auditoría.'],
         tipo='Manual / Newman / JUnit', entorno_hoja='manual / H2 / PostgreSQL (histórico)', resp='Candelaria Cinelli (planilla)', estado_actual='Issue cerrado; label inconsistente'),
    dict(n=62, slug='CP-RES-01', titulo='[CP-RES-01] Gráficos públicos de resultados', bug='BUG-002', caso='CP-RES-01',
         orig='FAIL en Sprint 3 (16/10/2026), BUG-002 / #28.',
         causa='No documentada.',
         correccion='Ver #28; contrato vigente: barras horizontales con cantidad y porcentaje.',
         fecha='01/11/2026 (este issue y la planilla); #28 indica 31/10/2026.',
         resultado='PASS manual (A favor 1 · 100.0%, En contra 0 · 0.0%, Total: 1 voto).',
         entorno='Manual.',
         evid=['ManualAntes: ' + RES_ANTES, 'ManualDespues: ' + RES_REEX, 'Newman: ' + NEWMAN, 'html-report: ' + PW_F],
         regr=[T_RES + ' (PASS 07/11, mocks)', 'ComentarioAuthorizationIntegrationTest.resultadosAgregadosSonPublicosYLaTrazabilidadSigueRestringida (H2)'],
         estado='Mantener cerrado con status pass; conservar BUG-002 y su FAIL inicial. Actualizar el nombre del test citado.',
         pend=['Sin E2E real; el test mock no comprueba el tipo de gráfico.', 'Newman no ejecutado el 07/11.'],
         tipo='Manual', entorno_hoja='manual', resp='Candelaria Cinelli', estado_actual='Issue cerrado; PASS manual'),
    dict(n=70, slug='CP-COM-04', titulo='[CP-COM-04] Moderación comentario administrador', bug='BUG-001', caso='CP-COM-04',
         orig='FAIL en Sprint 3 (16/10/2026), BUG-001 / #29.',
         causa='Ver #29: ausencia del control de moderación.',
         correccion='Enlace textual rojo «Eliminar comentario» en FrontAdmin (DetallesIniciativa.tsx:178; el caso citaba :176).',
         fecha='01/11/2026',
         resultado='PASS manual (tania baez): eliminación confirmada con mensaje y contador (0) persistente.',
         entorno='Manual + JUnit/H2.',
         evid=['Evidencia 1: ' + COM04_EV1, 'JUnit: ' + JUNIT_F, 'Newman: ' + NEWMAN],
         regr=['ComentarioAuthorizationIntegrationTest.administradorPuedeEliminarComentarioDeModeracion y relacionados', 'ComentarioServiceTest.permiteAlAdministradorEliminarComentarioAjeno (H2/Mockito, PASS 07/11)'],
         estado='Mantener cerrado. Reparar el enlace inválido «Evidencia 2» (http://cp-com-04/).',
         pend=['Sin test de UI automatizado.', 'Newman no ejecutado el 07/11.'],
         tipo='Manual + JUnit H2', entorno_hoja='manual / H2', resp='tania baez', estado_actual='Issue cerrado; PASS manual'),
    dict(n=71, slug='CP-COM-05', titulo='[CP-COM-05] Responsive modal y comentarios', bug='BUG-003', caso='CP-COM-05',
         orig='FAIL en Sprint 3 (16/10/2026), BUG-003 / #25.',
         causa='Ver #25.',
         correccion='Ver #25 (breakpoints responsive).',
         fecha='01/11/2026',
         resultado='PASS manual con observaciones (Gerardo Gigena). La validación visual no elimina observaciones de usabilidad.',
         entorno='Manual.',
         evid=['Vista 375: ' + V375, 'Vista 778: ' + V778, 'Vista 1024: ' + V1024],
         regr=['accesibilidad.spec.ts: login y formulario de votación a 375/767/768/1024 px (mocks, PASS 07/11); no cubre el modal de comentarios.'],
         estado='Mantener cerrado con la observación pendiente; la herramienta citada «Playwright viewport 375/768» está PENDIENTE para este modal.',
         pend=['Botones de voto a 375 px.', 'Video 778 px en lugar de 767 px.', 'Automatización del modal de comentarios.'],
         tipo='Manual', entorno_hoja='manual', resp='Gerardo Gigena', estado_actual='Issue cerrado; PASS manual con observaciones'),
]

ACCION_INDICE = {
    13: 'Revisión humana; no marcar validada por completo', 25: 'Publicar; corregir componente/caso vinculado', 28: 'Publicar; unificar fecha',
    29: 'Publicar; enlazar reejecución', 32: 'Publicar; actualizar nombre de test', 33: 'Publicar', 34: 'Publicar',
    35: 'Publicar', 36: 'Publicar', 37: 'Publicar; agregar label de validación pendiente', 38: 'Publicar; corregir «sin issue»',
    54: 'Publicar; conciliar label', 57: 'Publicar; conciliar label/estado', 62: 'Publicar', 70: 'Publicar; reparar Evidencia 2', 71: 'Publicar',
}
