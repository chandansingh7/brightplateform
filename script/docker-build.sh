#!/usr/bin/env bash
# Build BrightGate Docker image locally.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "${SCRIPT_DIR}/common.sh"

load_dotenv

DOCKERHUB_USERNAME="${DOCKERHUB_USERNAME:-}"
IMAGE_NAME="${DOCKER_IMAGE_NAME:-brightgate}"
IMAGE_TAG="${DOCKER_IMAGE_TAG:-latest}"
PLATFORM="${DOCKER_PLATFORM:-linux/amd64}"

if [[ -n "${DOCKERHUB_USERNAME}" ]]; then
  FULL_IMAGE="${DOCKERHUB_USERNAME}/${IMAGE_NAME}:${IMAGE_TAG}"
else
  FULL_IMAGE="${IMAGE_NAME}:${IMAGE_TAG}"
fi

ensure_docker

log "Building ${FULL_IMAGE} (platform: ${PLATFORM})..."
docker build \
  --platform "${PLATFORM}" \
  -f "${PROJECT_ROOT}/deploy/Dockerfile" \
  -t "${FULL_IMAGE}" \
  "${PROJECT_ROOT}"

log "Built ${FULL_IMAGE}"
log "Run full stack: DOCKER_IMAGE=${FULL_IMAGE} docker compose -f docker-compose.prod.yml up -d"
