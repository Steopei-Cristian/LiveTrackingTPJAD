#!/bin/bash
# Runs once, when the Postgres volume is empty. One database and one login per service.
set -euo pipefail

create_db() {
  local name="$1" password="$2"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<SQL
CREATE USER ${name} WITH PASSWORD '${password}';
CREATE DATABASE ${name}_db OWNER ${name};
SQL
}

create_db auth "$AUTH_DB_PASSWORD"
create_db fleet "$FLEET_DB_PASSWORD"
create_db tracking "$TRACKING_DB_PASSWORD"

# Extensions need a superuser, so PostGIS is enabled here and not in a tracking-service migration.
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname tracking_db -c "CREATE EXTENSION IF NOT EXISTS postgis;"
