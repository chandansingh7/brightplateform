#!/usr/bin/env bash
# Start BrightGate with production profile (Redis required, Prometheus metrics, K8s-ready probes).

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

export SPRING_PROFILES_ACTIVE=production
export BRIGHTPLATEFORM_REDIS_ENABLED=true
export BRIGHTPLATEFORM_REDIS_HOST="${BRIGHTPLATEFORM_REDIS_HOST:-localhost}"
export BRIGHTPLATEFORM_REDIS_PORT="${BRIGHTPLATEFORM_REDIS_PORT:-6379}"

log "Production profile enabled (SPRING_PROFILES_ACTIVE=production)"
log "Starting PostgreSQL..."
docker compose up -d postgres
wait_for_postgres

log "Starting Redis (required for HA sessions + distributed rate limits)..."
docker compose up -d redis
wait_for_redis

log "Starting BrightGate on port ${BRIGHT_GATE_PORT}..."
log "  Liveness:  http://localhost:${BRIGHT_GATE_PORT}/actuator/health/liveness"
log "  Readiness: http://localhost:${BRIGHT_GATE_PORT}/actuator/health/readiness"
log "  Metrics:   http://localhost:${BRIGHT_GATE_PORT}/actuator/prometheus"
log "  Portal:    http://localhost:${BRIGHT_GATE_PORT}/portal/login"
log ""
log "See docs/production-deployment.md and deploy/k8s/README.md for cluster deployment."
log ""

exec ./gradlew :brightgate:bootRun --no-daemon
