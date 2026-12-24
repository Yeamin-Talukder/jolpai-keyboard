# Jolpai for desktop

Jolpai's Bangla keyboard for computers: **macOS**, **Windows** ([test release](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/tag/windows-v0.1.1)),
and **Linux** (not released yet). It types Bangla in every app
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
                     TypingSession: the typing rules of the Windows and Linux keyboards
desktop/macos/       the macOS input method (Swift, InputMethodKit)
desktop/windows/     the Windows input method (C++, Text Services Framework)
desktop/linux/       the Linux keyboards for IBus and Fcitx5, and the Jolpai window (C++, GTK 4)
```

The engine modules build for Android (the JVM), macOS (`macosArm64`, `macosX64`), Windows (`mingwX64`)
and Linux (`linuxX64`, `linuxArm64`). Their tests run on the JVM (`./gradlew test`, which runs each module's `jvmTest`).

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
| 1 to 9 | type the choice with that number in the list |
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

## Windows

For Windows 10 (version 1607 or later) and 11, 64-bit Intel and AMD computers.

```
desktop/windows/tip/        JolpaiTip.dll: the input method Windows loads into every app (64- and 32-bit)
desktop/windows/app/        Jolpai.exe: runs the engine once for all apps, and the Jolpai window
desktop/windows/common/     what the two share: identities and the pipe between them
desktop/windows/installer/  the installer (Inno Setup)
desktop/windows/tests/      types in real text boxes on Windows and checks what arrives
```

Windows loads an input method into every app, so `JolpaiTip.dll` is small: it sends each key to
`Jolpai.exe` over a named pipe that only the signed-in user's programs can open, and makes the
change to the text that comes back. The typing rules are in `TypingSession.kt`, tested with the
rest of the engine. If `Jolpai.exe` doesn't answer within 0.7 seconds, keys go to the app as they are.

The keys are the same as on the Mac (see [Typing](#typing)), laid out as on a US keyboard whatever
layout Windows has. In password boxes keys are typed as they are and never reach the engine.
Settings are in `HKEY_CURRENT_USER\Software\Jolpai`; learned words in `%LOCALAPPDATA%\Jolpai\learned.tsv`.

### Building

On Windows, with Visual Studio 2022 ("Desktop development with C++"), a JDK, and
[Inno Setup 6](https://jrsoftware.org/isinfo.php) for the installer:

```powershell
desktop\windows\build.ps1
```

This makes `desktop/windows/dist/Jolpai` and `dist/Jolpai-<version>-Setup.exe`. The version is in
`desktop/windows/CMakeLists.txt`. The engine alone (`JolpaiEngine.dll`) also builds on a Mac or Linux:
`./gradlew :desktop-engine:linkReleaseSharedMingwX64`.

`desktop\windows\test.ps1`, in an administrator PowerShell on a test computer, checks the engine,
registers Jolpai, types in a 64-bit and a 32-bit program, and removes it again;
`test-installer.ps1` does the same with the installer. The **Windows**
workflow on GitHub does all of this for each change and keeps the installer as an artifact.

### Not done yet

- The installer isn't signed, so Windows SmartScreen warns about it ("More info → Run anyway").
- Windows on ARM needs its own build of the input method; the installer doesn't offer itself there.
- An update replaces files that apps have open at the next restart.

## Linux

For Ubuntu 22.04, Debian 12, Fedora and newer systems, on Intel, AMD and ARM computers. Linux types
other languages through **IBus** (GNOME, so Ubuntu and Fedora) or **Fcitx5** (often used with KDE);
one package has Jolpai for both.

```
desktop/linux/core/      the engine, the settings and what typing does, shared by both keyboards
desktop/linux/ibus/      jolpai-ibus: the program IBus starts for Jolpai's keyboards
desktop/linux/fcitx5/    libjolpai.so: the add-on Fcitx5 loads
desktop/linux/app/       jolpai: the Jolpai window (GTK 4)
desktop/linux/data/      how IBus, Fcitx5 and the app menu find them, and the icons
desktop/linux/tests/     types in real text boxes and checks what arrives
```

The keys are the same as on the Mac (see [Typing](#typing)), laid out as on a US keyboard. Password boxes
get their keys as typed, and nothing is learned where an app asks for privacy (private browsing).
Settings are in `~/.config/jolpai/settings.conf`; learned words in `~/.local/share/jolpai/learned.tsv`.

### Building

On Linux or a Mac, with Docker and the JDK of the Android build:

```bash
desktop/linux/build.sh
```

This makes a `.deb` and an `.rpm` in `desktop/linux/dist` for this computer's processor; add `x86_64` or
`aarch64` for the other one. It compiles in Ubuntu 22.04 ([Dockerfile](linux/Dockerfile)), so the packages also
work on newer systems. The version is in `desktop/linux/CMakeLists.txt`.

### Installing

```bash
sudo apt install ./jolpai_0.1.0_amd64.deb
```

```bash
sudo dnf install ./jolpai-0.1.0-1.x86_64.rpm
```

Then open **Jolpai** from the app menu, press **Turn on**, and choose Jolpai from the keyboard menu
(Super + Space with IBus, Ctrl + Space with Fcitx5). If it isn't there yet, sign out and back in.

### Testing

`desktop/linux/tests/session.sh ibus` (or `fcitx5`) starts a small desktop on a virtual screen where Jolpai is
installed and types in it. The **Linux** workflow on GitHub does this on Ubuntu and Fedora for each change and
keeps the packages as artifacts.

### Not done yet

- Tested on X11 with GTK apps on a virtual screen; not yet in a full GNOME or KDE session, on Wayland,
  or in browsers and office apps.
- The packages aren't in any app store or repository, so they don't update by themselves.
