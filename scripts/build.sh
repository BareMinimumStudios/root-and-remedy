#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
target="${MINECRAFT_TARGET:-1.21.1}"
./gradlew "$@" "-PminecraftTarget=$target" build --console=plain
"${PYTHON:-python3}" scripts/verify_artifacts.py --minecraft "$target"
