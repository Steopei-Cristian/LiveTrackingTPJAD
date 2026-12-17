#!/usr/bin/env bash
# Regenerates the API reference into docs/api:
#   docs/api/java      – Javadoc for every Maven module (private members included)
#   docs/api/frontend  – TypeDoc for frontend/src
# Both generators fail on a missing comment, so a clean run means every method is documented.
set -euo pipefail
cd "$(dirname "$0")/.."

echo "› Javadoc (all modules)"
mvn -q javadoc:aggregate
rm -rf docs/api/java
mkdir -p docs/api
cp -R target/reports/apidocs docs/api/java

echo "› TypeDoc (frontend)"
npm --prefix tools/typedoc ci --silent
npm --prefix tools/typedoc run docs --silent

echo "API docs written to docs/api (open docs/api/java/index.html and docs/api/frontend/index.html)"
