#!/usr/bin/env bash
# Print the developer portal API key from .env (local dev helper).

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "${SCRIPT_DIR}/common.sh"

ENV_FILE="${PROJECT_ROOT}/.env"

if [[ ! -f "${ENV_FILE}" ]]; then
  die "No .env file found. Run: ./script/setup-env.sh"
fi

load_dotenv

if [[ -z "${BRIGHTPLATEFORM_ADMIN_API_KEY:-}" ]]; then
  die "BRIGHTPLATEFORM_ADMIN_API_KEY is empty in .env"
fi

log "Developer portal: http://localhost:${BRIGHT_GATE_PORT:-8080}/portal"
log "Paste this API key on the login page:"
echo
echo "${BRIGHTPLATEFORM_ADMIN_API_KEY}"
echo
