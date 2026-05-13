#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../apps/site" && pwd)"
APP_NAME="site"
BUILD_DIR="${ROOT_DIR}/dist"
TIMESTAMP="$(date +"%Y%m%d%H%M%S")"

SSH_HOST="${SSH_HOST:-xiaoyi}"
REMOTE_BASE="/opt/xiaoyi/gen2/official-site"
REMOTE_RELEASE="${REMOTE_BASE}/${TIMESTAMP}"
ARCHIVE="/tmp/${APP_NAME}-${TIMESTAMP}.zip"

cd "${ROOT_DIR}"

pnpm install
rm -rf "${BUILD_DIR}"
pnpm build

if [[ ! -d "${BUILD_DIR}" ]]; then
  echo "Build output not found: ${BUILD_DIR}" >&2
  exit 1
fi

if [[ ! -f "${BUILD_DIR}/index.html" ]]; then
  echo "Expected entry file missing: ${BUILD_DIR}/index.html" >&2
  exit 1
fi

rm -f "${ARCHIVE}"
(cd "${BUILD_DIR}" && zip -qr "${ARCHIVE}" .)

ssh "${SSH_HOST}" "mkdir -p '${REMOTE_RELEASE}'"
scp "${ARCHIVE}" "${SSH_HOST}:/tmp/"
ssh "${SSH_HOST}" "unzip -q '/tmp/${APP_NAME}-${TIMESTAMP}.zip' -d '${REMOTE_RELEASE}'"
ssh "${SSH_HOST}" "ln -sfn '${REMOTE_RELEASE}' '${REMOTE_BASE}/current'"
ssh "${SSH_HOST}" "rm -f '/tmp/${APP_NAME}-${TIMESTAMP}.zip'"

rm -f "${ARCHIVE}"

echo "Deployed ${APP_NAME} to ${REMOTE_RELEASE}"
echo "Current symlink: ${REMOTE_BASE}/current -> ${REMOTE_RELEASE}"
