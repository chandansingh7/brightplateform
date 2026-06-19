#!/usr/bin/env bash
# Generate RSA key pair for RS256 JWT signing.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "${SCRIPT_DIR}/common.sh"

OUT_DIR="${1:-${PROJECT_ROOT}/.keys}"
mkdir -p "${OUT_DIR}"

PRIVATE_KEY="${OUT_DIR}/jwt-private.pem"
PUBLIC_KEY="${OUT_DIR}/jwt-public.pem"

openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "${PRIVATE_KEY}"
openssl rsa -in "${PRIVATE_KEY}" -pubout -out "${PUBLIC_KEY}"
chmod 600 "${PRIVATE_KEY}"

log "Generated RSA key pair:"
log "  Private: ${PRIVATE_KEY}"
log "  Public:  ${PUBLIC_KEY}"
log ""
log "Add to .env (use file paths or inline PEM):"
log "  BRIGHTPLATEFORM_JWT_SIGNING_ALGORITHM=RS256"
log "  BRIGHTPLATEFORM_JWT_PRIVATE_KEY=\$(cat ${PRIVATE_KEY})"
log "  BRIGHTPLATEFORM_JWT_PUBLIC_KEY=\$(cat ${PUBLIC_KEY})"
log "  BRIGHTPLATEFORM_JWT_KEY_ID=brightgate-1"
