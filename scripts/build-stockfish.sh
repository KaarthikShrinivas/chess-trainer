#!/usr/bin/env bash
# Rebuilds the Stockfish binaries shipped in app/src/main/jniLibs (GPL v3: this is the
# "corresponding source" recipe). Requires git, make and the Android NDK.
#
#   ANDROID_NDK_HOME=/path/to/ndk/28.2.13676358 scripts/build-stockfish.sh
set -euo pipefail

STOCKFISH_TAG="sf_19"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="$(mktemp -d)"
TOOLCHAIN="${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME}/toolchains/llvm/prebuilt/$(uname -s | tr 'A-Z' 'a-z')-x86_64/bin"
export PATH="$TOOLCHAIN:$PATH"

git clone --quiet --depth 1 --branch "$STOCKFISH_TAG" https://github.com/official-stockfish/Stockfish.git "$WORK/Stockfish"
cd "$WORK/Stockfish/src"

build() { # $1 = Stockfish ARCH, $2 = Android ABI folder
  make clean >/dev/null
  # The network is shipped separately as an app asset, so it is not embedded in the binary.
  make -j"$(nproc)" all ARCH="$1" COMP=ndk EXTRACXXFLAGS=-DNNUE_EMBEDDING_OFF >/dev/null
  mkdir -p "$ROOT/app/src/main/jniLibs/$2"
  llvm-strip -o "$ROOT/app/src/main/jniLibs/$2/libstockfish.so" stockfish
  echo "Built $2"
}

build armv8 arm64-v8a
build x86-64-sse41-popcnt x86_64
rm -rf "$WORK"
