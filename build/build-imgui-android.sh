#!/usr/bin/env bash
#
# Build libimgui-java64-arm64.so for Android arm64 from imgui-java v1.90.0.
#
# The generated JNI sources are included in this directory as
# imgui-jni-src-v1.90.0.tar.gz, so this works without Gradle or network access.
# If the tarball is removed, the script falls back to cloning imgui-java v1.90.0
# and generating the sources with its Gradle wrapper.
#
# Requirements: bash, curl, unzip, tar, JDK 17+ (only for the Gradle fallback),
#               about 2 GB free disk space and 2 GB RAM.
#
# Tested with Android NDK r27b, API 21, on Linux x86-64.

set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
WORK="${WORK:-$ROOT/work}"
NDK_VERSION="${NDK_VERSION:-r27b}"
NDK_ZIP="android-ndk-${NDK_VERSION}-linux.zip"
NDK_URL="https://dl.google.com/android/repository/${NDK_ZIP}"
NDK_DIR="$WORK/android-ndk-${NDK_VERSION}"
JNI_DIR="$WORK/jni"
SRC_DIR="$WORK/imgui-java"
OBJ_DIR="$WORK/obj"
OUT="$ROOT/libimgui-java64-arm64.so"

mkdir -p "$WORK"

# ---------------------------------------------------------------------------
# 1. JNI wrapper sources
# ---------------------------------------------------------------------------
if [ ! -f "$JNI_DIR/jni_jvm.cpp" ]; then
    if [ -f "$ROOT/imgui-jni-src-v1.90.0.tar.gz" ]; then
        echo "[jni] extracting bundled imgui-java v1.90.0 JNI sources"
        mkdir -p "$JNI_DIR"
        tar -xzf "$ROOT/imgui-jni-src-v1.90.0.tar.gz" -C "$JNI_DIR"
    else
        echo "[jni] no bundled sources; cloning imgui-java v1.90.0"
        if [ ! -d "$SRC_DIR/.git" ]; then
            GIT_CONFIG_GLOBAL=/dev/null GIT_CONFIG_SYSTEM=/dev/null \
                git clone --depth 1 --branch v1.90.0 \
                --recurse-submodules --shallow-submodules \
                https://github.com/SpaiR/imgui-java.git "$SRC_DIR"
        fi

        cd "$SRC_DIR"
        chmod +x gradlew
        echo "[jni] generating JNI wrappers (the native compile step may fail; that is fine)"
        ./gradlew imgui-binding:generateLibs -Denvs=linuxarm64 -Dlocal --console=plain || true

        if [ ! -f "$SRC_DIR/imgui-binding/build/jni/jni_jvm.cpp" ]; then
            echo "error: Gradle did not generate imgui-binding/build/jni." >&2
            echo "       Restore imgui-jni-src-v1.90.0.tar.gz or install a working JDK/Gradle." >&2
            exit 1
        fi

        mkdir -p "$JNI_DIR"
        cp -a "$SRC_DIR/imgui-binding/build/jni/." "$JNI_DIR/"
    fi
fi

# Android's jni.h has no JNI_VERSION_1_8 (it stops at 1.6). The value is only
# used in GetEnv() and 1.6 is supported by every Android JVM.
sed -i 's/JNI_VERSION_1_8/JNI_VERSION_1_6/' "$JNI_DIR/jni_jvm.cpp"

# ---------------------------------------------------------------------------
# 2. Android NDK
# ---------------------------------------------------------------------------
if [ ! -d "$NDK_DIR" ]; then
    echo "[ndk] downloading $NDK_ZIP (~635 MB)"
    curl -L --fail --retry 3 -o "$WORK/$NDK_ZIP" "$NDK_URL"
    unzip -q "$WORK/$NDK_ZIP" -d "$WORK"
fi

CXX="$NDK_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android21-clang++"
STRIP="$NDK_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip"
if [ ! -x "$CXX" ]; then
    echo "error: compiler not found: $CXX" >&2
    exit 1
fi

# ---------------------------------------------------------------------------
# 3. Compile (serially, to keep memory use predictable)
# ---------------------------------------------------------------------------
rm -rf "$OBJ_DIR"
mkdir -p "$OBJ_DIR"

cd "$JNI_DIR"
echo "[cc] compiling $(find . -maxdepth 1 -name '*.cpp' | wc -l) translation units"
for f in *.cpp; do
    echo "  $f"
    "$CXX" -c -fPIC -std=c++17 -O1 -g0 -fvisibility=hidden -I. "$f" \
        -o "$OBJ_DIR/${f%.cpp}.o"
done

# ---------------------------------------------------------------------------
# 4. Link and strip
# ---------------------------------------------------------------------------
echo "[link] $OUT"
"$CXX" -shared -fPIC -o "$OUT" "$OBJ_DIR"/*.o \
    -landroid -llog -static-libstdc++ \
    -Wl,--build-id=sha1 \
    -Wl,-z,max-page-size=16384

"$STRIP" --strip-unneeded "$OUT"

echo
echo "built: $OUT"
file "$OUT" || true
echo "sha256: $(sha256sum "$OUT" | awk '{print $1}')"
