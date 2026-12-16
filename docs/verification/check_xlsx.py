#!/usr/bin/env python3
"""Open .xlsx files with openpyxl and report cell types (numbers must be numeric)."""
import sys, openpyxl
ok = True
for path in sys.argv[1:]:
    wb = openpyxl.load_workbook(path)
    print(f"== {path}: sheets={wb.sheetnames}")
    for ws in wb.worksheets:
        print(f"  [{ws.title}] dims={ws.dimensions} rows={ws.max_row} cols={ws.max_column}")
        for row in ws.iter_rows(min_row=1, max_row=min(ws.max_row, 4)):
            print("   ", [(c.value, type(c.value).__name__, c.number_format) for c in row])
        # numeric-looking strings are a defect
        for row in ws.iter_rows(min_row=2):
            for c in row:
                if isinstance(c.value, str) and c.value.replace('.', '').replace(',', '').replace('-', '').strip().isdigit() and len(c.value) < 9:
                    print(f"   WARN numeric-looking string at {c.coordinate}: {c.value!r}")
                    ok = False
print("RESULT", "OK" if ok else "WARN")
