#!/usr/bin/env bash
# Sinh lại toàn bộ hình PNG trong docs/diagrams/ từ mã nguồn Python (src/[0-9]*.py).
# Dùng matplotlib + phông chữ Noto Sans trong src/main/resources/fonts (250 dpi, khổ in 16 cm).
set -euo pipefail
cd "$(dirname "$0")"
targets=("$@")
if [ ${#targets[@]} -eq 0 ]; then
  targets=(src/[0-9]*.py)
fi
for py in "${targets[@]}"; do
  python3 "$py" "$(pwd)"
done
ls -1 [0-9]*.png
