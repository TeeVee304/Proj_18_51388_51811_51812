#!/usr/bin/env bash
# DAST — OWASP ZAP baseline scan against a RUNNING instance of the app.
# Passive scan + a few active baseline checks; safe to run against dev.
#
# Prereqs: Docker, and the stack running (STCDevConsole -> Start stack).
# Usage:   ./app/BACKEND/toolmanager/security/zap-baseline.sh [target-url]   (default http://localhost:8080)
set -euo pipefail

TARGET="${1:-http://localhost:8080}"
OUT="$(dirname "$0")/reports"
mkdir -p "$OUT"

echo "Running OWASP ZAP baseline against $TARGET ..."
docker run --rm --network host \
  -v "$(cd "$OUT" && pwd)":/zap/wrk/:rw \
  ghcr.io/zaproxy/zaproxy:stable zap-baseline.py \
  -t "$TARGET" \
  -r zap-report.html \
  -w zap-report.md \
  -I   # do not fail the shell on warnings; review the report

echo "ZAP report written to $OUT/zap-report.html"
echo "Review findings and record remediations in app/BACKEND/toolmanager/security/README.md."
