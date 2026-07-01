#!/bin/zsh

set -euo pipefail

PORT="${1:-8081}"

pids=("${(@f)$(lsof -tiTCP:${PORT} -sTCP:LISTEN 2>/dev/null || true)}")

if [[ ${#pids[@]} -eq 0 || -z "${pids[1]:-}" ]]; then
  echo "No listening process found on port ${PORT}."
  exit 0
fi

echo "Stopping process(es) on port ${PORT}: ${pids[*]}"
kill "${pids[@]}"

for _ in {1..10}; do
  sleep 1
  remaining=("${(@f)$(lsof -tiTCP:${PORT} -sTCP:LISTEN 2>/dev/null || true)}")
  if [[ ${#remaining[@]} -eq 0 || -z "${remaining[1]:-}" ]]; then
    echo "Port ${PORT} is now free."
    exit 0
  fi
done

echo "Process still alive after SIGTERM. Sending SIGKILL: ${remaining[*]}"
kill -9 "${remaining[@]}"
sleep 1

if lsof -tiTCP:${PORT} -sTCP:LISTEN >/dev/null 2>&1; then
  echo "Failed to free port ${PORT}."
  exit 1
fi

echo "Port ${PORT} is now free."
