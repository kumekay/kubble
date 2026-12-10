#!/bin/bash
# Builds src/main/jniLibs/arm64-v8a/libgigaam.so from transcribe.cpp.
# Run it after you change the commit, CPU_ARCH or gigaam_jni.cpp, then commit the new library.
set -euo pipefail
cd "$(dirname "$0")"

source=${TRANSCRIBE_SOURCE:-$HOME/p/handy-computer/transcribe.cpp}
commit=fcdf11ce
sdk=$(sed -n 's/^sdk\.dir=//p' ../local.properties 2>/dev/null)
sdk=${sdk:-$HOME/Library/Android/sdk}
ndk=$sdk/ndk/28.2.13676358
cmake=$sdk/cmake/3.22.1/bin
# The library runs only on CPUs with these features. Keep it in sync with REQUIRED_CPU_FEATURES
# in GigaAmModel.kt.
cpu_arch=armv8.2-a+dotprod+fp16+i8mm

if [[ $(git -C "$source" rev-parse --short=8 HEAD) != "$commit" ]]; then
    echo "Check out commit $commit of https://github.com/handy-computer/transcribe.cpp in $source" >&2
    exit 1
fi

build=build/so
"$cmake/cmake" -S src/main/cpp -B "$build" -G Ninja -DCMAKE_MAKE_PROGRAM="$cmake/ninja" \
    -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 -DCMAKE_BUILD_TYPE=Release \
    -DTRANSCRIBE_SOURCE="$source" -DCPU_ARCH="$cpu_arch" >/dev/null
"$cmake/ninja" -C "$build" gigaam >/dev/null

mkdir -p src/main/jniLibs/arm64-v8a
"$ndk/toolchains/llvm/prebuilt/darwin-x86_64/bin/llvm-strip" --strip-unneeded \
    -o src/main/jniLibs/arm64-v8a/libgigaam.so "$build/libgigaam.so"
ls -l src/main/jniLibs/arm64-v8a/libgigaam.so
