# -*- coding: utf-8 -*-
"""Segunda pasada de consistencia. Parte de la v1 (copia congelada) y genera la v2 sin tocar Status, Fecha ni Evidencia."""
import os, re, sys
import openpyxl
from openpyxl.styles import Alignment, Font, PatternFill

B = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
V1 = os.path.join(B, 'PLANILLA_QA_ACTUALIZADA_2026-11-09_v1.xlsx')
V2 = os.path.join(B, 'PLANILLA_QA_ACTUALIZADA_2026-11-09_v2.xlsx')
CD = os.path.join(B, 'comentarios-github')
WRAP = Alignment(wrap_text=True, vertical='top')
HDR = Font(bold=True)
FILL = PatternFill('solid', fgColor='FFF2CC')
PFX = '[Actualización QA 09/11/2026 — v2] '

wb = openpyxl.load_workbook(V1)

# 1) Bugs y reejecuciones: historial + instrucciones operativas
ws = wb['Bugs y reejecuciones']
for col, h in ((18, 'HISTORIAL — Estado original (col. G), preservado'), (19, 'HISTORIAL — Acción siguiente original (col. J), preservada')):
    c = ws.cell(1, col, h); c.font = HDR; c.fill = FILL; c.alignment = WRAP
    ws.column_dimensions[openpyxl.utils.get_column_letter(col)].width = 45
CIERRE = {2: '#32 cerrado 28/10/2026', 3: '#33 cerrado 28/10/2026', 4: '#35 cerrado 01/11/2026', 5: '#34 cerrado 01/11/2026',
          6: '#37 cerrado 01/11/2026', 7: '#36 cerrado 01/11/2026', 8: '#38 cerrado 01/11/2026'}
NEW_G = {
    4: 'Resuelto en la colección (401 sin sesión / 403 con rol insuficiente). Issue #35 CERRADO en GitHub (01/11/2026).',
    5: 'Resuelto en la colección. Issue #34 CERRADO en GitHub (01/11/2026; ver historial en col. R).',
    6: 'Resuelto: contrato actualizado. Issue #37 CERRADO en GitHub (01/11/2026).',
    7: 'Resuelto en la colección. Issue #36 CERRADO en GitHub (01/11/2026; ver historial en col. R).',
    8: 'Resuelto en la colección. Issue #38 CERRADO en GitHub (01/11/2026; ver historial en col. R).',
}
NEW_J = {
    2: 'Sin acción de crear/cerrar: Issue #32 ya cerrado. Pendiente: E2E real y revalidación en PostgreSQL QA. No afirmar causa raíz sin trace.',
    3: 'Sin acción de crear/cerrar: Issue #33 ya cerrado. Pendiente: autorización real en E2E. No afirmar causa raíz sin trace.',
    4: 'Issue #35 ya cerrado con evidencia Newman histórica. Pendiente: reejecutar Newman vigente (no ejecutado 07/11).',
    5: 'Issue #34 ya cerrado con evidencia Newman histórica. Pendiente: reejecutar duplicado 409 y unicidad en PostgreSQL QA.',
    6: 'Issue #37 ya cerrado. Pendiente: verificar HTTP 404/403 de la ruta retirada en PostgreSQL QA (no ejecutado) y unificar 405 vs 404/403 en el issue.',
    7: 'Issue #36 ya cerrado con evidencia Newman histórica. Pendiente: reejecutar Newman vigente (no ejecutado 07/11).',
    8: 'Issue #38 ya cerrado. Pendiente: caso de borrado exitoso sin participaciones en Newman y reejecución vigente.',
    9: 'CP-COM-04 ya reejecutado manualmente el 01/11/2026 (PASS); #29 cerrado. Pendiente: test UI automatizado y enlace de la reejecución en #29.',
    10: 'CP-RES-01 ya reejecutado manualmente (PASS); #28 cerrado. Pendiente: unificar fecha 31/10 vs 01/11 y E2E real.',
    11: 'CP-COM-05 ya reejecutado manualmente 01/11/2026 con observaciones; #25 cerrado. Pendiente: botones de voto a 375 px y automatizar el modal.',
}
for r in range(2, 12):
    g, j = ws.cell(r, 7), ws.cell(r, 10)
    for col, orig in ((18, g.value), (19, j.value)):
        c = ws.cell(r, col, orig); c.alignment = WRAP
    if r in NEW_G:
        g.value = NEW_G[r]; g.alignment = WRAP
    if r in NEW_J:
        j.value = NEW_J[r]; j.alignment = WRAP
q = ws['Q9']
q.value = (q.value or '') + ' La col. H cita DetallesIniciativa.tsx:176 (texto histórico); la línea verificada el 09/11 es :178.'
ws['Q1'].value = 'Observaciones (actualización 09/11/2026)'

# 2) CP-VOT-03 y CP-VOT-04
wv = wb['Votación']
for r in range(5, 13):
    cid = wv.cell(r, 1).value
    v = wv.cell(r, 22)
    if cid == 'CP-VOT-03':
        v.value = v.value + '\n' + PFX + (
            'Revisión de correspondencia: el título «voto en contra» SÍ corresponde al test asociado, que es un voto en un DEBATE con la opción «En contra»: '
            'Playwright (mocks) participacion.spec.ts hace clic en «En contra» y verifica el cuerpo {idDebate: 21, voto: EN_CONTRA} (líneas 292-294); '
            'la colección Newman envía EN_CONTRA al debate (línea 206); VotoServiceTest.registraVotoDeDebateSeparandoParticipacionYOpcion usa TipoVoto.EN_CONTRA (H2/Mockito). '
            'Limitación: el caso cubre solo el voto en contra de un debate; no hay test automatizado de un voto en contra exitoso en propuesta. '
            'El título no menciona «debate»: se sugiere aclararlo tras revisión humana (no se modificó). Los tests con mocks no validan PostgreSQL.')
    if cid == 'CP-VOT-04':
        base = v.value.split('\n' + '[Actualización QA 09/11/2026]')[0]
        v.value = base + '\n' + PFX + (
            'DOS RESULTADOS DISTINTOS, NO INTERCAMBIABLES. '
            '(1) FAIL (col. M, 16/10/2026) = caso/requisito ANTIGUO «Nombre visible del votante» (el votante aparece con nombre), que contradice el voto privado; se conserva como antecedente y NO se convirtió en PASS. '
            '(2) PASS posteriores = requisito VIGENTE de privacidad (sin identidad ni opción del votante). Automatizados el 07/11/2026: JUnit/H2 FlujosApiIntegrationTest.ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir (la respuesta no expone idVoto/voto/comprobante) '
            'y Playwright con mocks «vota una propuesta, la ve en «Mis votaciones» sin la opción elegida…» (UI aislada; no valida PostgreSQL). '
            'Históricos documentados, no reejecutados el 07/11: Newman H2 31/10 y Newman PostgreSQL almavota_qa 01/11. '
            'Issue #57: etiqueta «status: not run» (vigente al 09/11), cuerpo «PASS» y planilla «FAIL» del caso antiguo: conciliar manualmente.')
        v.alignment = WRAP

# 3) Entornos: ningún mock valida PostgreSQL
wf = wb['Reejecuciones finales']
ENT = 'PostgreSQL (solo Newman 01/11, histórico)'
for r in range(2, wf.max_row + 1):
    k = wf.cell(r, 11)
    if isinstance(k.value, str) and 'PostgreSQL (histórico)' in k.value:
        k.value = k.value.replace('PostgreSQL (histórico)', ENT)
        k.alignment = WRAP
    if wf.cell(r, 1).value == 'CP-VOT-04':
        wf.cell(r, 4).value = 'FAIL (requisito antiguo «nombre visible»; caso reemplazado por privacidad)'
        wf.cell(r, 9).value = ('PASS del requisito VIGENTE de privacidad: JUnit/H2 y Playwright mocks (07/11, automatizados); Newman H2 31/10 y PostgreSQL 01/11 (históricos). '
                               'No es una reejecución del requisito antiguo, cuyo FAIL se conserva.')
        for c in (4, 9):
            wf.cell(r, c).alignment = WRAP
nota = wf.cell(wf.max_row, 1)
if isinstance(nota.value, str) and nota.value.startswith('Nota:'):
    nota.value += ' Las pruebas con mocks (Playwright) NO validan PostgreSQL: PostgreSQL figura solo para Newman histórico del 01/11.'
wt = wb['Trazabilidad']
for r in range(2, wt.max_row + 1):
    if wt.cell(r, 13).value == 'Playwright mocks 07/11: PASS (suite 33/33)' or (isinstance(wt.cell(r, 13).value, str) and wt.cell(r, 12).value and 'mocks' in str(wt.cell(r, 12).value)):
        pass
wb.save(V2)

# 4) Comentarios
ACLAR = ('\n## Aclaración de entornos (segunda pasada, 09/11/2026)\n'
         'Las pruebas con mocks (Playwright) no validan PostgreSQL ni el backend real. PostgreSQL QA figura únicamente para Newman del 01/11/2026 '
         '(resultado histórico documentado, no reejecutado el 07/11). Las pruebas JUnit/H2 no son PostgreSQL.\n')
for fn in os.listdir(CD):
    p = os.path.join(CD, fn)
    t = open(p, encoding='utf-8').read()
    if fn.startswith('54-'):
        t = t.replace('La label «status: not run» contradice el cuerpo (PASS histórico). Conciliar manualmente: sugerido «pass (mocks/H2; PostgreSQL histórico)» y actualizar el nombre del test.',
                      'Consulta a la API pública el 09/11/2026: #54 no muestra hoy etiqueta de resultado (la matriz del 07/11 registraba «status: not run»). Sugerido, tras revisión humana: etiqueta «pass (mocks/H2; PostgreSQL histórico)» y actualizar el nombre del test.')
    if fn.startswith('57-'):
        t = t.replace('Tres señales contradictorias: label «not run», cuerpo «PASS» y planilla «FAIL». Conciliar manualmente conservando el FAIL como antecedente.',
                      'Tres señales contradictorias: label «status: not run» (vigente al 09/11), cuerpo «PASS» y planilla «FAIL». El FAIL corresponde al requisito ANTIGUO «nombre visible del votante» y se conserva como antecedente; el PASS corresponde al requisito VIGENTE de privacidad (JUnit/H2 y Playwright mocks el 07/11; Newman H2 31/10 y PostgreSQL 01/11 históricos). No son el mismo resultado.')
    if 'Aclaración de entornos' not in t:
        t = t.rstrip('\n') + '\n' + ACLAR
    open(p, 'w', encoding='utf-8', newline='\n').write(t)
ip = os.path.join(B, 'INDICE_COMENTARIOS.md')
t = open(ip, encoding='utf-8').read()
t = re.sub(r'(\| #54 \|.*?\| )Issue cerrado; label inconsistente( \|)', r'\1Issue cerrado; sin etiqueta de resultado (API 09/11)\2', t)
t = re.sub(r'(\| #57 \|.*?\| )Issue cerrado; label inconsistente( \|)', r'\1Issue cerrado; etiqueta «not run» vs PASS/FAIL: conciliar\2', t)
open(ip, 'w', encoding='utf-8', newline='\n').write(t)
print('OK', V2)
