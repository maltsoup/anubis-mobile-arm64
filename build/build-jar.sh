#!/usr/bin/env bash
#
# Apply the mobile ARM64 patch to an official Anubis Client 1.0 jar.
#
# This produces the Anubis-only jar. Run bundle-vexon-fix.py afterwards to
# create the combined Anubis + Vexon main jar.
#
# Usage:
#   ./build-jar.sh "/path/to/Anubis Client 1.0.jar"
#   ./build-jar.sh "/path/to/Anubis Client 1.0.jar" ./libimgui-java64-arm64.so
#   ./build-jar.sh "/path/to/Anubis Client 1.0.jar" ./libimgui-java64-arm64.so "out.jar"
#
# The original jar is not included. Expected SHA-256 of the 1.0 build:
#   e60968d360d57e8cfcd68bb127f6f56c7801ddebcff331827102596a209b15f1
#
# Requirements: bash, curl, JDK 17+, about 100 MB free disk space.

set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
ORIGINAL="${1:-}"
if [ -z "$ORIGINAL" ] || [ ! -f "$ORIGINAL" ]; then
    echo "usage: $0 \"/path/to/Anubis Client 1.0.jar\" [libimgui-java64-arm64.so] [output.jar]" >&2
    exit 2
fi

ARM64="${2:-$ROOT/libimgui-java64-arm64.so}"
OUT="${3:-$(dirname "$ROOT")/Anubis-1.0-Mobile-ARM64-AnubisOnly.jar}"

if [ ! -f "$ARM64" ]; then
    echo "error: ARM64 native not found: $ARM64" >&2
    echo "       run ./build-imgui-android.sh first." >&2
    exit 1
fi

WORK="$ROOT/.work-jar"
mkdir -p "$WORK"

ASM="$WORK/asm-9.7.1.jar"
ASM_TREE="$WORK/asm-tree-9.7.1.jar"
if [ ! -f "$ASM" ]; then
    curl -L --fail -o "$ASM" \
        https://repo1.maven.org/maven2/org/ow2/asm/asm/9.7.1/asm-9.7.1.jar
fi
if [ ! -f "$ASM_TREE" ]; then
    curl -L --fail -o "$ASM_TREE" \
        https://repo1.maven.org/maven2/org/ow2/asm/asm-tree/9.7.1/asm-tree-9.7.1.jar
fi

# PreLaunch bootstrap. It is compiled as Java 8 bytecode so it loads on every
# Java version the game supports; the stub interface avoids depending on the
# Fabric Loader jar at build time.
rm -rf "$WORK/classes"
mkdir -p "$WORK/classes"
javac --release 8 -d "$WORK/classes" \
    "$ROOT/PreLaunchEntrypoint.java" \
    "$ROOT/MobileNativeBootstrap.java"

# The patcher itself.
rm -rf "$WORK/patcher"
mkdir -p "$WORK/patcher"
javac -cp "$ASM:$ASM_TREE" -d "$WORK/patcher" "$ROOT/PatchAnubis.java"

java -cp "$WORK/patcher:$ASM:$ASM_TREE" PatchAnubis \
    "$ORIGINAL" "$OUT" "$ARM64" \
    "$WORK/classes/net/anubis/client/mobile/MobileNativeBootstrap.class"

echo
echo "wrote: $OUT"
echo "sha256: $(sha256sum "$OUT" | awk '{print $1}')"
