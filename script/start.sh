#!/usr/bin/env bash
# Build and run BrightPlateform (local development).

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [[ ! -f "${SCRIPT_DIR}/../.env" ]]; then
  "${SCRIPT_DIR}/setup-env.sh"
fi

"${SCRIPT_DIR}/build.sh"
exec "${SCRIPT_DIR}/run.sh"
