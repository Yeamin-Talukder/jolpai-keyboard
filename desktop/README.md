# Jolpai for desktop

Jolpai's Bangla keyboard for computers, starting with **macOS**. It types Bangla in every app
as two keyboards in the input menu, **Jolpai Avro** and **Jolpai Bijoy-style**. Keep both and switch
with Control-Space or 🌐, or keep one (Keyboards page of the Jolpai window):

- **Avro phonetic**: type `ami banglay gan gai` and get আমি বাংলায় গান গাই. The word is shown
  underlined as you type, with dictionary choices in a list under it, ranked by Jolpai's own
  Bangla AI model reading the sentence. Your picks are remembered.
- **Bijoy-style**: the classic Bijoy key arrangement, typed the Bijoy way, producing Unicode text:
  ি ে ৈ before their letter and its conjunct (`d j g N` → ক্ষি), ো ৌ as ে + letter + া / ৗ,
  reph after its letter or the letter's vowel sign (`j m A` → কর্ম, `j m D A` → কর্মী), `g` to
  join letters and before a vowel sign for the full vowel (`g f` → আ), `v Z` → র‍্য. Caps Lock
  is ignored. The word is built in place, as in Bijoy, and typed when it ends (space,
  punctuation, an arrow, a click), so the reordering works in every app, browsers included.

Bangla only: the English and Banglish models of the Android keyboard are not included.
Nothing you type leaves the computer.

## How it is built

The desktop keyboards run **the same Kotlin engine as the Android keyboard**, compiled to native
code with Kotlin Multiplatform. Only a thin layer per operating system is separate.

```
engine-platform/     files, locks and clock for each platform (JVM for Android, native for desktop)
bangla-engine/       Avro rules, National and Bijoy composers         } shared with Android:
suggestion-engine/   dictionary, next words, Bangla AI model, history } sources stay in src/main
desktop/engine/      MacEngine: the small API the desktop apps call, and the learned-words file
desktop/macos/       the macOS input method (Swift, InputMethodKit)
```

The engine modules build for Android (the JVM) and for macOS (`macosArm64`, `macosX64`). Their
tests run on the JVM (`./gradlew test`, which runs each module's `jvmTest`).

## macOS

Requirements: macOS 12 or later; to build, Xcode's command line tools and the JDK used for the
Android build.

```bash
desktop/macos/build.sh
```

This builds `desktop/macos/build/Jolpai.app` (about 20 MB, one app for Apple silicon and Intel):
the engine as `JolpaiKit.framework` (Gradle task `:desktop-engine:macosFatFramework`), the Swift
input method, the Bangla data and the icons.

Check the built engine without installing anything:

```bash
desktop/macos/build/Jolpai.app/Contents/MacOS/Jolpai --selftest
```

### Installing

Double-click **Jolpai.app** wherever it is (Downloads, Desktop, Applications) and press
**Install**. It copies itself to `~/Library/Input Methods` (your account only, no password) and
turns itself on. When macOS hasn't found a new keyboard yet, the installer offers **Log Out
Now**; a one-time login task (`~/Library/LaunchAgents/com.yeamin.jolpai.finish-setup.plist`,
removed after it runs) turns Jolpai on and opens its welcome guide when you log back in.
Opening the app again later shows an **Update** button, to install a newer copy in its place.

From a checkout, the same steps:

```bash
desktop/macos/build.sh --install
```

Once installed, opening **Jolpai** (Spotlight, or its input menu → Open Jolpai…) shows its window:
a welcome guide, the typing settings (Avro or Bijoy-style, AI ranking, the list of choices, learning),
an Avro guide converted live by the engine, the Bijoy-style key chart, the font of the list, and About.

A copy downloaded from the internet is not signed by Apple, so the first time macOS may say it
can't check it: right-click Jolpai.app → **Open** → **Open** (or System Settings → Privacy &
Security → Open Anyway).

`Jolpai --snapshot <folder>` draws each page of the window to a PNG, to check the design.

### Typing

| Key | Avro |
|---|---|
| letters, digits, punctuation | build the word (`.` is ।, digits are Bangla digits) |
| Space | types the highlighted choice and a space |
| Return | types the highlighted choice |
| ↓ ↑ or Tab / ⇧Tab | pick another choice; a click on a choice types it |
| Esc | types the Roman letters as they are (English words, names) |
| Delete | removes the last letter of the word |

The input menu (অ for Avro, ক for Bijoy-style in the menu bar) switches between the two and opens the
Jolpai window; **Forget learned words…** is under Typing in the window. Learned words are kept in `~/Library/Application Support/Jolpai/learned.tsv`.

### Icons

`desktop/macos/Resources` holds the app icon and the menu bar icons, made from the Jolpai logo
(`website/images/logo.svg`) by:

```bash
swift desktop/macos/scripts/make-icons.swift website/images/logo.svg desktop/macos/Resources
```

### Sharing the app

```
desktop/macos/make-dmg.sh
```

builds the app and packs it into `desktop/macos/dist/Jolpai-<version>.dmg`, with Jolpai.app and a
short "How to install" note. People open the .dmg and double-click Jolpai.app to install. The app
is not signed with an Apple Developer ID, so the first time macOS blocks it: they open
System Settings → Privacy & Security and click **Open Anyway**. Signing with a Developer ID
(`SIGN_IDENTITY` in build.sh) and notarizing would remove that step.

## Windows and Linux

Planned: the same engine with a Text Services Framework layer on Windows and Fcitx5 / IBus on
Linux.
