#!/usr/bin/env bash
set -euo pipefail

APP_OPTS=()

if [[ -n "${MICRONAUT_CONFIG_FILES:-}" ]]; then
  APP_OPTS+=("-Dmicronaut.config.files=${MICRONAUT_CONFIG_FILES}")
fi

exec /app/bin/xiaoyi-gen2-server "${APP_OPTS[@]}" "$@"
