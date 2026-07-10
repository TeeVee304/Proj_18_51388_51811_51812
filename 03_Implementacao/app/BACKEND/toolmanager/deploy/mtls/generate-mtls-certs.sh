#!/usr/bin/env bash
# Generates a private CA and a client certificate for OPTIONAL mTLS between the
# hardware simulators and the backend (dev only). See README.md.
set -euo pipefail

OUT="$(dirname "$0")"
DAYS=365

# 1) Private CA
openssl req -x509 -newkey rsa:2048 -sha256 -days "$DAYS" -nodes \
  -keyout "$OUT/ca.key" -out "$OUT/ca.crt" \
  -subj "/C=PT/O=STCSM-Dev/CN=STCSM-Dev-CA"

# 2) Client key + CSR
openssl req -newkey rsa:2048 -nodes \
  -keyout "$OUT/client.key" -out "$OUT/client.csr" \
  -subj "/C=PT/O=STCSM-Dev/CN=stcsm-hardware-client"

# 3) Sign the client certificate with the CA
openssl x509 -req -in "$OUT/client.csr" -CA "$OUT/ca.crt" -CAkey "$OUT/ca.key" \
  -CAcreateserial -sha256 -days "$DAYS" -out "$OUT/client.crt"

rm -f "$OUT/client.csr"
chmod 600 "$OUT"/*.key
echo "mTLS dev certs generated in $OUT (ca.crt, client.crt, client.key). Keys are git-ignored."
