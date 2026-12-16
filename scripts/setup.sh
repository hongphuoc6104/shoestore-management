#!/usr/bin/env bash
# Kiem tra Java 21, build file jar neu chua co va khoi tao CSDL shoestore.db. Dung: scripts/setup.sh [--force]
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

require_java
echo "[OK] Java: $JAVA_BIN (phien ban $(java_major "$JAVA_BIN"))"

if [ "${1:-}" = "--force" ] || [ ! -f "$JAR_PATH" ]; then
    build_jar
else
    echo "[OK] Da co $JAR_PATH (dung --force de build lai)"
fi
init_db
echo "[OK] San sang. Chay phan mem: ./run.sh"
