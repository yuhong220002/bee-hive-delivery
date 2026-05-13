#!/usr/bin/env bash
set -euo pipefail

REMOTE_HOST="${REMOTE_HOST:-xiaoyi}"
REMOTE_PORT="${REMOTE_PORT:-29001}"
LOCAL_PORT="${LOCAL_PORT:-29000}"

get_remote_listener_info() {
  ssh "${REMOTE_HOST}" "sudo -n ss -ltnp '( sport = :${REMOTE_PORT} )' 2>/dev/null || ss -ltnp '( sport = :${REMOTE_PORT} )' 2>/dev/null || true"
}

ensure_remote_port_available() {
  local listener_info
  listener_info="$(get_remote_listener_info)"

  if ! printf '%s\n' "${listener_info}" | grep -q 'LISTEN'; then
    return 0
  fi

  if printf '%s\n' "${listener_info}" | grep -q 'users:(("sshd",pid='; then
    local sshd_pids
    sshd_pids="$(printf '%s\n' "${listener_info}" | sed -n 's/.*users:(("sshd",pid=\([0-9]\+\).*/\1/p' | sort -u)"

    if [ -z "${sshd_pids}" ]; then
      echo "Remote port ${REMOTE_PORT} is occupied, but failed to extract sshd pid." >&2
      echo "Raw listener info:" >&2
      printf '%s\n' "${listener_info}" >&2
      return 1
    fi

    echo "Remote port ${REMOTE_PORT} is occupied by existing SSH reverse tunnel. Closing stale tunnel session(s): ${sshd_pids}"
    while IFS= read -r pid; do
      if [ -n "${pid}" ]; then
        ssh "${REMOTE_HOST}" "sudo -n kill '${pid}'"
      fi
    done <<< "${sshd_pids}"

    sleep 1
    listener_info="$(get_remote_listener_info)"
    if printf '%s\n' "${listener_info}" | grep -q 'LISTEN'; then
      echo "Remote port ${REMOTE_PORT} is still occupied after closing stale SSH tunnel." >&2
      echo "Current listener info:" >&2
      printf '%s\n' "${listener_info}" >&2
      return 1
    fi

    return 0
  fi

  echo "Remote port ${REMOTE_PORT} is occupied by non-SSH process. Refusing to kill automatically." >&2
  echo "Current listener info:" >&2
  printf '%s\n' "${listener_info}" >&2
  return 1
}

echo "Opening reverse tunnel: ${REMOTE_HOST}:${REMOTE_PORT} -> 127.0.0.1:${LOCAL_PORT}"
echo "Press Ctrl+C to stop."

ensure_remote_port_available

exec ssh \
  -N \
  -o ExitOnForwardFailure=yes \
  -o ServerAliveInterval=30 \
  -o ServerAliveCountMax=3 \
  -R "${REMOTE_PORT}:127.0.0.1:${LOCAL_PORT}" \
  "${REMOTE_HOST}"
