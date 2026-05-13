#!/usr/bin/env bash
set -euo pipefail

require_command() {
  local cmd="$1"
  if ! command -v "${cmd}" >/dev/null 2>&1; then
    echo "${cmd} not found" >&2
    exit 1
  fi
}

require_command scp
require_command ssh
require_command tar

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../apps/server" && pwd)"
SSH_HOST="${SSH_HOST:-xiaoyi}"
REMOTE_BASE="${REMOTE_BASE:-/opt/xiaoyi/gen2/server}"
REMOTE_RELEASES_DIR="${REMOTE_BASE}/releases"
REMOTE_CACHE_DIR="${REMOTE_BASE}/cache"
REMOTE_ENV_FILE="${REMOTE_BASE}/.env"
REMOTE_LOG_DIR="${REMOTE_BASE}/logs"
REMOTE_CURRENT_FILE="${REMOTE_BASE}/current_image.txt"
REMOTE_PREVIOUS_FILE="${REMOTE_BASE}/previous_image.txt"
CONTAINER_NAME="${CONTAINER_NAME:-xiaoyifly-gen2-server}"
CONTAINER_LOG_DIR="${CONTAINER_LOG_DIR:-/app/logs}"
CONTAINER_UID="${CONTAINER_UID:-999}"
CONTAINER_GID="${CONTAINER_GID:-999}"
IMAGE_REPO="${IMAGE_REPO:-xiaoyifly/gen2-server}"
RUNTIME_BASE_REPO="${RUNTIME_BASE_REPO:-xiaoyifly/gen2-server-runtime-base}"
RUNTIME_BASE_TAG="${RUNTIME_BASE_TAG:-20260316-1}"
UPSTREAM_BASE_IMAGE="${UPSTREAM_BASE_IMAGE:-eclipse-temurin:21-jre-jammy}"
HEALTHCHECK_URL="${HEALTHCHECK_URL:-http://127.0.0.1:29000/health}"
HEALTHCHECK_RETRIES="${HEALTHCHECK_RETRIES:-20}"
HEALTHCHECK_INTERVAL="${HEALTHCHECK_INTERVAL:-3}"
KEEP_RELEASES="${KEEP_RELEASES:-5}"
KEEP_IMAGE_TAGS="${KEEP_IMAGE_TAGS:-5}"
REQUESTED_TAG="auto"
PACKAGE_MODE="${PACKAGE_MODE:-installDist}"

# 自定义网络（用于容器间通信，如 PicoClaw）
NETWORK="${NETWORK:-xiaoyi-gen2-net}"

RUNTIME_BASE_IMAGE="${RUNTIME_BASE_REPO}:${RUNTIME_BASE_TAG}"
RELEASE_BUNDLE_NAME="release.tar.gz"

usage() {
  cat <<EOF
Usage: ./deploy.sh [tag]

Environment overrides:
  SSH_HOST             Remote SSH host (default: xiaoyi)
  REMOTE_BASE          Remote deploy base (default: /opt/xiaoyi/gen2/server)
  IMAGE_REPO           Service image repo (default: xiaoyifly/gen2-server)
  RUNTIME_BASE_REPO    Runtime base image repo (default: xiaoyifly/gen2-server-runtime-base)
  RUNTIME_BASE_TAG     Runtime base image tag (default: 20260316-1)
  UPSTREAM_BASE_IMAGE  Upstream base image for Dockerfile.base (default: eclipse-temurin:21-jre-jammy)
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -h|--help)
      usage
      exit 0
      ;;
    *)
      if [[ "${REQUESTED_TAG}" == "auto" ]]; then
        REQUESTED_TAG="$1"
        shift
      else
        echo "unexpected argument: $1" >&2
        exit 1
      fi
      ;;
  esac
done

if [[ "${REQUESTED_TAG}" == "auto" || -z "${REQUESTED_TAG}" ]]; then
  GIT_COMMIT="$(git -C "${SCRIPT_DIR}" rev-parse --short HEAD 2>/dev/null || echo "nogit")"
  TIMESTAMP="$(date +"%Y%m%d%H%M%S")"
  IMAGE_TAG="v${TIMESTAMP}-${GIT_COMMIT}"
  AUTO_TAG=true
else
  IMAGE_TAG="${REQUESTED_TAG}"
  AUTO_TAG=false
fi

IMAGE_FULL="${IMAGE_REPO}:${IMAGE_TAG}"
REMOTE_RELEASE_DIR="${REMOTE_RELEASES_DIR}/${IMAGE_TAG}"
BASE_TAR_NAME="runtime-base_${RUNTIME_BASE_TAG}.tar"
LOCAL_TMP_DIR=""
LOCAL_RELEASE_BUNDLE=""
LOCAL_BASE_TAR=""

cleanup_local() {
  if [[ -n "${LOCAL_TMP_DIR}" && -d "${LOCAL_TMP_DIR}" ]]; then
    rm -rf "${LOCAL_TMP_DIR}"
  fi
  if [[ -n "${LOCAL_RELEASE_BUNDLE}" && -f "${LOCAL_RELEASE_BUNDLE}" ]]; then
    rm -f "${LOCAL_RELEASE_BUNDLE}"
  fi
  if [[ -n "${LOCAL_BASE_TAR}" && -f "${LOCAL_BASE_TAR}" ]]; then
    rm -f "${LOCAL_BASE_TAR}"
  fi
}

trap cleanup_local EXIT

prepare_release_bundle() {
  cd "${SCRIPT_DIR}"

  if [[ "${PACKAGE_MODE}" == "fatJar" ]]; then
    echo "PACKAGE_MODE=fatJar is not supported by deploy.sh; build fat jar explicitly with ./gradlew shadowJar -PfatJar if needed" >&2
    exit 1
  fi
  ./gradlew --no-daemon clean installDist -x test

  LOCAL_TMP_DIR="$(mktemp -d)"
  cp "${SCRIPT_DIR}/Dockerfile.release" "${LOCAL_TMP_DIR}/Dockerfile.release"
  cp "${SCRIPT_DIR}/docker/entrypoint.sh" "${LOCAL_TMP_DIR}/entrypoint.sh"
  local install_dir="${SCRIPT_DIR}/build/install/xiaoyi-gen2-server"
  if [[ ! -d "${install_dir}" ]]; then
    echo "installDist output not found: ${install_dir}" >&2
    exit 1
  fi
  cp -R "${install_dir}" "${LOCAL_TMP_DIR}/app"
  LOCAL_RELEASE_BUNDLE="${SCRIPT_DIR}/release_${IMAGE_TAG}.tar.gz"
  tar -C "${LOCAL_TMP_DIR}" -czf "${LOCAL_RELEASE_BUNDLE}" app Dockerfile.release entrypoint.sh
}

remote_has_runtime_base() {
  ssh "${SSH_HOST}" "sudo docker image inspect '${RUNTIME_BASE_IMAGE}' >/dev/null 2>&1"
}

prepare_runtime_base_tar() {
  require_command docker
  if ! docker image inspect "${RUNTIME_BASE_IMAGE}" >/dev/null 2>&1; then
    docker build \
      --build-arg "UPSTREAM_BASE_IMAGE=${UPSTREAM_BASE_IMAGE}" \
      -f "${SCRIPT_DIR}/Dockerfile.base" \
      -t "${RUNTIME_BASE_IMAGE}" \
      "${SCRIPT_DIR}"
  fi

  LOCAL_BASE_TAR="${SCRIPT_DIR}/${BASE_TAR_NAME}"
  docker save -o "${LOCAL_BASE_TAR}" "${RUNTIME_BASE_IMAGE}"
}

upload_artifacts() {
  ssh "${SSH_HOST}" "mkdir -p '${REMOTE_RELEASE_DIR}' '${REMOTE_CACHE_DIR}' '${REMOTE_LOG_DIR}'"
  scp "${LOCAL_RELEASE_BUNDLE}" "${SSH_HOST}:${REMOTE_RELEASE_DIR}/${RELEASE_BUNDLE_NAME}"

  if [[ -n "${LOCAL_BASE_TAR}" && -f "${LOCAL_BASE_TAR}" ]]; then
    scp "${LOCAL_BASE_TAR}" "${SSH_HOST}:${REMOTE_CACHE_DIR}/${BASE_TAR_NAME}"
  fi
}

run_remote_release() {
  ssh "${SSH_HOST}" \
    env \
      IMAGE_REPO="${IMAGE_REPO}" \
      IMAGE_TAG="${IMAGE_TAG}" \
      IMAGE_FULL="${IMAGE_FULL}" \
      AUTO_TAG="${AUTO_TAG}" \
      RUNTIME_BASE_IMAGE="${RUNTIME_BASE_IMAGE}" \
      REMOTE_RELEASE_DIR="${REMOTE_RELEASE_DIR}" \
      REMOTE_CACHE_DIR="${REMOTE_CACHE_DIR}" \
      REMOTE_ENV_FILE="${REMOTE_ENV_FILE}" \
      REMOTE_LOG_DIR="${REMOTE_LOG_DIR}" \
      REMOTE_CURRENT_FILE="${REMOTE_CURRENT_FILE}" \
      REMOTE_PREVIOUS_FILE="${REMOTE_PREVIOUS_FILE}" \
      CONTAINER_NAME="${CONTAINER_NAME}" \
      CONTAINER_LOG_DIR="${CONTAINER_LOG_DIR}" \
      CONTAINER_UID="${CONTAINER_UID}" \
      CONTAINER_GID="${CONTAINER_GID}" \
      NETWORK="${NETWORK}" \
      RELEASE_BUNDLE_NAME="${RELEASE_BUNDLE_NAME}" \
      BASE_TAR_NAME="${BASE_TAR_NAME}" \
      HEALTHCHECK_URL="${HEALTHCHECK_URL}" \
      HEALTHCHECK_RETRIES="${HEALTHCHECK_RETRIES}" \
      HEALTHCHECK_INTERVAL="${HEALTHCHECK_INTERVAL}" \
      KEEP_RELEASES="${KEEP_RELEASES}" \
      KEEP_IMAGE_TAGS="${KEEP_IMAGE_TAGS}" \
      "bash -s" <<'REMOTE_SCRIPT'
set -euo pipefail

health_check() {
  local url="$1"
  local retries="$2"
  local interval="$3"
  local attempt

  for ((attempt=1; attempt<=retries; attempt++)); do
    if command -v curl >/dev/null 2>&1; then
      if curl -fsS "$url" >/dev/null 2>&1; then
        return 0
      fi
    elif command -v wget >/dev/null 2>&1; then
      if wget -q -O - "$url" >/dev/null 2>&1; then
        return 0
      fi
    fi
    sleep "$interval"
  done

  return 1
}

cleanup_releases() {
  local keep="$1"
  local -a release_dirs=()
  local i

  shopt -s nullglob
  release_dirs=("${REMOTE_RELEASE_DIR%/*}"/v*)
  shopt -u nullglob

  if (( ${#release_dirs[@]} <= keep )); then
    return 0
  fi

  IFS=$'\n' release_dirs=($(ls -1dt "${REMOTE_RELEASE_DIR%/*}"/v*))
  unset IFS

  for ((i=keep; i<${#release_dirs[@]}; i++)); do
    rm -rf "${release_dirs[$i]}"
  done
}

cleanup_images() {
  local keep="$1"
  local current_image="$2"
  local previous_image="$3"
  local -a image_refs=()
  local image
  local kept=0

  while IFS= read -r image; do
    [[ -z "$image" ]] && continue
    [[ "$image" == "${IMAGE_REPO}:latest" ]] && continue
    image_refs+=("$image")
  done < <(sudo docker images "${IMAGE_REPO}" --format '{{.Repository}}:{{.Tag}}' || true)

  for image in "${image_refs[@]}"; do
    if [[ "$image" == "$current_image" || "$image" == "$previous_image" ]]; then
      continue
    fi

    kept=$((kept + 1))
    if (( kept > keep )); then
      sudo docker rmi "$image" >/dev/null 2>&1 || true
    fi
  done
}

cleanup_base_tar() {
  shopt -s nullglob
  for tar_file in "${REMOTE_CACHE_DIR}"/runtime-base_*.tar; do
    if [[ "$(basename "$tar_file")" != "$BASE_TAR_NAME" ]]; then
      rm -f "$tar_file"
    fi
  done
  shopt -u nullglob
}

if [[ ! -f "${REMOTE_ENV_FILE}" ]]; then
  echo ".env not found: ${REMOTE_ENV_FILE}" >&2
  exit 1
fi

if [[ ! -f "${REMOTE_RELEASE_DIR}/${RELEASE_BUNDLE_NAME}" ]]; then
  echo "release bundle not found: ${REMOTE_RELEASE_DIR}/${RELEASE_BUNDLE_NAME}" >&2
  exit 1
fi

tar -xzf "${REMOTE_RELEASE_DIR}/${RELEASE_BUNDLE_NAME}" -C "${REMOTE_RELEASE_DIR}"
rm -f "${REMOTE_RELEASE_DIR}/${RELEASE_BUNDLE_NAME}"

if ! sudo docker image inspect "${RUNTIME_BASE_IMAGE}" >/dev/null 2>&1; then
  if [[ ! -f "${REMOTE_CACHE_DIR}/${BASE_TAR_NAME}" ]]; then
    echo "runtime base tar not found: ${REMOTE_CACHE_DIR}/${BASE_TAR_NAME}" >&2
    exit 1
  fi
  sudo docker load -i "${REMOTE_CACHE_DIR}/${BASE_TAR_NAME}"
fi

previous_image=""
if sudo docker ps -a --format '{{.Names}}' | grep -qx "${CONTAINER_NAME}"; then
  previous_image="$(sudo docker inspect --format '{{.Config.Image}}' "${CONTAINER_NAME}" 2>/dev/null || true)"
fi

build_cmd=(
  sudo docker build
  --pull=false
  --build-arg "RUNTIME_BASE_IMAGE=${RUNTIME_BASE_IMAGE}"
  -f "${REMOTE_RELEASE_DIR}/Dockerfile.release"
  -t "${IMAGE_FULL}"
)

if [[ "${AUTO_TAG}" == "true" ]]; then
  build_cmd+=(-t "${IMAGE_REPO}:latest")
fi

build_cmd+=("${REMOTE_RELEASE_DIR}")
"${build_cmd[@]}"

sudo install -d -m 0775 -o "${CONTAINER_UID}" -g "${CONTAINER_GID}" "${REMOTE_LOG_DIR}"
sudo chown -R "${CONTAINER_UID}:${CONTAINER_GID}" "${REMOTE_LOG_DIR}"

if ! sudo docker network inspect "${NETWORK}" >/dev/null 2>&1; then
  sudo docker network create "${NETWORK}" >/dev/null 2>&1
fi

if sudo docker ps -a --format '{{.Names}}' | grep -qx "${CONTAINER_NAME}"; then
  sudo docker stop "${CONTAINER_NAME}" >/dev/null 2>&1 || true
  sudo docker rm "${CONTAINER_NAME}" >/dev/null 2>&1 || true
fi

sudo docker run -d \
  --name "${CONTAINER_NAME}" \
  --restart unless-stopped \
  --env-file "${REMOTE_ENV_FILE}" \
  -p 29000:29000 \
  -v "${REMOTE_LOG_DIR}:${CONTAINER_LOG_DIR}" \
  --network "${NETWORK}" \
  "${IMAGE_FULL}" >/dev/null

if ! health_check "${HEALTHCHECK_URL}" "${HEALTHCHECK_RETRIES}" "${HEALTHCHECK_INTERVAL}"; then
  sudo docker logs --tail 100 "${CONTAINER_NAME}" || true
  sudo docker stop "${CONTAINER_NAME}" >/dev/null 2>&1 || true
  sudo docker rm "${CONTAINER_NAME}" >/dev/null 2>&1 || true

  if [[ -n "${previous_image}" ]]; then
    sudo docker run -d \
      --name "${CONTAINER_NAME}" \
      --restart unless-stopped \
      --env-file "${REMOTE_ENV_FILE}" \
      -p 29000:29000 \
      -v "${REMOTE_LOG_DIR}:${CONTAINER_LOG_DIR}" \
      --network "${NETWORK}" \
      "${previous_image}" >/dev/null
  fi

  echo "deployment failed health check and rollback attempted" >&2
  exit 1
fi

if [[ -n "${previous_image}" ]]; then
  printf '%s\n' "${previous_image}" > "${REMOTE_PREVIOUS_FILE}"
fi
printf '%s\n' "${IMAGE_FULL}" > "${REMOTE_CURRENT_FILE}"

cleanup_releases "${KEEP_RELEASES}"
cleanup_images "${KEEP_IMAGE_TAGS}" "${IMAGE_FULL}" "${previous_image}"
cleanup_base_tar
REMOTE_SCRIPT
}

prepare_release_bundle

if ! remote_has_runtime_base; then
  prepare_runtime_base_tar
fi

upload_artifacts
run_remote_release

echo "prepared and deployed ${IMAGE_FULL} to ${SSH_HOST} using remote build"
