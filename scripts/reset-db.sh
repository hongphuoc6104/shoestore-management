#!/usr/bin/env bash
# Xoa CSDL shoestore.db (kem -wal, -shm). Lan chay ke tiep phan mem se tao lai va nap du lieu mau.
# Dung: scripts/reset-db.sh [-y]
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

if [ "${1:-}" != "-y" ] && [ -t 0 ]; then
    read -r -p "Xoa toan bo du lieu trong $DB_PATH? [y/N] " answer
    case "$answer" in
        y|Y|yes|YES) ;;
        *) echo "Da huy."; exit 0 ;;
    esac
fi

removed=0
for f in "$DB_PATH" "$DB_PATH-wal" "$DB_PATH-shm" "$DB_PATH-journal"; do
    if [ -f "$f" ]; then
        rm -f "$f"
        echo "[OK] Da xoa $(basename "$f")"
        removed=1
    fi
done
[ "$removed" -eq 1 ] || echo "[INFO] Chua co CSDL de xoa."
echo "[OK] Lan chay tiep theo (scripts/run.sh) se tao CSDL moi voi du lieu mau."
