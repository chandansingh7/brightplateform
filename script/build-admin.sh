#!/usr/bin/env bash
# Build the React admin console into brightgate static resources.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "${SCRIPT_DIR}/common.sh"

require_cmd npm

cd "${PROJECT_ROOT}/admin-console"
npm install
npm run build

log "Admin console built to brightgate/src/main/resources/static/admin"
log "Open http://localhost:${BRIGHT_GATE_PORT:-8080}/admin after restarting BrightGate"
