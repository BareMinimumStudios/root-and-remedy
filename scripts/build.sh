#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew "$@" build --console=plain
"${PYTHON:-python3}" scripts/verify_artifacts.py
