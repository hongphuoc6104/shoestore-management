#!/usr/bin/env bash
# Ham dung chung cho cac script Linux/macOS cua du an (duoc "source" boi setup/run/test/reset-db).
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JAR_PATH="$PROJECT_DIR/target/shoestore-app.jar"
DB_PATH="$PROJECT_DIR/shoestore.db"

# Tra ve so phien ban chinh (major) cua lenh java truyen vao, vd 21.
java_major() {
    "$1" -version 2>&1 | awk -F'"' '/version/ {print $2; exit}' | awk -F. '{ if ($1 == "1") print $2; else print $1 }'
}

# Tim lenh java >= 21: .tools/jdk -> JAVA_HOME -> PATH -> ~/.cache/shoestore-tools/jdk.
find_java() {
    local candidates=("$PROJECT_DIR/.tools/jdk/bin/java")
    [ -n "${JAVA_HOME:-}" ] && candidates+=("$JAVA_HOME/bin/java")
    command -v java >/dev/null 2>&1 && candidates+=("$(command -v java)")
    candidates+=("$HOME/.cache/shoestore-tools/jdk/bin/java")
    local c major
    for c in "${candidates[@]}"; do
        if [ -x "$c" ]; then
            major="$(java_major "$c" || true)"
            if [ -n "$major" ] && [ "$major" -ge 21 ] 2>/dev/null; then
                echo "$c"
                return 0
            fi
        fi
    done
    return 1
}

require_java() {
    if ! JAVA_BIN="$(find_java)"; then
        echo "[LOI] Khong tim thay Java 21 tro len. Hay cai JDK 21 (vd: sudo apt install openjdk-21-jdk) roi chay lai." >&2
        exit 1
    fi
    export JAVA_BIN
}

build_jar() {
    echo "[INFO] Dang build phan mem bang Maven Wrapper (lan dau se tai Maven, can Internet)..."
    (cd "$PROJECT_DIR" && sh ./mvnw -B -q -DskipTests package)
    if [ ! -f "$JAR_PATH" ]; then
        echo "[LOI] Build that bai: khong tao duoc $JAR_PATH" >&2
        exit 1
    fi
    echo "[OK] Da tao $JAR_PATH"
}

init_db() {
    (cd "$PROJECT_DIR" && "$JAVA_BIN" -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -Djava.awt.headless=true -Dshoestore.home="$PROJECT_DIR" -jar "$JAR_PATH" --init-db)
    echo "[OK] CSDL SQLite san sang: $DB_PATH"
}
