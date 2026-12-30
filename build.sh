#!/usr/bin/env bash
# Run from a Linux x86_64 machine. All downloads and generated dependencies stay out of Git.
set -euo pipefail
cd "$(dirname "$0")"
abi=${1:-arm64-v8a}
variant=${2:-debug}
case "$abi" in arm64-v8a|x86_64) ;; *) echo "ABI must be arm64-v8a or x86_64" >&2; exit 2;; esac
case "$variant" in debug|release) ;; *) echo "Variant must be debug or release" >&2; exit 2;; esac
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME}}"
export ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/27.2.12479018}"
test -d "$ANDROID_NDK_HOME/toolchains/llvm" || { echo "NDK missing: $ANDROID_NDK_HOME" >&2; exit 1; }
(cd core && cargo test --locked)
python3 tools/engine.py
python3 tools/assets.py "$abi"
bash tools/rust.sh "$abi"
if [[ $variant == debug ]]; then bash qa/probe.sh; fi
"${GRADLE_BIN:-./gradlew}" --no-daemon --console=plain ":app:assemble${variant^}" -Pabi="$abi"
suffix=''
if [[ $variant == release ]]; then suffix='-unsigned'; fi
apk="app/build/outputs/apk/$variant/app-$variant$suffix.apk"
python3 qa/check_apk.py "$apk" "$abi" "$variant"
sha256sum "$apk" > "$apk.sha256"
