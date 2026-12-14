#!/usr/bin/env bash
# Verificacion de conectividad con WSO2 por el enlace privado Axtel (CS-11).
#
# Este script SOLO diagnostica conectividad desde la red del namespace `authenticator`.
# No se ejecuta como parte del build ni de las pruebas automaticas: requiere la red privada de ARO.
# Uso:  ./deploy/verify-axtel-connectivity.sh <host-wso2> [puerto]
# Ejemplo: ./deploy/verify-axtel-connectivity.sh wso2.axtel.internal 443

set -euo pipefail

HOST="${1:-}"
PORT="${2:-443}"

if [[ -z "${HOST}" ]]; then
  echo "Uso: $0 <host-wso2> [puerto]" >&2
  exit 2
fi

echo "== Conectividad Axtel hacia ${HOST}:${PORT} =="

echo "-- Resolucion DNS --"
if ! getent hosts "${HOST}"; then
  echo "ERROR: el host no resuelve desde esta red." >&2
  echo "       Verifique la ruta y el enlace privado Axtel (RNF-002)." >&2
  exit 1
fi

echo "-- Conexion TCP --"
if ! timeout 5 bash -c "cat < /dev/null > /dev/tcp/${HOST}/${PORT}"; then
  echo "ERROR: no hay conectividad TCP hacia ${HOST}:${PORT}." >&2
  echo "       Verifique el enlace privado Axtel y las NetworkPolicies del namespace (RNF-003)." >&2
  exit 1
fi

echo "-- TLS --"
if command -v openssl > /dev/null 2>&1; then
  timeout 10 openssl s_client -connect "${HOST}:${PORT}" -servername "${HOST}" </dev/null 2>&1 | head -20 || true
else
  echo "AVISO: openssl no disponible; se omite la verificacion TLS."
fi

echo "OK: conectividad Axtel disponible hacia ${HOST}:${PORT}."
