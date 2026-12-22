#!/usr/bin/env bash
set -euo pipefail

# End-to-end test for drawing with the Sculpt tool. Every click is a real
# client packet. The server setup is the one the shape test uses.

SCULPT_E2E_TEST=draw-test.mjs exec "$(dirname "${BASH_SOURCE[0]}")/run-shape-e2e.sh"
