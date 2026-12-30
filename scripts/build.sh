#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
target="${MINECRAFT_TARGET:-1.21.1}"
python_bin="${PYTHON:-python3}"
# Git Bash may resolve python3 to a Windows Store alias.
if [[ -z "${PYTHON:-}" ]] && ! "$python_bin" -c 'import tomllib' 2>/dev/null; then
    python_bin=python
fi
"$python_bin" -c 'import tomllib' 2>/dev/null || { echo "Python 3.11+ is required." >&2; exit 1; }

args=()
verify=(scripts/verify_artifacts.py)
for option in "$@"; do
    case "$option" in
        -PminecraftTarget=*) target="${option#*=}" ;;
        -Pmod_version=*) verify+=("--version=${option#*=}"); args+=("$option") ;;
        *) args+=("$option") ;;
    esac
done
verify+=(--minecraft "$target")
"$python_bin" "${verify[@]}" --check
./gradlew "${args[@]}" "-PminecraftTarget=$target" check build --console=plain
"$python_bin" "${verify[@]}"
