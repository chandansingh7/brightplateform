#!/usr/bin/env bash
# Build all BrightPlateform Gradle modules.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "${SCRIPT_DIR}/common.sh"

cd "${PROJECT_ROOT}"
ensure_java

log "Building all modules..."
./gradlew build "$@"
log "Build complete"
