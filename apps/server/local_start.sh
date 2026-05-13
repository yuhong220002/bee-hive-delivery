#!/bin/bash

set -euo pipefail

DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
cd "$DIR"

if [ -f ".env" ]; then
  set -a
  source .env
  set +a
fi

export MICRONAUT_ENVIRONMENTS="${MICRONAUT_ENVIRONMENTS:-dev}"
export SERVER_LOG_DIR="${SERVER_LOG_DIR:-logs}"

mkdir -p "$SERVER_LOG_DIR"

echo "Starting server in foreground..."
echo "Application log file: $SERVER_LOG_DIR/server.log"

exec ./gradlew run
