#!/usr/bin/env bash
# Runs every test suite of the project, one stage after the other, and prints a summary:
#   1. Backend:  mvn verify (unit tests and the failsafe integration tests of every module)
#   2. Frontend: vitest
#   3. E2E:      Playwright against the running Docker stack
#
# Usage: scripts/test-all.sh [--skip-e2e]
# Exit code: 0 all stages passed, 1 a stage failed, 2 Docker is not running.
set -uo pipefail
cd "$(dirname "$0")/.."

SKIP_E2E=false
for arg in "$@"; do
  case "$arg" in
    --skip-e2e) SKIP_E2E=true ;;
    *) echo "Unknown option: $arg (supported: --skip-e2e)" >&2; exit 2 ;;
  esac
done

# Colima keeps its Docker socket in the home directory; Testcontainers and the docker CLI need to know.
if [ -S "$HOME/.colima/default/docker.sock" ]; then
  export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
  export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
fi

# Testcontainers (backend integration tests) and the E2E stack both need Docker.
if ! docker info >/dev/null 2>&1; then
  echo "Docker is not running (start Colima)" >&2
  exit 2
fi

NAMES=()
RESULTS=()
DURATIONS=()

# stage <name> <command...>: runs the command, streams its output and records PASS/FAIL with seconds.
stage() {
  local name="$1"
  shift
  echo
  echo "=== $name ==="
  local start=$SECONDS
  "$@"
  local status=$?
  NAMES+=("$name")
  DURATIONS+=("$((SECONDS - start))")
  if [ "$status" -eq 0 ]; then RESULTS+=("PASS"); else RESULTS+=("FAIL"); fi
}

# The E2E suite drives the real stack, so bring it up (and wait for healthy) before the first stage that needs it.
e2e_stage() {
  docker compose up -d --wait || return 1
  npm --prefix e2e test
}

stage "Backend (mvn verify)" mvn -q verify
stage "Frontend (vitest)" npm --prefix frontend test
if [ "$SKIP_E2E" = false ]; then
  stage "E2E (playwright)" e2e_stage
fi

echo
echo "=== Summary ==="
failed=0
for i in "${!NAMES[@]}"; do
  printf '%-4s  %-24s %4ss\n' "${RESULTS[$i]}" "${NAMES[$i]}" "${DURATIONS[$i]}"
  [ "${RESULTS[$i]}" = "FAIL" ] && failed=1
done
exit "$failed"
