# -*- coding: utf-8 -*-
import os, re, openpyxl
B = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
P1 = os.path.join(B, 'PLANILLA_QA_ACTUALIZADA_2026-11-09_v1.xlsx')
P2 = os.path.join(B, 'PLANILLA_QA_ACTUALIZADA_2026-11-09_v2.xlsx')
PU = r'C:\Users\Usuario\AlmaVota\Planilla Test Case.xlsx'
a, b, u = openpyxl.load_workbook(P1), openpyxl.load_workbook(P2), openpyxl.load_workbook(PU)
hl = lambda ws: sum(1 for r in ws.iter_rows() for c in r if c.hyperlink)
fm = lambda ws: sum(1 for r in ws.iter_rows() for c in r if isinstance(c.value, str) and c.value.startswith('='))
cl = lambda v: ('' if v is None else str(v)).replace('|', '\\|').replace('\n', ' ⏎ ')
chg = [(ws.title, c.coordinate, c.value, b[ws.title][c.coordinate].value) for ws in a for r in ws.iter_rows() for c in r if c.value != b[ws.title][c.coordinate].value]
new = []
for ws in b:
    x = a[ws.title]
    for r in ws.iter_rows():
        for c in r:
            if c.value is not None and x[c.coordinate].value is None and c.column > x.max_column - 0 and False:
                pass
out = ['# Informe de cambios — segunda pasada de consistencia (v1 → v2)', '',
       'Base: `PLANILLA_QA_ACTUALIZADA_2026-11-09_v1.xlsx` (copia congelada de la planilla antes de esta pasada). Resultado: `PLANILLA_QA_ACTUALIZADA_2026-11-09_v2.xlsx`. Cambios locales; Drive y GitHub no fueron modificados.', '',
       '## Verificaciones', '| Hoja | Hipervínculos v1/v2/copia 14:22 | Validaciones v1/v2 | Form. condicionales v1/v2 | Combinadas iguales | Fórmulas v2 |', '|---|---|---|---|---|---|']
for ws in a:
    x = b[ws.title]; y = u[ws.title] if ws.title in u.sheetnames else None
    out.append('| %s | %d/%d/%s | %d/%d | %d/%d | %s | %d |' % (ws.title, hl(ws), hl(x), hl(y) if y else '—', len(ws.data_validations.dataValidation), len(x.data_validations.dataValidation),
               len(ws.conditional_formatting), len(x.conditional_formatting), 'sí' if str(ws.merged_cells) == str(x.merged_cells) else 'NO', fm(x)))
ids = lambda wbk: [(ws.title, ws.cell(r, 1).value) for ws in wbk.worksheets[:5] for r in range(5, ws.max_row + 1) if str(ws.cell(r, 1).value).startswith('CP-')]
prot = all(a[ws.title].cell(r, c).value == b[ws.title].cell(r, c).value for ws in a.worksheets[:5] for r in range(5, ws.max_row + 1) if str(ws.cell(r, 1).value).startswith('CP-') for c in (13, 17, 20))
nfail = sum(1 for ws in b.worksheets[:5] for r in range(5, ws.max_row + 1) if str(ws.cell(r, 1).value).startswith('CP-') and str(ws.cell(r, 13).value).strip().upper() == 'FAIL')
out += ['', '- Casos: v1 %d, v2 %d (idénticos: %s).' % (len(ids(a)), len(ids(b)), ids(a) == ids(b)),
        '- Hojas v2 (%d): %s' % (len(b.sheetnames), ', '.join(b.sheetnames)),
        '- Status (M), Evidencia (Q) y Fecha (T) idénticos entre v1 y v2: %s. FAIL en Status v2: %d.' % (prot, nfail)]
bad = []
ws = b['Bugs y reejecuciones']
for r in range(2, 12):
    for c in (7, 10):
        if re.search(r'sigue abierto|sin Issue|Crear Issue|Cerrar Issue|Cerrar con|^Reejecutar', str(ws.cell(r, c).value)):
            bad.append((r, c))
out.append('- Residuos operativos contradictorios en G/J de «Bugs y reejecuciones»: %s (los originales están preservados en R y S).' % (bad or 'ninguno'))
hist_ok = all(ws.cell(r, 18).value == a['Bugs y reejecuciones'].cell(r, 7).value and ws.cell(r, 19).value == a['Bugs y reejecuciones'].cell(r, 10).value for r in range(2, 12))
out.append('- Historial R/S igual al contenido G/J de v1: %s.' % hist_ok)
out += ['', '## Celdas existentes modificadas (%d)' % len(chg), '| Hoja | Celda | Antes (v1) | Después (v2) |', '|---|---|---|---|']
for s, c, o, n in chg:
    out.append('| %s | %s | %s | %s |' % (s, c, cl(o)[:350], cl(n)[:700]))
out += ['', '## Celdas nuevas', '- Bugs y reejecuciones: cabeceras R1 y S1; R2:S11 con el estado y la acción originales (columnas G y J de v1).']
open(os.path.join(B, 'INFORME_CAMBIOS_V2.md'), 'w', encoding='utf-8', newline='\n').write('\n'.join(out) + '\n')
print('\n'.join(out[:22]))
print(len(chg))
