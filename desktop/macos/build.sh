#!/bin/bash
# Builds Jolpai for Mac: desktop/macos/build/Jolpai.app, one app for Apple silicon and Intel.
#
#   desktop/macos/build.sh            build the app
#   desktop/macos/build.sh --install  build, then copy it to ~/Library/Input Methods
#
# Needs Xcode's command line tools and the JDK the Android build uses. The app is signed for
# this Mac only ("ad-hoc"): others can still install it, after "Open Anyway" in Privacy & Security.
# make-dmg.sh packs the app into a .dmg to share.
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../.." && pwd)"
OUT="$HERE/build"
APP="$OUT/Jolpai.app"
MIN_MACOS="12.0"

echo "==> Engine (Kotlin/Native): JolpaiKit.framework"
(cd "$ROOT" && ./gradlew -q :desktop-engine:macosFatFramework)
FRAMEWORKS="$ROOT/desktop/engine/build/fat-framework/release"

echo "==> App (Swift)"
rm -rf "$APP" "$OUT"/Jolpai-*
mkdir -p "$APP/Contents/MacOS" "$APP/Contents/Resources"
for ARCH in arm64 x86_64; do
    swiftc -O -whole-module-optimization \
        -target "$ARCH-apple-macos$MIN_MACOS" \
        -module-name Jolpai \
        -F "$FRAMEWORKS" -framework JolpaiKit \
        -framework InputMethodKit -framework Carbon -lc++ \
        -Xlinker -dead_strip \
        "$HERE"/Sources/*.swift \
        -o "$OUT/Jolpai-$ARCH"
done
lipo -create "$OUT/Jolpai-arm64" "$OUT/Jolpai-x86_64" -output "$APP/Contents/MacOS/Jolpai"
rm "$OUT"/Jolpai-*
strip -x "$APP/Contents/MacOS/Jolpai"

echo "==> Resources"
cp "$HERE/Info.plist" "$APP/Contents/Info.plist"
printf 'APPL????' > "$APP/Contents/PkgInfo"
cp "$HERE"/Resources/AppIcon.icns "$HERE"/Resources/MenuIcon*.pdf "$APP/Contents/Resources/"
cp -R "$HERE/Resources/en.lproj" "$APP/Contents/Resources/"

# Bangla only: the Avro rules, the Bangla dictionary and lists, and the Bangla AI model (no
# English or Banglish data). With their licence notices.
DATA="$APP/Contents/Resources/engine"
mkdir -p "$DATA/avro" "$DATA/bn" "$DATA/lm"
cp "$ROOT"/bangla-engine/src/main/resources/avro/* "$DATA/avro/"
BN="$ROOT/suggestion-engine/src/main/resources/bn"
cp "$BN/bangla-words.txt" "$BN/bangla-frequency.tsv" "$BN/bangla-nextwords.tsv" "$BN/bangla-trigrams.tsv" \
   "$BN/avro-patterns.tsv" "$BN/common-suffix-patterns.txt" "$BN/riti-autocorrect.json" "$BN/riti-suffix.json" \
   "$BN"/NOTICE.txt "$BN"/LICENSE-* "$DATA/bn/"
LM="$ROOT/suggestion-engine/src/main/resources/lm"
cp "$LM/bn.nwp.bin" "$LM"/NOTICE* "$LM/CC-BY-SA-4.0.txt" "$DATA/lm/"
cp "$ROOT/LICENSE" "$ROOT/NOTICE" "$APP/Contents/Resources/"

echo "==> Signing (this Mac only)"
# Ad hoc ("-") by default. To sign with a certificate instead (for sharing the app), set it:
#   SIGN_IDENTITY="Apple Development: Your Name (TEAMID)" desktop/macos/build.sh --install
# (security find-identity -v -p codesigning lists yours.)
codesign --force --sign "${SIGN_IDENTITY:--}" --options runtime --timestamp=none "$APP"

# The build copy must not stand in for the installed keyboard: macOS only offers input methods
# from ~/Library/Input Methods, and picks one copy per app ID.
LSREGISTER=/System/Library/Frameworks/CoreServices.framework/Frameworks/LaunchServices.framework/Support/lsregister
"$LSREGISTER" -u "$APP" 2>/dev/null || true

echo "Built $APP ($(du -sh "$APP" | cut -f1))"

if [[ "${1:-}" == "--install" ]]; then
    # The same steps as double-clicking Jolpai.app and pressing Install.
    "$APP/Contents/MacOS/Jolpai" --install
    "$LSREGISTER" -u "$APP" 2>/dev/null || true
fi
