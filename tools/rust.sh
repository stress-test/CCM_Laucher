#!/usr/bin/env bash
set -euo pipefail
abi=${1:-arm64-v8a}
case $abi in
 arm64-v8a) triple=aarch64-linux-android;;
 x86_64) triple=x86_64-linux-android;;
 *) exit 1;;
esac
bin="${ANDROID_NDK_HOME:?}/toolchains/llvm/prebuilt/linux-x86_64/bin"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$bin/aarch64-linux-android29-clang"
export CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER="$bin/x86_64-linux-android29-clang"
export RUSTFLAGS="-Clink-arg=-Wl,-z,max-page-size=16384"
(cd core && cargo build --release --locked --target "$triple")
mkdir -p app/build/generated/runtime/jniLibs/"$abi"
cp core/target/"$triple"/release/liblamine.so app/build/generated/runtime/jniLibs/"$abi"/
