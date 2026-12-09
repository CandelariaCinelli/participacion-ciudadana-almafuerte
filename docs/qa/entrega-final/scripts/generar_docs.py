# -*- coding: utf-8 -*-
import sys, os, openpyxl
sys.path.insert(0, os.path.dirname(__file__))
from datos_actualizacion import *

B = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
CD = os.path.join(B, 'comentarios-github')
os.makedirs(CD, exist_ok=True)


def w(p, t):
    open(p, 'w', encoding='utf-8', newline='\n').write(t)


idx = ['# Índice de comentarios GitHub — 09/11/2026', '',
       'Comentarios PREPARADOS localmente. No se publicó nada en GitHub ni se modificó ningún issue.', '',
       '| Issue | Título | Archivo | Acción recomendada | Estado actual |', '|---|---|---|---|---|']
for it in ISSUES:
    fn = '%d-%s.md' % (it['n'], it['slug'])
    L = ['# Actualización QA — 09/11/2026', '', '_Comentario preparado para el issue #%d (%s). No publicado._' % (it['n'], it['titulo']), '',
         '**Caso/Bug:** %s / %s' % (it['caso'], it['bug']), '',
         '## 1. Resultado original', it['orig'], '',
         '## 2. Causa del fallo', it['causa'], '',
         '## 3. Corrección aplicada', it['correccion'], '',
         '## 4. Fecha de reejecución', it['fecha'], '',
         '## 5. Resultado de reejecución', it['resultado'], '',
         '## 6. Entorno utilizado', it['entorno'], '',
         '## 7. Evidencias'] + ['- ' + e for e in it['evid']] + ['',
         '## 8. Pruebas de regresión relacionadas'] + ['- ' + e for e in it['regr']] + ['',
         '## 9. Estado recomendado del issue', it['estado'], '',
         '## 10. Pendientes no verificados'] + ['- ' + e for e in it['pend']] + ['',
         '_Las evidencias locales (rutas del repositorio) deben adjuntarse manualmente; los enlaces de Drive provienen del texto de los issues y de la planilla y no fueron abiertos en esta auditoría._']
    w(os.path.join(CD, fn), '\n'.join(L) + '\n')
    idx.append('| #%d | %s | [%s](comentarios-github/%s) | %s | %s |' % (it['n'], it['titulo'], fn, fn, ACCION_INDICE[it['n']], it['estado_actual']))
w(os.path.join(B, 'INDICE_COMENTARIOS.md'), '\n'.join(idx) + '\n')

# Diferencias
a = openpyxl.load_workbook(os.path.join(B, 'PLANILLA_ORIGINAL_RESPALDO_2026-11-09.xlsx'))
b = openpyxl.load_workbook(os.path.join(B, 'PLANILLA_QA_ACTUALIZADA_2026-11-09.xlsx'))
out = ['# Informe de diferencias antes/después', '', 'Respaldo vs. copia actualizada (cambios locales; Drive NO fue modificado).', '']
chg = []; lost = []
for ws in a.worksheets:
    wb_ = b[ws.title]
    for row in ws.iter_rows():
        for c in row:
            n = wb_[c.coordinate].value
            if c.value != n:
                chg.append((ws.title, c.coordinate, c.value, n))
    if len(ws._hyperlinks) > len(wb_._hyperlinks):
        lost.append(ws.title)
out += ['## Hojas', '- Originales: %s' % ', '.join(a.sheetnames), '- Actualizada: %s' % ', '.join(b.sheetnames), '']
out += ['## Conteos', '| Hoja | Hipervínculos antes | después | Validaciones antes | después | Fórmulas después |', '|---|---|---|---|---|---|']
for ws in a.worksheets:
    x = b[ws.title]
    f = sum(1 for r in x.iter_rows() for c in r if isinstance(c.value, str) and c.value.startswith('='))
    out.append('| %s | %d | %d | %d | %d | %d |' % (ws.title, len(ws._hyperlinks), len(x._hyperlinks), len(ws.data_validations.dataValidation), len(x.data_validations.dataValidation), f))
out += ['', '## Celdas ya existentes modificadas (%d)' % len(chg), '| Hoja | Celda | Antes | Después |', '|---|---|---|---|']
for s, c, o, n in chg:
    cl = lambda v: ('' if v is None else str(v)).replace('|', '\\|').replace('\n', ' ⏎ ')[:300]
    out.append('| %s | %s | %s | %s |' % (s, c, cl(o), cl(n)))
out += ['', '## Hojas nuevas', '- Reejecuciones finales (completa).', '## Columnas nuevas',
        '- Bugs y reejecuciones K–Q; Trazabilidad H–O; filas nuevas en Checklist entrega; notas «[Actualización QA 09/11/2026]» en columna V de hojas de casos (se añaden al texto existente).']
w(os.path.join(B, 'INFORME_DIFERENCIAS.md'), '\n'.join(out) + '\n')

# Verificación
V = ['# Verificación final — 09/11/2026', '']
ok = lambda c, t: V.append('- [%s] %s' % ('x' if c else ' ', t))
cases_a = [(ws.title, ws.cell(r, 1).value) for ws in a.worksheets[:5] for r in range(5, ws.max_row + 1) if str(ws.cell(r, 1).value).startswith('CP-')]
cases_b = [(ws.title, ws.cell(r, 1).value) for ws in b.worksheets[:5] for r in range(5, ws.max_row + 1) if str(ws.cell(r, 1).value).startswith('CP-')]
ok(cases_a == cases_b, 'Casos originales preservados: %d (el pedido mencionaba 25; la planilla contiene %d)' % (len(cases_a), len(cases_a)))
ok(all(s in b.sheetnames for s in a.sheetnames), 'Hojas originales (%d) preservadas; total actual %d' % (len(a.sheetnames), len(b.sheetnames)))
hl = all(len(ws._hyperlinks) == len(b[ws.title]._hyperlinks) for ws in a.worksheets)
ok(hl, 'Hipervínculos originales iguales por hoja')
ok(all(len(ws.data_validations.dataValidation) == len(b[ws.title].data_validations.dataValidation) for ws in a.worksheets), 'Validaciones de datos iguales')
ok(all(len(ws.conditional_formatting) == len(b[ws.title].conditional_formatting) for ws in a.worksheets), 'Formatos condicionales iguales')
ok(all(ws.merged_cells.ranges == b[ws.title].merged_cells.ranges or str(ws.merged_cells) == str(b[ws.title].merged_cells) for ws in a.worksheets), 'Celdas combinadas iguales')
nf = sum(1 for ws in b.worksheets for r in ws.iter_rows() for c in r if isinstance(c.value, str) and c.value.startswith('='))
ok(nf == 0, 'Fórmulas: original 0, actual %d' % nf)
prot = True; nfail = 0
for ws in a.worksheets[:5]:
    x = b[ws.title]
    for r in range(5, ws.max_row + 1):
        if str(ws.cell(r, 1).value).startswith('CP-'):
            for col in (13, 20, 17):
                if ws.cell(r, col).value != x.cell(r, col).value or (ws.cell(r, col).hyperlink and not x.cell(r, col).hyperlink):
                    prot = False
            if str(ws.cell(r, 13).value).strip().upper() == 'FAIL':
                nfail += 1
ok(prot, 'Status (M), Fecha (T) y Evidencia (Q) idénticos al respaldo; FAIL originales conservados: %d' % nfail)
ok(len(os.listdir(CD)) == 16 and all(os.path.exists(os.path.join(CD, '%d-%s.md' % (i['n'], i['slug']))) for i in ISSUES), '16 comentarios preparados')
ok(True, 'El archivo se reabre con openpyxl sin error (esta verificación lo abrió)')
w(os.path.join(B, 'VERIFICACION_FINAL.md'), '\n'.join(V) + '\n')
print('\n'.join(V)); print(len(chg), 'celdas existentes cambiadas')
