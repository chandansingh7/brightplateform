#!/usr/bin/env bash
# Print SCIM bearer token setup instructions.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "${SCRIPT_DIR}/common.sh"

load_dotenv

if [[ -z "${BRIGHTPLATEFORM_SCIM_BEARER_TOKEN:-}" ]]; then
  TOKEN="$(openssl rand -hex 32 2>/dev/null || die 'openssl required to generate token')"
  log "SCIM is disabled (BRIGHTPLATEFORM_SCIM_BEARER_TOKEN is empty)."
  log "Add to .env:"
  printf 'BRIGHTPLATEFORM_SCIM_BEARER_TOKEN=%s\n' "${TOKEN}"
  log "Then restart BrightGate. Base URL: ${BRIGHT_GATE_ISSUER:-http://localhost:8080}/scim/v2"
else
  log "SCIM enabled. Base URL: ${BRIGHT_GATE_ISSUER:-http://localhost:8080}/scim/v2"
  log "Tenant scope: ${BRIGHTPLATEFORM_SCIM_TENANT_ID:-00000000-0000-0000-0000-000000000001}"
  log "Authorization: Bearer <BRIGHTPLATEFORM_SCIM_BEARER_TOKEN>"
fi
