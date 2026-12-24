#!/bin/bash
# Installs the package from desktop/linux/dist in a fresh container, and types with it. Needs Docker.
#   desktop/linux/tests/run.sh ubuntu|fedora ibus|fcitx5
# Pictures go to desktop/linux/build/pictures.
set -euo pipefail
SYSTEM="$1" FRAMEWORK="$2"
HERE="$(cd "$(dirname "$0")" && pwd)"
LINUX="$(dirname "$HERE")"
case "$(uname -m)" in
    x86_64) DEB=amd64 RPM=x86_64 ;;
    *) DEB=arm64 RPM=aarch64 ;;
esac
case "$SYSTEM" in
    ubuntu) INSTALL="apt-get install -y -qq --no-install-recommends /linux/dist/*_$DEB.deb" ;;
    fedora) INSTALL="dnf install -y -q --setopt=install_weak_deps=False /linux/dist/*.$RPM.rpm" ;;
    *) echo "ubuntu or fedora, not $SYSTEM" >&2; exit 1 ;;
esac
PICTURES="$LINUX/build/pictures/$SYSTEM"
mkdir -p "$PICTURES"
docker build -q -t "jolpai-test-$SYSTEM" -f "$HERE/$SYSTEM.Dockerfile" "$HERE" > /dev/null
docker run --rm -v "$LINUX:/linux:ro" -v "$PICTURES:/pictures" "jolpai-test-$SYSTEM" bash -c \
    "($INSTALL) > /tmp/install.log 2>&1 || { cat /tmp/install.log; exit 1; }; /linux/tests/session.sh $FRAMEWORK /pictures"
