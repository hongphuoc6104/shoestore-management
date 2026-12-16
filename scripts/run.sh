#!/usr/bin/env bash
# Chay phan mem (tu build neu chua co jar). CSDL shoestore.db nam o thu muc goc du an.
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

require_java
[ -f "$JAR_PATH" ] || build_jar

cd "$PROJECT_DIR"
exec "$JAVA_BIN" -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -Dshoestore.home="$PROJECT_DIR" -jar "$JAR_PATH" "$@"
