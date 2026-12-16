#!/usr/bin/env bash
# Chay phan mem bang 1 lenh: ./run.sh  (tu kiem tra Java 21, build jar neu chua co).
exec "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/scripts/run.sh" "$@"
