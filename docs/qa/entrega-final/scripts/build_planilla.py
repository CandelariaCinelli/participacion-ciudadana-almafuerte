# -*- coding: utf-8 -*-
"""Genera la planilla actualizada partiendo SIEMPRE del respaldo. No toca Status, Fecha ni Evidencia originales."""
import sys, os, copy, shutil
sys.path.insert(0, os.path.dirname(__file__))
import openpyxl
from openpyxl.styles import Alignment, Font, PatternFill
from datos_actualizacion import *

BASE = os.path.join(os.path.dirname(__file__), '..')
SRC = os.path.join(BASE, 'PLANILLA_ORIGINAL_RESPALDO_2026-11-09.xlsx')
OUT = os.path.join(BASE, 'PLANILLA_QA_ACTUALIZADA_2026-11-09.xlsx')
PFX = '[Actualización QA 09/11/2026] '
os.chmod(OUT, 0o666) if os.path.exists(OUT) else None
wb = openpyxl.load_workbook(SRC)
WRAP = Alignment(wrap_text=True, vertical='top')
HDR = Font(bold=True)
FILL = PatternFill('solid', fgColor='DDEBF7')


def put(ws, r, c, v, header=False):
    cell = ws.cell(r, c, v)
    cell.alignment = WRAP
    if header:
        cell.font = HDR
        cell.fill = FILL
    return cell


# 1) Hojas de casos
for name in HOJAS_CASOS:
    ws = wb[name]
    for r in range(5, ws.max_row + 1):
        cid = ws.cell(r, 1).value
        if not (isinstance(cid, str) and cid.startswith('CP-')):
            continue
        g = ws.cell(r, 7)
        if isinstance(g.value, str):
            for a, b in G_REPL:
                if a in g.value:
                    g.value = g.value.replace(a, b)
        if cid in NOTAS:
            v = ws.cell(r, 22)
            v.value = ((v.value + '\n') if v.value else '') + PFX + NOTAS[cid]
            v.alignment = WRAP

# 2) Reejecuciones finales
ws = wb.create_sheet('Reejecuciones finales')
cols = ['ID del caso', 'ID del bug', 'Número de issue GitHub', 'Resultado original', 'Fecha de ejecución original',
        'Defecto o problema encontrado', 'Corrección aplicada', 'Fecha de reejecución', 'Resultado de reejecución',
        'Tipo de prueba', 'Entorno (manual / UI mocks / H2 / PostgreSQL)', 'Responsable de ejecución', 'URL de evidencia',
        'Estado actual', 'Observaciones']
for i, c in enumerate(cols, 1):
    put(ws, 1, i, c, True)
FECHA_ORIG = {'BUG-001': '16/10/2026 (Sprint 3)', 'BUG-002': '16/10/2026 (Sprint 3)', 'BUG-003': '16/10/2026 (Sprint 3)',
              'BUG-E2E-01': '23/10/2026', 'BUG-E2E-02': '23/10/2026'}
ORIG_RES = {'BUG-001': 'FAIL', 'BUG-002': 'FAIL', 'BUG-003': 'FAIL', 'BUG-E2E-01': 'FAIL', 'BUG-E2E-02': 'FAIL'}
r = 2
for it in ISSUES:
    bug = it['bug']
    fo = FECHA_ORIG.get(bug, '27/10/2026' if bug.startswith('BUG-QA') else (
        '16/10/2026' if it['n'] in (54, 57) else PV))
    ro = ORIG_RES.get(bug, 'FAIL' if bug.startswith('BUG-QA') else ('FAIL' if it['n'] == 57 else (
        'Manual PASS (modelo anterior)' if it['n'] == 54 else PV)))
    if it['n'] == 13:
        ro = 'Sin resultado original registrado'; fo = PV
    row = [it['caso'], bug, '#%d' % it['n'], ro, fo, it['orig'], it['causa'] + ' | Corrección: ' + it['correccion'],
           it['fecha'], it['resultado'], it['tipo'], it['entorno_hoja'], it['resp'],
           '\n'.join(it['evid']), it['estado_actual'],
           'Pendiente: ' + ' / '.join(it['pend'])]
    for i, v in enumerate(row, 1):
        put(ws, r, i, v)
    r += 1
put(ws, r + 1, 1, 'Nota: ningún FAIL original fue sobrescrito. 07/11/2026 no se ejecutaron Newman ni E2E real; PostgreSQL QA figura solo como resultado histórico documentado. '
    'Valores no comprobables: ' + PV + '.')
for i, w in enumerate([18, 16, 10, 16, 16, 45, 50, 30, 45, 20, 24, 24, 60, 30, 50], 1):
    ws.column_dimensions[openpyxl.utils.get_column_letter(i)].width = w
ws.freeze_panes = 'A2'

# 3) Bugs y reejecuciones (K..Q)
ws = wb['Bugs y reejecuciones']
hdr = ['Issue GitHub', 'Motivo de cierre documentado', 'Clasificación', 'Estado del issue', 'Estado de validación pendiente',
       'Evidencia vinculada', 'Observaciones (actualización 09/11/2026)']
for i, h in enumerate(hdr):
    put(ws, 1, 11 + i, h, True)
BUGS = {
    'BUG-001': ('#29', 'Reejecución manual 01/11 (enlace «Eliminar comentario»); issue sin enlace a ella', 'Defecto funcional', 'Cerrado', 'Sin test UI automatizado; Newman/PostgreSQL no reejecutados 07/11', 'COM-04 ' + COM04_EV1, 'Control actual: enlace textual, no icono.'),
    'BUG-002': ('#28', 'Reejecución manual PASS (31/10 en issue; 01/11 en planilla)', 'Defecto funcional', 'Cerrado', 'Fecha de reejecución a unificar; E2E real pendiente', RES_REEX, 'Diseño vigente: gráfico de barras.'),
    'BUG-003': ('#25', 'Videos responsive 375/778/1024 y PASS manual con observaciones de CP-COM-05', 'Defecto funcional', 'Cerrado', 'Botones de voto a 375 px; video de 778 px en vez de 767', V375 + ' | ' + V778 + ' | ' + V1024, 'Metadatos del issue erróneos (componente y caso vinculado).'),
    'BUG-E2E-01': ('#32', 'Reejecución con mocks/H2 (27/10 planilla; 31/10 issue)', 'Error de automatización / expectativa obsoleta', 'Cerrado', 'E2E real y PostgreSQL vigente pendientes', E2E01_CAP, 'Causa raíz no determinada.'),
    'BUG-E2E-02': ('#33', 'Reejecución PASS 27/10 (roles 10/10, mocks)', 'Error de automatización', 'Cerrado', 'Autorización real en E2E pendiente', E2E02_REEX, 'Causa raíz no confirmada.'),
    'BUG-QA-01': ('#35', 'Colección Newman corregida (401 vs 403)', 'Problema de autenticación (colección)', 'Cerrado', 'Newman no ejecutado 07/11', NEWMAN, ''),
    'BUG-QA-02': ('#34', 'Colección corregida; 409 en duplicado', 'Problema de autenticación (colección)', 'Cerrado', 'Newman/PostgreSQL no reejecutados 07/11', NEWMAN, ''),
    'BUG-QA-03': ('#37', 'Ruta de borrado de votos retirada; inmutabilidad', 'Expectativa obsoleta / decisión de diseño', 'Cerrado', 'Validación HTTP 404/403 en PostgreSQL QA: PENDIENTE DE VERIFICACIÓN (no ejecutada)', NEWMAN, 'El issue contradice 405 con 404/403; VotoServiceTest prueba solo el servicio.'),
    'BUG-QA-04': ('#36', 'Colección corregida (401/403/200/404)', 'Problema de autenticación (colección)', 'Cerrado', 'Newman no ejecutado 07/11', NEWMAN, 'La planilla decía «issue abierto».'),
    'BUG-QA-05': ('#38', 'Colección corregida; integridad referencial 409', 'Problema de autenticación (colección)', 'Cerrado', 'Colección sin caso de borrado exitoso; Newman no ejecutado 07/11', NEWMAN, 'Existe #38; la celda G8 decía «sin Issue».'),
}
for rr in range(2, ws.max_row + 1):
    b = ws.cell(rr, 1).value
    if b in BUGS:
        for i, v in enumerate(BUGS[b]):
            put(ws, rr, 11 + i, v)
for i in range(11, 18):
    ws.column_dimensions[openpyxl.utils.get_column_letter(i)].width = 38

# 4) Trazabilidad (H..O)
ws = wb['Trazabilidad']
hdr = ['Historia de usuario', 'Requerimiento', 'Caso de prueba', 'Test automatizado verificado', 'Entorno', 'Resultado', 'Issue', 'Evidencia']
for i, h in enumerate(hdr):
    put(ws, 1, 8 + i, h, True)
for rr in range(2, ws.max_row + 1):
    cid = ws.cell(rr, 2).value
    c = ws.cell(rr, 3)
    if isinstance(c.value, str):
        for a, b in G_REPL:
            if a in c.value:
                c.value = c.value.replace(a, b)
    if not cid:
        continue
    hu_rf = (ws.cell(rr, 1).value or '').split('/')
    hu = hu_rf[0].strip(); rf = '/'.join(hu_rf[1:]).strip() or PV
    iss = issue_de(cid) if cid.startswith('CP-') else None
    ent, res = TR.get(cid, (PV, PV))
    test = c.value if (c.value and cid in TR) else (PV if cid not in TR else '')
    vals = [hu, rf, cid, test, ent, res, ('#%d' % iss) if iss else (ws.cell(rr, 6).value or PV), EVID.get(cid, 'Ver hoja del caso / ' + L_PW)]
    for i, v in enumerate(vals):
        put(ws, rr, 8 + i, v)
for i in range(8, 16):
    ws.column_dimensions[openpyxl.utils.get_column_letter(i)].width = 40

# 5) Checklist
ws = wb['Checklist entrega']
last = 1
for rr in range(1, 200):
    if ws.cell(rr, 1).value:
        last = rr
FILAS = [
    ('Auditoría QA 07/11/2026', 'AUDITORÍA', 'Resultados verificados localmente el 07/11 (ejecuciones nuevas) frente a históricos documentados', 'docs/qa/AUDITORIA_INICIAL.md'),
    ('JUnit/H2 (07/11)', 'PASS - 66/66, 0 FAIL', 'Entorno H2/Mockito; no es PostgreSQL', L_JU),
    ('JaCoCo (07/11)', '58,88 % cobertura de líneas', 'Verificada en el reporte; Resultados 35,29 %, Votación 67,57 %', L_JA),
    ('Playwright UI con mocks (07/11)', 'PASS - 33/33', 'Todos usan page.route: pruebas de UI aisladas, NO E2E real', L_PW),
    ('Accesibilidad automatizada (07/11)', 'PASS - 6/6 (incluidas dentro de las 33, no adicionales)', 'axe sobre login, voto, ruta admin y login auditor, con mocks', L_ACC),
    ('Build FrontCiud (07/11)', 'PASS', 'Compilación del frontend ciudadano', 'docs/qa/AUDITORIA_INICIAL.md'),
    ('Newman 07/11', 'NO EJECUTADO el 07/11', 'No se inventa ejecución; sin PostgreSQL QA aislada confirmada', 'Sin evidencia'),
    ('Newman histórico 01/11', 'HISTÓRICO documentado: 60/60 solicitudes y 76/76 aserciones (según documentación)', 'No inspeccionado directamente el reporte; la planilla tiene totales inconsistentes (56/71, 58/73, 60/76)', NEWMAN),
    ('E2E real React + Spring Boot + PostgreSQL', 'NO IMPLEMENTADO / NO EJECUTADO en la auditoría', 'BLOCKED: falta PostgreSQL QA aislada', 'docs/qa/COMANDOS_REPRODUCCION.md'),
    ('Validación HTTP eliminación de votos', 'PENDIENTE DE VERIFICACIÓN', 'Contrato documentado 404/403; no verificado sobre PostgreSQL QA el 07/11 (BUG-QA-03/#37)', 'Sin evidencia'),
    ('Lector de pantalla (NVDA) y contraste', 'NVDA: PENDIENTE DE VERIFICACIÓN. Contraste: verificado por cálculo y axe solo en login/formulario de voto', 'HU-13 (#13) con evidencia de Drive sin revisar', L_ACC),
    ('Incidente Surefire', 'ADVERTENCIA', 'La primera corrida Maven del 07/11 sobrescribió los Surefire históricos del 05/11 del directorio local', 'docs/qa/INFORME_CIERRE.md'),
    ('Hoja «Inventario evidencias»', 'NO EXISTE en el libro', 'Citada en este checklist; no se creó', 'Sin evidencia'),
    ('Hoja «Reejecuciones finales»', 'AGREGADA 09/11/2026 (copia local)', 'Solo datos comprobados; el resto PENDIENTE DE VERIFICACIÓN', 'Esta planilla'),
]
rr = last + 1
for f in FILAS:
    for i, v in enumerate([f[0], f[1], f[2], f[3]], 1):
        put(ws, rr, i, v)
    rr += 1

wb.save(OUT)
print('OK', OUT)
