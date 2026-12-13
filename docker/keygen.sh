#!/bin/sh
# Creates the RSA key pair that signs and verifies JWTs, unless it already exists.
set -eu
if [ -f /secrets/jwt-private.pem ] && [ -f /secrets/jwt-public.pem ]; then
  echo "JWT keys already present."
  exit 0
fi
apk add --no-cache openssl >/dev/null
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out /secrets/jwt-private.pem
openssl pkey -in /secrets/jwt-private.pem -pubout -out /secrets/jwt-public.pem
chmod 644 /secrets/jwt-private.pem /secrets/jwt-public.pem
echo "JWT keys created."
