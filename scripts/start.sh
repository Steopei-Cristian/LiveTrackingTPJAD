#!/usr/bin/env bash
# Starts the whole LiveTracking system locally with Docker Compose and waits until every service is healthy:
# PostgreSQL + PostGIS, RabbitMQ, the JWT key generator, auth-service, fleet-service, tracking-service,
# gps-simulator, the gateway and the frontend.
#
# Usage: scripts/start.sh [--no-build]
#   --no-build  reuse the images already built instead of rebuilding them from the sources
#
# Stop with `docker compose down` (data is kept) or `docker compose down -v` (data is deleted).
set -euo pipefail
cd "$(dirname "$0")/.."

BUILD=(--build)
for arg in "$@"; do
  case "$arg" in
    --no-build) BUILD=() ;;
    *) echo "Unknown option: $arg (supported: --no-build)" >&2; exit 2 ;;
  esac
done

# Docker: on macOS the engine usually comes from Colima, which is started here when it is installed but stopped.
if [ -S "$HOME/.colima/default/docker.sock" ]; then
  export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
fi
if ! docker info >/dev/null 2>&1; then
  if command -v colima >/dev/null 2>&1; then
    echo "› Starting Colima"
    colima start
    export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
  else
    echo "Docker is not running. Start Docker Desktop or Colima and run this script again." >&2
    exit 1
  fi
fi

# Configuration: .env holds the Mapbox token used by fleet-service (routes) and the frontend build (maps).
if [ ! -f .env ]; then
  cp .env.example .env
  echo "Created .env from .env.example. Set MAPBOX_TOKEN in it, then run this script again." >&2
  exit 1
fi
if ! grep -Eq '^MAPBOX_TOKEN=.+' .env; then
  echo "Warning: MAPBOX_TOKEN is empty in .env, so maps and ride routes will not work." >&2
fi

echo "› Starting all services (the first build takes a few minutes)"
docker compose up ${BUILD[@]+"${BUILD[@]}"} -d --wait

cat <<'EOF'

LiveTracking is running:
  App               http://localhost:3000
  API gateway       http://localhost:8080
  RabbitMQ console  http://localhost:15672

Demo accounts: contracts/src/main/resources/seed/users.json
Stop: docker compose down    (add -v to also delete the data)
EOF
