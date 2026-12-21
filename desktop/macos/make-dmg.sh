#!/bin/bash
# Packs Jolpai for Mac into a disk image to share: desktop/macos/dist/Jolpai-<version>.dmg
#
#   desktop/macos/make-dmg.sh           build the app, then the .dmg
#   desktop/macos/make-dmg.sh --no-build  use the app already in build/
#
# The disk image holds Jolpai.app and a short "How to install" note. Opening Jolpai.app from it
# starts the installer, which puts Jolpai in ~/Library/Input Methods.
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
APP="$HERE/build/Jolpai.app"
VERSION="$(/usr/libexec/PlistBuddy -c 'Print CFBundleShortVersionString' "$HERE/Info.plist")"
DIST="$HERE/dist"
DMG="$DIST/Jolpai-$VERSION.dmg"

[ "${1:-}" = "--no-build" ] || "$HERE/build.sh"
[ -d "$APP" ] || { echo "No $APP: run build.sh first" >&2; exit 1; }

STAGE="$(mktemp -d)"
trap 'rm -rf "$STAGE"' EXIT
ditto "$APP" "$STAGE/Jolpai.app"
cat > "$STAGE/How to install.txt" <<NOTE
Jolpai for Mac $VERSION: Bangla keyboards (Avro and Bijoy-style)

1. Double-click Jolpai.app and click Install.
   If macOS says it can't check the app: open System Settings > Privacy & Security,
   scroll down and click "Open Anyway" next to Jolpai, then open it again.
2. When it asks, log out and log back in once. macOS only finds a new keyboard after that.
3. Jolpai opens its welcome guide. Pick Jolpai Avro or Jolpai Bijoy-style from the
   input menu in the menu bar, or switch with Control-Space.

You can eject this disk and delete it afterwards: Jolpai is installed for your account.
Source code and help: https://github.com/Yeamin-Talukder/jolpai-keyboard
NOTE

mkdir -p "$DIST"
rm -f "$DMG"
hdiutil create -quiet -volname "Jolpai $VERSION" -srcfolder "$STAGE" -fs HFS+ -format UDZO -ov "$DMG"
echo "Made $DMG ($(du -h "$DMG" | cut -f1 | tr -d ' '))"
