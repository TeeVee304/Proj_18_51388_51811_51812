#!/usr/bin/env bash
# Generates a self-signed TLS certificate for LOCAL/DEV HTTPS only.
# NEVER use self-signed certs in production — use Let's Encrypt / a real CA.
#
# Usage:  ./app/BACKEND/toolmanager/deploy/generate-dev-certs.sh [hostname]
# Output: app/BACKEND/toolmanager/deploy/certs/dev.crt and app/BACKEND/toolmanager/deploy/certs/dev.key
set -euo pipefail

HOST="${1:-localhost}"
OUT="$(dirname "$0")/certs"
mkdir -p "$OUT"

openssl req -x509 -newkey rsa:2048 -sha256 -days 365 -nodes \
  -keyout "$OUT/dev.key" -out "$OUT/dev.crt" \
  -subj "/C=PT/O=STCSM-Dev/CN=$HOST" \
  -addext "subjectAltName=DNS:$HOST,DNS:localhost,IP:127.0.0.1"

chmod 600 "$OUT/dev.key"
echo "Dev TLS cert generated in $OUT (CN=$HOST). Point nginx ssl_certificate/ssl_certificate_key at these files."
echo "The .key is git-ignored; never commit private keys."
