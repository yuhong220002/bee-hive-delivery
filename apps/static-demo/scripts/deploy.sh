#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APP_NAME="static-demo"
OUT_DIR="${ROOT_DIR}/out"
TIMESTAMP="$(date +"%Y%m%d%H%M%S")"

SSH_HOST="${SSH_HOST:-xiaoyi}"
REMOTE_BASE="${REMOTE_BASE:-/opt/xiaoyi/fujian/static-demo}"
REMOTE_RELEASE="${REMOTE_BASE}/${TIMESTAMP}"
ARCHIVE="/tmp/${APP_NAME}-${TIMESTAMP}.zip"

cd "${ROOT_DIR}"
pnpm install
pnpm build

if [[ ! -d "${OUT_DIR}" ]]; then
  echo "Build output not found: ${OUT_DIR}" >&2
  exit 1
fi

rm -f "${ARCHIVE}"
(cd "${OUT_DIR}" && zip -qr "${ARCHIVE}" .)

ssh "${SSH_HOST}" "mkdir -p '${REMOTE_RELEASE}'"
scp "${ARCHIVE}" "${SSH_HOST}:/tmp/"
ssh "${SSH_HOST}" "unzip -q '/tmp/${APP_NAME}-${TIMESTAMP}.zip' -d '${REMOTE_RELEASE}'"
ssh "${SSH_HOST}" "ln -sfn '${REMOTE_RELEASE}' '${REMOTE_BASE}/current'"
ssh "${SSH_HOST}" "rm -f '/tmp/${APP_NAME}-${TIMESTAMP}.zip'"

rm -f "${ARCHIVE}"
echo "Deployed ${APP_NAME} to ${REMOTE_RELEASE}"
