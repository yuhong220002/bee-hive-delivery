#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPLOY_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
LOCAL_ENV_FILE="${DEPLOY_DIR}/.env"

SSH_HOST="${SSH_HOST:-xiaoyi}"
REMOTE_ENV_FILE="${REMOTE_ENV_FILE:-/opt/xiaoyi/gen2/server/.env}"
REMOTE_BACKUP_DIR="/opt/xiaoyi/gen2/server/env-backups"

if [[ ! -f "${LOCAL_ENV_FILE}" ]]; then
  echo "Local .env not found: ${LOCAL_ENV_FILE}" >&2
  exit 1
fi

echo "Source: ${LOCAL_ENV_FILE}"
echo "Target: ${SSH_HOST}:${REMOTE_ENV_FILE}"
echo ""

# 备份远程 .env 文件
TIMESTAMP="$(date +"%Y%m%d%H%M%S")"
ssh "${SSH_HOST}" "mkdir -p '${REMOTE_BACKUP_DIR}'"
ssh "${SSH_HOST}" "if [[ -f '${REMOTE_ENV_FILE}' ]]; then cp '${REMOTE_ENV_FILE}' '${REMOTE_BACKUP_DIR}/.env.${TIMESTAMP}'; fi"

# 上传 .env 文件
scp "${LOCAL_ENV_FILE}" "${SSH_HOST}:${REMOTE_ENV_FILE}"

echo ""
echo "Synced .env to ${SSH_HOST}:${REMOTE_ENV_FILE}"
echo "Backup saved to ${REMOTE_BACKUP_DIR}/.env.${TIMESTAMP}"
