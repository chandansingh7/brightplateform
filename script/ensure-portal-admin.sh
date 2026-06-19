#!/usr/bin/env bash
# Ensure portal admin credentials exist in .env for email/password login.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "${SCRIPT_DIR}/common.sh"

require_cmd openssl

ENV_FILE="${PROJECT_ROOT}/.env"
[[ -f "${ENV_FILE}" ]] || die ".env not found — run ./script/setup-env.sh first"

load_dotenv

if [[ -n "${BRIGHTPLATEFORM_PORTAL_ADMIN_EMAIL:-}" && -n "${BRIGHTPLATEFORM_PORTAL_ADMIN_PASSWORD:-}" ]]; then
  log "Portal admin already configured: ${BRIGHTPLATEFORM_PORTAL_ADMIN_EMAIL}"
  log "Sign in at http://localhost:${BRIGHT_GATE_PORT:-8080}/portal/login"
  exit 0
fi

EMAIL="${BRIGHTPLATEFORM_PORTAL_ADMIN_EMAIL:-admin@localhost}"
PASSWORD="$(openssl rand -base64 18 | tr -d '\n' | tr '/+' 'Aa')"

{
  echo ""
  echo "# Portal admin (added by ./script/ensure-portal-admin.sh on $(date -u +"%Y-%m-%dT%H:%M:%SZ"))"
  echo "BRIGHTPLATEFORM_PORTAL_ADMIN_EMAIL=${EMAIL}"
  echo "BRIGHTPLATEFORM_PORTAL_ADMIN_PASSWORD=${PASSWORD}"
} >> "${ENV_FILE}"

log "Added portal admin credentials to ${ENV_FILE}"
log "Email:    ${EMAIL}"
log "Password: ${PASSWORD}"
log "Restart BrightGate (./script/run.sh) so the admin account is bootstrapped on startup."
log "Then sign in at http://localhost:${BRIGHT_GATE_PORT:-8080}/portal/login"
