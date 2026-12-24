#!/bin/bash
# Builds Jolpai for Linux: a .deb and an .rpm in desktop/linux/dist.
#
#   desktop/linux/build.sh           for this computer's processor
#   desktop/linux/build.sh x86_64    for Intel and AMD computers
#   desktop/linux/build.sh aarch64   for ARM computers
#
# Works on Linux and on a Mac: needs Docker, and the JDK of the Android build for the engine.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../.." && pwd)"
ARCH="${1:-$(uname -m)}"
case "$ARCH" in
    x86_64 | amd64) TASK=linkReleaseSharedLinuxX64 PLATFORM=linux/amd64 ;;
    aarch64 | arm64) TASK=linkReleaseSharedLinuxArm64 PLATFORM=linux/arm64 ;;
    *) echo "Unknown processor: $ARCH (x86_64 or aarch64)" >&2; exit 1 ;;
esac

echo "==> Engine (Kotlin/Native): libJolpaiEngine.so"
(cd "$ROOT" && ./gradlew -q ":desktop-engine:$TASK")

echo "==> Keyboards, window and packages (C++)"
docker build -q --platform "$PLATFORM" -t "jolpai-linux-build:${PLATFORM#linux/}" "$HERE" > /dev/null
docker run --rm --platform "$PLATFORM" --user "$(id -u):$(id -g)" -e HOME=/tmp -e JOLPAI_BUILD=/tmp/build \
    -v "$ROOT:/src" "jolpai-linux-build:${PLATFORM#linux/}" /src/desktop/linux/package.sh
