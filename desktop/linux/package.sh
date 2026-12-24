#!/bin/bash
# Compiles Jolpai for Linux and packs it: a .deb and an .rpm for this computer's processor, in
# desktop/linux/dist. The engine must be built already. Usually run by build.sh.
# Needs what desktop/linux/Dockerfile installs. Build on an old distribution (Ubuntu 22.04): the
# packages work there and on newer ones.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
BUILD="${JOLPAI_BUILD:-$HERE/build/$(uname -m)}"
mkdir -p "$HERE/dist"

pack() { # DEB or RPM, and where that kind of distribution keeps Fcitx5's add-ons
    cmake -S "$HERE" -B "$BUILD" -G Ninja -DCMAKE_INSTALL_PREFIX=/usr -DJOLPAI_FCITX5_DIR="$2" > /dev/null
    cmake --build "$BUILD"
    (cd "$BUILD" && cpack -G "$1" -B "$BUILD/packages" > "$BUILD/cpack.log" 2>&1) || { cat "$BUILD/cpack.log"; exit 1; }
}
rm -rf "$BUILD/packages"
if command -v dpkg-deb > /dev/null; then pack DEB "/usr/lib/$(uname -m)-linux-gnu/fcitx5"; fi
if command -v rpmbuild > /dev/null; then pack RPM /usr/lib64/fcitx5; fi
cp "$BUILD"/packages/*.deb "$BUILD"/packages/*.rpm "$HERE/dist/"
ls -lh "$HERE/dist"
