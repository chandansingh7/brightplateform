#!/usr/bin/env bash
# Push BrightGate image to Docker Hub.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=common.sh
source "${SCRIPT_DIR}/common.sh"

load_dotenv

DOCKERHUB_USERNAME="${DOCKERHUB_USERNAME:-}"
IMAGE_NAME="${DOCKER_IMAGE_NAME:-brightgate}"
IMAGE_TAG="${DOCKER_IMAGE_TAG:-latest}"

if [[ -z "${DOCKERHUB_USERNAME}" ]]; then
  die "Set DOCKERHUB_USERNAME in .env or your environment (your Docker Hub account name)."
fi

FULL_IMAGE="${DOCKERHUB_USERNAME}/${IMAGE_NAME}:${IMAGE_TAG}"

ensure_docker

if ! docker image inspect "${FULL_IMAGE}" >/dev/null 2>&1; then
  log "Image ${FULL_IMAGE} not found locally — building first..."
  DOCKERHUB_USERNAME="${DOCKERHUB_USERNAME}" DOCKER_IMAGE_TAG="${IMAGE_TAG}" \
    "${SCRIPT_DIR}/docker-build.sh"
fi

log "Pushing ${FULL_IMAGE} to Docker Hub..."
docker push "${FULL_IMAGE}"

if [[ "${IMAGE_TAG}" != "latest" ]]; then
  LATEST_IMAGE="${DOCKERHUB_USERNAME}/${IMAGE_NAME}:latest"
  log "Tagging ${LATEST_IMAGE}..."
  docker tag "${FULL_IMAGE}" "${LATEST_IMAGE}"
  docker push "${LATEST_IMAGE}"
fi

log "Published ${FULL_IMAGE}"
log "Pull with: docker pull ${FULL_IMAGE}"
