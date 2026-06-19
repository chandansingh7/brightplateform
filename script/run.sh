#!/usr/bin/env bash
# Start PostgreSQL (Docker) and run BrightGate.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "${SCRIPT_DIR}/common.sh"

cd "${PROJECT_ROOT}"
ensure_java
ensure_docker
load_dotenv
apply_local_defaults
require_runtime_secrets

log "Starting PostgreSQL..."
docker compose up -d postgres
wait_for_postgres

if [[ "${BRIGHTPLATEFORM_REDIS_ENABLED:-false}" == "true" ]]; then
  log "Redis enabled — starting Redis container..."
  docker compose up -d redis
  log "Redis: ${BRIGHTPLATEFORM_REDIS_HOST:-localhost}:${BRIGHTPLATEFORM_REDIS_PORT:-6379}"
else
  log "Redis disabled (set BRIGHTPLATEFORM_REDIS_ENABLED=true for distributed sessions/rate limits)"
fi

if [[ -n "${BRIGHTPLATEFORM_SCIM_BEARER_TOKEN:-}" ]]; then
  log "SCIM enabled: ${BRIGHT_GATE_ISSUER}/scim/v2"
else
  log "SCIM disabled — run ./script/show-scim-token.sh to configure"
fi

log "Starting BrightGate on port ${BRIGHT_GATE_PORT}..."
log ""
log "Gradle will stay at ~92% EXECUTING on :brightgate:bootRun while the server runs."
log "That is normal — wait for 'Started BrightGateApplication', then open:"
log "  Health:   http://localhost:${BRIGHT_GATE_PORT}/health"
log "  Swagger:  http://localhost:${BRIGHT_GATE_PORT}/docs"
log "  Portal:   http://localhost:${BRIGHT_GATE_PORT}/portal/login"
log "  Admin UI: http://localhost:${BRIGHT_GATE_PORT}/admin  (run ./script/build-admin.sh first)"
log "  Issuer:   ${BRIGHT_GATE_ISSUER}"
log ""
log "Optional:"
log "  SCIM:  ./script/show-scim-token.sh"
log "  Redis: BRIGHTPLATEFORM_REDIS_ENABLED=true in .env + docker compose up -d redis"
log ""
log "Press Ctrl+C to stop the server."
log ""

exec ./gradlew :brightgate:bootRun --no-daemon
