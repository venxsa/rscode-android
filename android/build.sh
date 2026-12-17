#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../native"
bin="$ANDROID_HOME/ndk/27.1.12297006/toolchains/llvm/prebuilt/linux-x86_64/bin"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$bin/aarch64-linux-android30-clang"
export CC_aarch64_linux_android="$bin/aarch64-linux-android30-clang"
export CXX_aarch64_linux_android="$bin/aarch64-linux-android30-clang++"
export AR_aarch64_linux_android="$bin/llvm-ar"
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/27.1.12297006"
cargo check --keep-going -p app --target aarch64-linux-android
