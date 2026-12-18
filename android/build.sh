#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
export ABI="${ABI:-arm64-v8a}"
case "$ABI" in
    arm64-v8a) target=aarch64-linux-android ;;
    x86_64) target=x86_64-linux-android ;;
esac
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/27.1.12297006"
bin="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
env=${target//-/_}
export "CARGO_TARGET_${env^^}_LINKER=$bin/${target}30-clang"
export "CC_$env=$bin/${target}30-clang"
export "CXX_$env=$bin/${target}30-clang++"
export "AR_$env=$bin/llvm-ar"
export RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384"
export CARGO_PROFILE_RELEASE_LTO=off CARGO_PROFILE_RELEASE_CODEGEN_UNITS=16 CARGO_PROFILE_RELEASE_STRIP=symbols

cd "$root/native"
manifest=crates/app/Cargo.toml
cp $manifest $manifest.orig
trap 'mv "$root/native/$manifest.orig" "$root/native/$manifest"' EXIT
sed -i '/^\[\[bin\]\]/,/^path/c\[lib]\nname = "rscode"\ncrate-type = ["cdylib"]\npath = "src/main.rs"' $manifest
if ! cargo build --release -p app --lib --target $target 2>"$root/build.log"; then
    grep -E 'ld.lld: error|undefined symbol|cannot find|unable to find|relocation' "$root/build.log" | cut -c1-240 | sort | uniq -c | sort -rn | head -60
    grep -E '^error' "$root/build.log" | head -5
    exit 1
fi

out="$root/android/app/src/main"
mkdir -p "$out/jniLibs/$ABI" "$out/assets"
cp target/$target/release/librscode.so "$out/jniLibs/$ABI/"
if "$bin/llvm-readelf" -d "$out/jniLibs/$ABI/librscode.so" | grep -q libc++_shared; then
    cp "$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/$target/libc++_shared.so" "$out/jniLibs/$ABI/"
fi

stage=$(mktemp -d)
jq -s '.[0] * .[1] + {version: "1.151.0"}' "$root/upstream/product.json" "$root/port/product.json" > "$stage/product.json"
cp "$root/upstream/package.json" "$stage/"
cp -r "$root/upstream/extensions" "$stage/"
(cd "$root/upstream" && find src/vs -type f ! -name '*.ts' -exec cp --parents {} "$stage" \;)
rm -f "$out/assets/app.zip"
(cd "$stage" && zip -qr "$out/assets/app.zip" .)

kotlin=$(cargo metadata --format-version 1 | jq -r '.packages[]|select(.name=="gpui_android").manifest_path')
export GPUI_KOTLIN="$(dirname "$kotlin")/android/src/main/kotlin"
cd "$root/android"
gradle assembleDebug
