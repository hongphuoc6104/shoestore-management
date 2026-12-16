#!/usr/bin/env bash
# Build BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.docx + .pdf at project root.
set -euo pipefail
export PYTHONDONTWRITEBYTECODE=1

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/../.." && pwd)"
BUILD_DIR="$HERE/build"
mkdir -p "$BUILD_DIR"

OUT_DOCX="$ROOT/BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.docx"
OUT_PDF="$ROOT/BaoCao_KyNangNgheNghiep_QuanLyCuaHangGiayDep.pdf"

python3 "$HERE/measure_facts.py"
python3 "$HERE/build_report.py" "$BUILD_DIR/raw.docx"
python3 "$HERE/finalize.py" "$BUILD_DIR/raw.docx" "$OUT_DOCX" "$OUT_PDF"
ls -lh "$OUT_DOCX" "$OUT_PDF"
