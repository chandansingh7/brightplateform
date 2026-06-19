#!/usr/bin/env bash
# Shared helpers for BrightPlateform scripts.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"

log() {
  printf '[brightplateform] %s\n' "$*"
}

die() {
  printf '[brightplateform] ERROR: %s\n' "$*" >&2
  exit 1
}

require_cmd() {
  local cmd="$1"
  command -v "$cmd" >/dev/null 2>&1 || die "Required command not found: ${cmd}"
}

load_dotenv() {
  local env_file="${PROJECT_ROOT}/.env"
  if [[ -f "${env_file}" ]]; then
    set -a
    # shellcheck disable=SC1090
    source "${env_file}"
    set +a
    log "Loaded environment from .env"
  else
    log "No .env file found (expected at ${env_file})"
  fi
}

apply_local_defaults() {
  export BRIGHTPLATEFORM_DB_URL="${BRIGHTPLATEFORM_DB_URL:-jdbc:postgresql://localhost:5432/brightplateform}"
  export BRIGHTPLATEFORM_DB_USER="${BRIGHTPLATEFORM_DB_USER:-brightplateform}"
  export BRIGHTPLATEFORM_DB_PASSWORD="${BRIGHTPLATEFORM_DB_PASSWORD:-brightplateform_dev}"
  export BRIGHT_GATE_PORT="${BRIGHT_GATE_PORT:-8080}"
  export BRIGHT_GATE_ISSUER="${BRIGHT_GATE_ISSUER:-http://localhost:${BRIGHT_GATE_PORT}}"
}

require_runtime_secrets() {
  local missing=()
  [[ -z "${BRIGHTPLATEFORM_JWT_SECRET:-}" ]] && missing+=("BRIGHTPLATEFORM_JWT_SECRET")
  [[ -z "${BRIGHTPLATEFORM_MFA_ENCRYPTION_KEY:-}" ]] && missing+=("BRIGHTPLATEFORM_MFA_ENCRYPTION_KEY")

  if ((${#missing[@]} > 0)); then
    die "Missing required environment variables: ${missing[*]}. Run: ./script/setup-env.sh"
  fi
}

ensure_java() {
  require_cmd java
  if [[ ! -x "${PROJECT_ROOT}/gradlew" ]]; then
    die "gradlew not found in ${PROJECT_ROOT}"
  fi
}

ensure_docker() {
  require_cmd docker
  if ! docker info >/dev/null 2>&1; then
    die "Docker is not running. Start Docker Desktop and try again."
  fi
}

wait_for_postgres() {
  local retries=30
  local i
  for ((i = 1; i <= retries; i++)); do
    if docker compose -f "${PROJECT_ROOT}/docker-compose.yml" exec -T postgres \
      pg_isready -U "${BRIGHTPLATEFORM_DB_USER}" -d brightplateform >/dev/null 2>&1; then
      log "PostgreSQL is ready"
      return 0
    fi
    sleep 1
  done
  die "PostgreSQL did not become ready within ${retries}s"
}

wait_for_redis() {
  local retries=30
  local i
  for ((i = 1; i <= retries; i++)); do
    if docker compose -f "${PROJECT_ROOT}/docker-compose.yml" exec -T redis \
      redis-cli ping 2>/dev/null | grep -q PONG; then
      log "Redis is ready"
      return 0
    fi
    sleep 1
  done
  die "Redis did not become ready within ${retries}s"
}
