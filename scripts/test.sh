#!/usr/bin/env bash
# Chay toan bo kiem thu JUnit 5. Tham so them duoc chuyen cho Maven,
# vd: scripts/test.sh -Dtest=DatabaseSchemaAndSeedTest
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

cd "$PROJECT_DIR"
status=0
sh ./mvnw -B test "$@" || status=$?
echo
echo "[INFO] Bao cao chi tiet: target/surefire-reports/"
exit $status
