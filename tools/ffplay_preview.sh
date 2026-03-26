#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
python3 bridge_to_ffmpeg.py --output "udp://127.0.0.1:10010?pkt_size=1316" &
BRIDGE_PID=$!
cleanup() {
  kill "$BRIDGE_PID" 2>/dev/null || true
}
trap cleanup EXIT INT TERM
ffplay -fflags nobuffer -flags low_delay -framedrop -sync ext "udp://127.0.0.1:10010?fifo_size=1000000"
