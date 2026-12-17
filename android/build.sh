#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
bin="$ANDROID_HOME/ndk/27.1.12297006/toolchains/llvm/prebuilt/linux-x86_64/bin"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$bin/aarch64-linux-android30-clang"
export CC_aarch64_linux_android="$bin/aarch64-linux-android30-clang"
export CXX_aarch64_linux_android="$bin/aarch64-linux-android30-clang++"
export AR_aarch64_linux_android="$bin/llvm-ar"
export RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384"
export VSCODE_SRC=android
target=aarch64-linux-android

cargo fmt --check
cargo clippy --release --locked --target $target -- -D warnings
cargo build --release --locked --target $target

mkdir -p app/src/main/jniLibs/arm64-v8a
cp target/$target/release/librscode.so app/src/main/jniLibs/arm64-v8a/
manifest=$(cargo metadata --locked --format-version 1 | jq -r '.packages[]|select(.name=="gpui_android").manifest_path')
export GPUI_KOTLIN="$(dirname "$manifest")/android/src/main/kotlin"
gradle assembleDebug
