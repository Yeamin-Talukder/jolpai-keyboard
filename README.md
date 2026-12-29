<div align="center">

<img src="docs/images/banner.png" alt="Jolpai Keyboard (জলপাই — এআই বাংলা কিবোর্ড): free, AI-powered, open-source keyboard with its own English, Bangla and Banglish AI models. Phone (Android): Avro, জাতীয়, প্রভাত, English and Banglish layouts. Computer (macOS, Windows and Linux): Avro and Bijoy-style. Modern UI, 195 themes, gestures, huge customization, no ads, private and secure" width="100%">

<p align="center">
<a href="README.md"><img src="https://img.shields.io/badge/Android-B5C94A?style=for-the-badge&logo=android&logoColor=18200b" alt="Android (this page)"></a>
<a href="docs/mac.md"><img src="https://img.shields.io/badge/Mac-30363d?style=for-the-badge&logo=apple&logoColor=white" alt="Mac"></a>
<a href="docs/windows.md"><img src="https://img.shields.io/badge/Windows-30363d?style=for-the-badge&logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZmlsbD0id2hpdGUiIGQ9Ik0wIDBoMTEuNHYxMS40SDB6TTEyLjYgMEgyNHYxMS40SDEyLjZ6TTAgMTIuNmgxMS40VjI0SDB6TTEyLjYgMTIuNkgyNFYyNEgxMi42eiIvPjwvc3ZnPg==" alt="Windows"></a>
<a href="docs/linux.md"><img src="https://img.shields.io/badge/Linux-30363d?style=for-the-badge&logo=linux&logoColor=white" alt="Linux"></a>
</p>

# Jolpai Keyboard (জলপাই কিবোর্ড): AI-Powered Bangla Keyboard for Android, Mac, Windows and Linux

**A free, open-source, AI-powered Bangla (Bengali) keyboard for Android with a clean, modern design: Avro phonetic typing,
the National (জাতীয়) and প্রভাত (Probhat) layouts, English QWERTY, its own on-device AI models for Bangla, Banglish and English,
an offline spelling and grammar check, offline English↔Bangla translation, voice typing, built-in GIFs, a clipboard manager
and 195 themes, with settings in English or বাংলা. No ads, no tracking, and nothing you type leaves your phone.**

> 🧠 **Jolpai combines its dictionary, on-device AI and the words you've typed before, then ranks them to suggest the best word.**

**Now also on macOS:** [Jolpai for Mac](#-jolpai-for-mac) types Bangla in every Mac app with Avro phonetic and a Bijoy-style layout,
using the same Bangla engine and AI model: a free **Bangla phonetic keyboard for Mac** (macOS 12+, Apple silicon M1 to M5 and Intel).

**New: a Windows test release.** [Jolpai for Windows](#-jolpai-for-windows) is a free **AI Bangla keyboard for PC**: the same two keyboards,
with suggestions that read your sentence, on Windows 10 and 11.

**New: a Linux test release.** [Jolpai for Linux](#-jolpai-for-linux) brings the same two keyboards to Ubuntu, Debian and Fedora, through IBus or Fcitx5.

[![Downloads](https://img.shields.io/github/downloads/Yeamin-Talukder/jolpai-keyboard/total?label=downloads&color=6E8A2C&logo=android&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases)
[![Views](https://hits.sh/github.com/Yeamin-Talukder/jolpai-keyboard.svg?label=views&color=6E8A2C)](https://hits.sh/github.com/Yeamin-Talukder/jolpai-keyboard/)
[![Stars](https://img.shields.io/github/stars/Yeamin-Talukder/jolpai-keyboard?style=flat&color=B5C94A&logo=github)](https://github.com/Yeamin-Talukder/jolpai-keyboard/stargazers)
[![Version](https://img.shields.io/badge/version-0.18.0-B5C94A)](docs/ROADMAP.md)
[![License: Apache-2.0](https://img.shields.io/github/license/Yeamin-Talukder/jolpai-keyboard?color=4E6120)](LICENSE)
<br>
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)](#requirements)
[![macOS 12+](https://img.shields.io/badge/macOS-12%2B%20·%20test%200.1.1-B5C94A?logo=apple&logoColor=white)](#-jolpai-for-mac)
[![Windows 10 and 11](https://img.shields.io/badge/Windows-10%20%2F%2011%20·%20test%200.1.1-B5C94A?logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZmlsbD0id2hpdGUiIGQ9Ik0wIDBoMTEuNHYxMS40SDB6TTEyLjYgMEgyNHYxMS40SDEyLjZ6TTAgMTIuNmgxMS40VjI0SDB6TTEyLjYgMTIuNkgyNFYyNEgxMi42eiIvPjwvc3ZnPg==)](#-jolpai-for-windows)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Tests](https://img.shields.io/badge/unit%20tests-650%2B-6E8A2C)](#testing)
[![Build](https://img.shields.io/github/actions/workflow/status/Yeamin-Talukder/jolpai-keyboard/ci.yml?branch=main&label=build&logo=githubactions&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/actions/workflows/ci.yml)
[![Last commit](https://img.shields.io/github/last-commit/Yeamin-Talukder/jolpai-keyboard?color=4E6120)](https://github.com/Yeamin-Talukder/jolpai-keyboard/commits/main)
[![Made in Bangladesh](https://img.shields.io/badge/Made%20in-Bangladesh-006A4E)](#)

**[🌐 Website](https://yeamin-talukder.github.io/jolpai-keyboard/)** · [What's new](#-whats-new-in-0160) · [Mac](#-jolpai-for-mac) · [Windows](#-jolpai-for-windows) · [Linux](#-jolpai-for-linux) · [Demo](#-see-it-in-action) · [Features](#-features) · [Screenshots](#-screenshots) · [Download](#-download--install) · [Architecture](#-architecture) · [Build](#-build-from-source) · [FAQ](#-faq) · [বাংলা](#-বাংলায়-জলপাই-কিবোর্ড)

### ⬇️ Download Jolpai 0.18.0 (ডাউনলোড)

[![Most Android phones: arm64-v8a, 33 MB](https://img.shields.io/badge/Most%20Android%20phones-arm64--v8a%20·%2033%20MB-6E8A2C?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/v0.18.0/jolpai-keyboard-0.18.0-arm64-v8a.apk)
[![Older or budget phones: armeabi-v7a, 32 MB](https://img.shields.io/badge/Older%20%2F%20budget%20phones-armeabi--v7a%20·%2032%20MB-4E6120?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/v0.18.0/jolpai-keyboard-0.18.0-armeabi-v7a.apk)
<br>
[![Chromebooks, emulators, Intel 64-bit: x86_64, 33 MB](https://img.shields.io/badge/Chromebook%20%2F%20emulator-x86__64%20·%2033%20MB-55701F?style=for-the-badge&logo=googlechrome&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/v0.18.0/jolpai-keyboard-0.18.0-x86_64.apk)
[![Old Intel 32-bit tablets: x86, 33 MB](https://img.shields.io/badge/Old%20Intel%2032--bit-x86%20·%2033%20MB-3B4F10?style=for-the-badge&logo=intel&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/v0.18.0/jolpai-keyboard-0.18.0-x86.apk)

**Not sure which one?** Almost every phone from 2017 onwards (Samsung, Xiaomi, Realme, vivo, OPPO, Pixel…) needs
**arm64-v8a**. If Android says *"App not installed"* or *"not compatible"*, use **armeabi-v7a** instead.
Android 8.0 or newer · free, no ads · [all versions](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases) · [checksums](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/v0.18.0/SHA256SUMS.txt) · [how to install](#-download--install)

### 💻 Jolpai for Mac 0.1.1

[![Jolpai for Mac: .dmg, 11 MB](https://img.shields.io/badge/Download%20for%20Mac-.dmg%20·%2011%20MB-B5C94A?style=for-the-badge&logo=apple&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/mac-v0.1.1/Jolpai-0.1.1.dmg)

macOS 12 or newer · Apple silicon (M1 to M5) and Intel · test release · [Mac page](https://yeamin-talukder.github.io/jolpai-keyboard/mac/) · [how to install](#-jolpai-for-mac)

### 🪟 Jolpai for Windows 0.1.1

[![Download for Windows: .exe, 10 MB](https://img.shields.io/badge/Download%20for%20Windows-.exe%20·%2010%20MB-B5C94A?style=for-the-badge&logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZmlsbD0id2hpdGUiIGQ9Ik0wIDBoMTEuNHYxMS40SDB6TTEyLjYgMEgyNHYxMS40SDEyLjZ6TTAgMTIuNmgxMS40VjI0SDB6TTEyLjYgMTIuNkgyNFYyNEgxMi42eiIvPjwvc3ZnPg==)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/windows-v0.1.1/Jolpai-0.1.1-Setup.exe)

Windows 10 or 11, 64-bit (Intel or AMD) · test release · [Windows page](https://yeamin-talukder.github.io/jolpai-keyboard/pc/) · [how to install](#-jolpai-for-windows)

### 🐧 Jolpai for Linux 0.1.0

[![Ubuntu, Debian: .deb · 8 MB](https://img.shields.io/badge/Ubuntu%2C%20Debian-.deb%20·%208%20MB-B5C94A?style=for-the-badge&logo=linux&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai_0.1.0_amd64.deb)
[![Fedora: .rpm · 8 MB](https://img.shields.io/badge/Fedora-.rpm%20·%208%20MB-B5C94A?style=for-the-badge&logo=linux&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai-0.1.0-1.x86_64.rpm)

Ubuntu 22.04, Debian 12, Fedora or newer · IBus and Fcitx5 · [ARM .deb](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai_0.1.0_arm64.deb) · [ARM .rpm](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai-0.1.0-1.aarch64.rpm) · test release · [Linux page](https://yeamin-talukder.github.io/jolpai-keyboard/linux/) · [how to install](#-jolpai-for-linux)

</div>

---

**Guides:** [All features](https://yeamin-talukder.github.io/jolpai-keyboard/features/) · [Bangla keyboard for Android](https://yeamin-talukder.github.io/jolpai-keyboard/bangla-keyboard/) · [Best Bangla keyboard for Android](https://yeamin-talukder.github.io/jolpai-keyboard/best-bangla-keyboard/) · [A modern Ridmik Keyboard alternative](https://yeamin-talukder.github.io/jolpai-keyboard/ridmik-keyboard-alternative/) · [Bangla keyboard for Mac](https://yeamin-talukder.github.io/jolpai-keyboard/mac/) · [Bangla keyboard for Windows PC](https://yeamin-talukder.github.io/jolpai-keyboard/pc/) · [Bangla keyboard for Linux](https://yeamin-talukder.github.io/jolpai-keyboard/linux/) · [Website](https://yeamin-talukder.github.io/jolpai-keyboard/)
· Learn touch typing: [Jolpai Typing](https://yeamin-talukder.github.io/jolpai-typing/) (Bijoy lessons, Bangla typing test, English practice)

### Where Jolpai runs

| Platform | Status | Keyboards | On-device AI | Get it |
|---|---|---|---|---|
| 🤖 **Android** 8.0+ | ✅ Available (0.18.0) | Avro, National (জাতীয়), প্রভাত, English, Banglish | বাংলা, Banglish, English | [APK](#-download--install) |
| 🍎 **macOS** 12+ | 🆕 Test release (0.1.1) | Avro, Bijoy-style | বাংলা | [.dmg](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/mac-v0.1.1/Jolpai-0.1.1.dmg) |
| 🪟 **Windows** 10 / 11 (PC, laptop) | 🆕 Test release (0.1.1) | Avro, Bijoy-style | বাংলা | [.exe](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/windows-v0.1.1/Jolpai-0.1.1-Setup.exe) |
| 🐧 **Linux** (Ubuntu, Debian, Fedora) | 🆕 Test release (0.1.0) | Avro, Bijoy-style | বাংলা | [.deb](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai_0.1.0_amd64.deb) · [.rpm](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai-0.1.0-1.x86_64.rpm) · [ARM](#-jolpai-for-linux) |

## What is Jolpai Keyboard?

**Jolpai Keyboard** (Bangla: **জলপাই কিবোর্ড**, "olive keyboard") is an open-source, AI-powered Bangla keyboard
app (IME) for Android, built for people who write in **Bangla (Bengali) and English**. You can type Bangla **phonetically
with Avro** (`ami` → আমি), use the fixed **National (জাতীয়)** or **প্রভাত (Probhat)** layout, write **Banglish** (`valo achi`) on the English
keyboard, or switch to **English QWERTY**, with on-device AI predictions for Bangla, Banglish and English,
all in one keyboard that works in every app: WhatsApp, Messenger, Facebook, Gmail, Chrome and more.

On computers, **[Jolpai for Mac](#-jolpai-for-mac)**, **[Jolpai for Windows](#-jolpai-for-windows)** and **[Jolpai for Linux](#-jolpai-for-linux)** (test releases) bring
the same Avro phonetic engine and Bangla AI, plus a Bijoy-style layout in Unicode.

It aims for Gboard-level speed and features while keeping your data on your device:
**no account, no ads, no analytics, and no cloud.** Suggestions, learning, clipboard history and even
English↔Bangla translation run **offline**.

> **Also known as:** Jolpai Bangla Keyboard · Jalpai Keyboard · জলপাই বাংলা কিবোর্ড · Jolpai Avro Keyboard · Jolpai for Mac · Jolpai for Windows · Jolpai for PC · Jolpai for Linux
> (package `com.yeamin.jolpai`; the project was first called *Lipi Keyboard*, package `com.yeamin.lipi` up to v0.8.0).

## 💻 Jolpai for Mac

**Jolpai for Mac** is a free Bangla (Bengali) keyboard and input method for macOS: Avro phonetic and Bijoy-style typing on MacBook, iMac and Mac mini. It adds two keyboards to the input menu in the menu bar
and types Unicode Bangla in every app: Notes, Pages, Word, browsers, chat apps and the rest.

- **Jolpai Avro:** phonetic typing (`ami banglay likhi` → আমি বাংলায় লিখি). The word is underlined as you type, with
  dictionary choices in a list under it, ranked by **Jolpai's own Bangla AI model** reading the sentence. Space types the first
  choice, the arrow keys or a number pick another, Esc keeps what you typed in English. Your picks are remembered.
- **Jolpai Bijoy-style:** the classic Bijoy key arrangement, typed the Bijoy way (ি ে ৈ before their letter, reph after it, `g`
  to join letters), producing Unicode text. Not affiliated with Bijoy or Ananda Computers.
- **AI that reads your sentence:** `pore` gives পড়ে after সে বই and পরে after এক ঘণ্টা. [See how it works](#same-letters-the-right-word).
- **M1 to M5, and Intel:** one app that runs natively on each, tested on M1 and M5 Macs.
- **Both at once:** keep both keyboards and switch with Control-Space or 🌐.
- **Private and offline:** no account, no analytics, no network. Learned words stay on your Mac.

**Install** (about two minutes, no password, no Terminal):
1. [Download `Jolpai-0.1.1.dmg`](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/mac-v0.1.1/Jolpai-0.1.1.dmg), open it and double-click **Jolpai.app** inside (no need to drag it to Applications).
2. Jolpai isn't signed with a paid Apple Developer ID, so the first time macOS says it can't check the app: open
   **System Settings → Privacy & Security**, click **Open Anyway**, then open Jolpai again.
3. Click **Install**. Jolpai copies itself into your account's input methods and turns on both keyboards.
4. **Log out and back in, once** (the installer has a Log Out button): macOS only finds a new keyboard after a logout.
   If one is still missing: **System Settings → Keyboard → Text Input → Edit… → + → Bangla → Jolpai Avro** or **Jolpai Bijoy-style**.
5. Pick Jolpai from the input menu in the menu bar (অ for Avro, ক for Bijoy-style) and type in any app.

It runs the **same Kotlin engine as the Android keyboard**, compiled to native code with Kotlin Multiplatform, with a thin
Swift layer (InputMethodKit) for macOS. Build it yourself and read how it works in [desktop/README.md](desktop/README.md).
Full guide, FAQ and uninstall steps: **[Jolpai for Mac README](docs/mac.md)** · [Mac website](https://yeamin-talukder.github.io/jolpai-keyboard/mac/).

## 🪟 Jolpai for Windows

**Jolpai for Windows** is a free Bangla (Bengali) keyboard for Windows 10 and 11 PCs and laptops. It adds two keyboards to the
Windows keyboard list (**Windows + Space**), and both type standard Unicode Bangla.

<p align="center"><img src="website/images/windows-preview.png" alt="Jolpai for Windows, an AI Bangla keyboard for PC. Type pore: after সে বই the AI picks পড়ে, and after এক ঘণ্টা it picks পরে. Windows 10 and 11, Avro phonetic, Bijoy-style, offline, free" width="760"></p>

- **Jolpai Avro:** phonetic typing (`ami banglay likhi` → আমি বাংলায় লিখি), with dictionary choices in a list under the word, ranked by
  **Jolpai's own Bangla AI model**. Space types the highlighted choice, 1 to 9 type the one with that number, ↑ ↓ or Tab move to another, Esc keeps the English letters.
- **AI that reads your sentence:** many Bangla words are typed with the same letters, so the Bangla AI model reads the words before and puts
  the right one first. It runs on your PC, with no internet. [See how it works](#same-letters-the-right-word).
- **Jolpai Bijoy-style:** the classic Bijoy key arrangement and typing order, in Unicode. Not affiliated with Bijoy or Ananda Computers.
- **Switch with Windows + Space:** it is a real Windows input method, in the same list as your English keyboard. Look for অ or ক in the taskbar.
- **Learns your words:** a word you pick is already highlighted next time. Turn learning, the AI or the list off in the Jolpai window.
- **Private and offline:** no account, no analytics, no ads. Learned words stay on your PC, and keys typed in password boxes never reach Jolpai's engine.

**New in 0.1.1:** number keys. Press **1** to **9** to type the word with that number in the Avro list.

| Settings | Bijoy-style key chart |
|:---:|:---:|
| <img src="website/images/windows-keyboards.png" alt="The Jolpai window on Windows, Keyboards page: Jolpai Avro and Jolpai Bijoy-style, with switches for AI ranking, the list of choices and learning" width="420"> | <img src="website/images/windows-bijoy.png" alt="The Bijoy-style key chart in the Jolpai window on Windows" width="420"> |

**Needs:** Windows 10 (version 1607 or later) or Windows 11, 64-bit, Intel or AMD. The installer is 10 MB, about 20 MB installed.

**Install:**
1. [Download `Jolpai-0.1.1-Setup.exe`](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/windows-v0.1.1/Jolpai-0.1.1-Setup.exe) and open it. It isn't signed yet, so Windows may show
   *"Windows protected your PC"*: click **More info**, then **Run anyway**.
2. Allow it to make changes (it needs administrator permission) and follow the steps.
3. Press **Windows + Space** and pick **Jolpai Avro** (অ) or **Jolpai Bijoy-style** (ক). If an app that was already open doesn't type
   Bangla, close it and open it again.

> **This is an early test release.** So far it has only been checked automatically, in basic text boxes on Windows Server 2025. If something
> goes wrong in Word, a browser or a chat app, please [open an issue](https://github.com/Yeamin-Talukder/jolpai-keyboard/issues/new). Windows on ARM isn't supported yet.

Full guide, FAQ and uninstall steps: **[Jolpai for Windows README](docs/windows.md)** · [Windows website](https://yeamin-talukder.github.io/jolpai-keyboard/pc/).

## 🐧 Jolpai for Linux

**Jolpai for Linux** is a free Bangla (Bengali) keyboard for Ubuntu, Debian, Fedora and systems based on them. It works through
**IBus** (GNOME, so Ubuntu and Fedora) and **Fcitx5** (often used with KDE); one package has both.

- **Jolpai Avro:** phonetic typing (`ami banglay likhi` → আমি বাংলায় লিখি), with choices ranked by **Jolpai's own Bangla AI model**
  reading your sentence. Space types the highlighted choice, 1 to 9 type the one with that number, ↑ ↓ move to another, Esc keeps the English letters.
- **Jolpai Bijoy-style:** the classic Bijoy key arrangement and typing order, in Unicode. Not affiliated with Bijoy or Ananda Computers.
- **Private and offline:** no account, no analytics, no ads. Learned words stay on your computer.

| Settings | Bijoy-style key chart |
|:---:|:---:|
| <img src="website/images/linux-keyboards.png" alt="The Jolpai window on Linux: both keyboards, with switches for AI ranking, the list of choices and learning" width="420"> | <img src="website/images/linux-bijoy.png" alt="The Bijoy-style key chart in the Jolpai window on Linux" width="420"> |

**Needs:** Ubuntu 22.04, Debian 12, Fedora or newer, 64-bit Intel, AMD or ARM.

**Install:**
1. Download the package for your system: [.deb for Ubuntu and Debian](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai_0.1.0_amd64.deb) or [.rpm for Fedora](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai-0.1.0-1.x86_64.rpm). For ARM computers: [ARM .deb](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai_0.1.0_arm64.deb) · [ARM .rpm](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai-0.1.0-1.aarch64.rpm).
2. In a terminal, in the folder you downloaded it to, run `sudo apt install ./jolpai_0.1.0_amd64.deb`, or on Fedora
   `sudo dnf install ./jolpai-0.1.0-1.x86_64.rpm`.
3. Open **Jolpai** from the app menu and press **Turn on**. If it isn't in your keyboard menu yet, sign out and back in.
4. Press **Super + Space** (IBus) or **Ctrl + Space** (Fcitx5) and pick **Jolpai Avro** or **Jolpai Bijoy-style**.

> **This is an early test release.** So far it has only been checked automatically, in basic text boxes on Ubuntu 24.04 and Fedora 43. It
> hasn't been tried on a full desktop, on Wayland, or in browsers and office apps. If something goes wrong, please
> [open an issue](https://github.com/Yeamin-Talukder/jolpai-keyboard/issues/new).

Full guide, FAQ and uninstall steps: **[Jolpai for Linux README](docs/linux.md)** · [Linux website](https://yeamin-talukder.github.io/jolpai-keyboard/linux/).

## 🆕 What's new in 0.16.0

- 🪟 **52 glass themes** (195 in all): iOS 26 glass, Liquid glass, Crystal glass, 21 Classic glass and 4 Chameleon glass, clear at the top and solid at the bottom, with readable text checked over any app. Custom themes get *Glass keys* and *Frosted blur*.
- 🌐 **Language gestures:** swipe the language button for the next or previous layout, hold and slide to pick one, double-tap to jump back.
- 🎓 **Learn gestures:** a card on the home page with animated lessons and a practice pad.
- 😊 **More emoji:** up to three next to the words, and Bangla and Banglish words (*valobashi*, শুভ জন্মদিন) get emoji too.
- 🔎 Suggestions now work in Instagram and Facebook Lite search; each AI model can be switched on or off; the download is about 10 MB smaller.

## What was new in 0.15.0

- 🧠 **Jolpai's own on-device AI models for Bangla and Banglish:** a Bangla next-word model (next word in the top 3: 7.7% → 22.7%) that also helps Avro pick the right word (57.5% → 61.5%), and **Banglish on the English keyboard**: *valob → valobashi* in your own spelling, Banglish words no longer autocorrected into English, plus a Banglish next-word model. All offline, on your phone.
- 🌐 **The app speaks Bangla:** tap **বাংলা** at the top of the home page (English | বাংলা) and every settings page switches at once.
- 🏠 **Simpler settings:** big tiles for what you change most, shorter descriptions, quick choice chips, and a **Themes** grid with the filters pinned on top. A floating **Try keyboard** button on every page.
- 🎞️ **GIFs built in, no key needed** (powered by KLIPY): trending, quick topics (Haha, Love, Eid Mubarak …), your recent GIFs, moving previews.
- 😊 **New emoji panel:** Emoji · GIF · Stickers · Kaomoji always in the bottom bar, one scrolling emoji list, and search with live results above the keys.
- 🔢 Number and phone boxes open the number pad in more apps.

[0.15.0 release notes](docs/release-notes/v0.15.0.md)

### In 0.14.1

- 🔢 **A number pad in any text box** (asked for by a Jolpai user): tap **123** in the top bar, or hold **?123**, to type numbers on a big calculator-style pad in chats, notes, search or forms; tap it again or **ABC** for the letters. Hold a digit for its Bangla form. Also a gesture action, and it stays in password fields for PINs.
- ✏️ The **text editing tools** have a clearer layout: a cursor pad around a big **Select** button, and a clipboard column where **Paste** shows a peek of what it will paste.

[0.14.1 release notes](docs/release-notes/v0.14.1.md)

### In 0.14.0

A big one: Jolpai now feels like the keyboard you already know, with a smarter spelling check, Chameleon themes and your own fonts. Update from About → **Update**; your words and settings stay.

**Switching from Ridmik or Gboard gets easy**
- 👋 **A friendly first start**: a short welcome, in Bangla and English, asks which keyboard you used before, your style and Bangla layouts, and helps you turn Jolpai on. Change your answers any time in **Typing → Quick setup** ("Set up like my old keyboard": Ridmik or Gboard).
- 🎛️ **Three keyboard styles**:
  - **Classic** (like Ridmik): slide the space bar (`◂ English ▸`) to change language, symbol hints on the letters (hold `a` for @), emoji and clipboard open in place of the keys.
  - **Simple** (like Gboard): translate, clipboard and voice in the top bar, and the comma before the emoji key.
  - **Modern** (Jolpai's own): every tool in the top bar; emoji and clipboard open above the keys, so the keys stay put.
- ⌨️ **জাতীয় types exactly like Ridmik**: every key types what is on it. Checked key by key against Ridmik on a phone, 34 tricky cases (ক্ষ, জ্ঞ, reph, কো typed two ways, a vowel sign before its letter …), all the same. If you liked Jolpai tidying vowel signs for you, turn on **Typing & gestures → Fix vowel signs automatically**.
- 😊 **One tap opens, one tap closes** emoji and the clipboard, from the 😊 key, the top bar or a gesture.

**A smarter spelling check**
- Bangla written in English letters (`kemon acho? ami valo achi`) is left alone instead of being "corrected" to English (kemon → lemon), in Check and in autocorrect.
- জাতীয় words typed key by key are understood: ো typed as ে + া, or a vowel sign typed before its letter the Bijoy way (ি then ক).
- The জাতীয় suggestion strip now offers spelling fixes too (পরিক্ষা → পরীক্ষা, মুহুর্ত → মুহূর্ত).
- Catches more English mix-ups with the on-device AI: to/too, by/buy, here/hear, no/know, were/where.
- Opens quickly even on long messages: the words near the cursor are checked first.

**Themes and fonts**
- 🎨 **195 themes**, grouped by kind with filter chips (Basics, Chameleon, Dark, Light, Ambient, Dynamic, iPhone, Glass):
  - **Glass** themes (new): iOS 26 glass, Liquid glass, Crystal glass, 21 Classic glass and 4 Chameleon glass, clear at the top and solid at the bottom, with text readability checked over any app.
  - **Cool dark** and **ambient** themes: soft glows and spotlights behind see-through keys.
  - **Chameleon** themes take the colour of the app you're typing in (green in a green app, blue in a blue one), read from the app's icon on your phone. Nothing is saved or sent.
  - **Dynamic** themes: colours that follow the time of day, glows that drift slowly, gentle key-press effects (a soft ink wash, a backlight, the letter floating up, sparkles …) and **bouncy keys** that squish like rubber or jelly.
  - Customise any of them and your copy keeps changing by itself.
- 🔤 **30 key fonts, or your own**: Bangla (Kalpurush, Baloo Da 2, Noto Serif Bengali …), stylish Bangla (Galada, Alkatra …), English and stylish English (Poppins, Dancing Script, Lobster …), a different font for Bangla and English if you like, or any font file from your phone. Key fonts now have their own page under **Look & feel**.
- ◌ **No dotted circle** on vowel-sign keys (ি া ে) in any font.
- **Translate and Check stay readable** on every theme, including glass and glow ones.

**Also**
- ↩️ **Undo and Redo that work in every app**: swipe the top bar left or right; a pill fills to show the action is ready, and you can slide back to cancel.
- 🐞 **Report a bug** from the home screen (or About → Report a problem): write what happened, then send it by email, as a GitHub issue, or through any app, filled in with your phone and app details; the developer's Facebook, Instagram, LinkedIn and website are there too. You see exactly what is included and can leave it out; never your typing, words or clipboard. Only GitHub needs an account.

Earlier, in 0.13.1–0.13.3: the keyboard chooser and settings buttons work on vivo and similar phones, no empty band under the keyboard on Android 14 and older phones, and landscape fixes. In 0.13.0: a **new logo** (an olive as the lit key and a leaf) and a **launch animation** on Android 12+. In 0.12.0: **hold Enter for emoji**, **hold Enter and slide to select**, trackpad ticks on every cursor step, and emoji/clipboard above the keyboard or in place of the keys. In 0.11.0: **on-device AI for English** (next word from your sentence, smarter autocorrect, emoji by meaning), **Bangla next words** from the first word, learned phrases, the **প্রভাত** layout and clean vowel-sign keys. In 0.10.x: update right inside the app (About → **Update**, checked before it installs). In 0.9.0: the new app ID **`com.yeamin.jolpai`** (coming from 0.7.0 or 0.8.0, [move your data once](#-download--install)).

[Full release notes](docs/release-notes/v0.14.0.md) · [All releases](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases)

## ✨ Features

### ⌨️ Bangla and English typing
| | |
|---|---|
| **Avro Phonetic (অভ্র)** | Type how a word sounds in English letters: `ami banglay likhi` → আমি বাংলায় লিখি. Dictionary candidates, remembers your picks, reph with `rr` (`korrm` → কর্ম). Checked against a 413-case Avro test corpus. |
| **National (জাতীয়) layout** | The Bangladesh national standard layout, arranged like Ridmik Keyboard. Hold a key for the letter in its corner (ু → উ, ত → ৎ); reph is Shift + ্. |
| **Probhat (প্রভাত) layout** | The fixed Bangla layout used on Linux computers, laid out 12 · 9 · 9 as on popular Bangla phone keyboards. The corner shows the shifted letter; hold for it, or for ঞ ৎ ্র র্. Turn it on in Languages & layouts. |
| **English QWERTY** | Autocorrect with undo on Backspace, word completion, accents on long-press. |
| **Banglish** | Bangla in English letters on the English keyboard: `valob` → *valobashi*, in the spelling you use (`valo` or `bhalo`). 16,663 Banglish spellings, matched by sound; Banglish words are never autocorrected into English. |
| **One-tap switching** | Switch English ↔ বাংলা (অভ্র) ↔ বাংলা (জাতীয়) ↔ বাংলা (প্রভাত) from the top bar; choose which layouts are on. |
| **Bangla digits & punctuation** | Hold a digit for ০–৯; two spaces type `।` in Bangla and `. ` in English. |

### 🧠 Smart suggestions (on-device)
**Dictionary + AI + you.** Jolpai combines its dictionary, on-device AI and the words you've typed before, then ranks them to suggest the best word. **The more you type, the better it fits you:** Jolpai learns your words, your phrases and your Avro picks. [See it work](https://yeamin-talukder.github.io/jolpai-keyboard/#suggestions).

| **159,000+** | **3** | **Nearly 3×** | **0** |
|:---:|:---:|:---:|:---:|
| Bangla words in the dictionary | on-device AI models: বাংলা, Banglish and English | better Bangla next-word suggestions with AI | servers needed for suggestions |

<sub>The right Bangla word is among the top 3 suggestions 22.7% of the time, up from 7.7% with word lists alone, on held-out chat text.</sub>

#### Same letters, the right word

Many Bangla words are typed with the same letters in Avro. Jolpai reads your sentence to choose between them, on Android, Mac, Windows and Linux:

| You type | After | Jolpai puts first | Without the AI |
|---|---|---|---|
| `pore` | সে বই | **পড়ে** (reads a book) | পরে |
| `pore` | এক ঘণ্টা | **পরে** (an hour later) | পরে |
| `sari` | লাল | **শাড়ি** (a red sari) | সারি |
| `sari` | লম্বা | **সারি** (a long line) | সারি |
| `bon` | আমার ছোট | **বোন** (my little sister) | বোন |
| `bon` | সুন্দর | **বন** (a beautiful forest) | বোন |

1. **Dictionary:** finds the real words that match the letters you typed.
2. **On-device AI:** reads the words before it and moves the best fit to the top.
3. **Your typing:** a word you pick is already highlighted next time, so it fits you better the more you type.

<sub>These are the engine's real choices. On 9,579 test words, Avro's first choice was the right one 61.5% of the time with the AI, up from 57.5% without it.</sub>

- Word completion and autocorrect for **English and Bangla**. English autocorrect understands phone slips (a neighbouring key, swapped letters) and spelling-by-sound mistakes (doubled letters, vowels, c/k/s), and only corrects when one fix is clearly best; otherwise it offers the choices.
- **Next-word prediction** from small **on-device neural models** that read your whole sentence, in **English, Bangla and Banglish**, mixed with what you usually type next. They also rank completions and autocorrect by the sentence: "i want to takl" → talk.
- **Jolpai's own Bangla model** (5.9 MB), trained for Jolpai on **tens of millions of words** of everyday Bangla (chat-style web text, YouTube and online comments, Common Voice, subtitles, Tatoeba, Wikipedia): the right next word is in the top 3 **22.7%** of the time on held-out chat (7.7% with lists alone), and it helps **Avro** pick the word you mean (57.5% → **61.5%** on 9,579 real test words). Works with Avro, জাতীয় and প্রভাত.
- **Banglish model** (2.8 MB), trained for Jolpai on **4.1 million words** of real Banglish (BanglaTLit, YouTube comments and more): your next Banglish word in the top 3 **25.5%** of the time.
- **English model** (4.7 MB): an open model trained on **hundreds of millions of words** ([source and licence](suggestion-engine/src/main/resources/lm/NOTICE.txt)).
- **Bangla next words from day one**: also a ranked list counted from 91 million words of open Bangla text (কেমন → আছেন, আমি তোমাকে → ভালোবাসি).
- **Learns your phrases**: which word you type after one word and after two words, and old habits fade (half the weight every 30 days unused), so new ones take over.
- **Personal dictionary**: add words so they are never "corrected".
- **Emoji suggestions** for the word you type, in English and Bangla. The models also pick emoji by meaning, in English ("so tired" → 😴, "my dog is sick" → 🐶), Bangla (আমি খুব নিরাশ → 😔) and Banglish ("ami haspatale" → 🏥).
- **Swipe typing** in English, Banglish and Bangla: slide over a word's letters on the English or Avro keyboard (on Avro, `valobashi` → ভালোবাসি).
- **Phrases:** when the model is sure, a short phrase follows the next words, in Bangla and English ("please let" → "me know").
- **Predictive touch**: likely next keys get a slightly larger tap area (invisible), and it learns where you tap.
- **Bangla word frequencies**: common Bangla words come first in completions, Avro candidates and spelling fixes (মানষ → মানুষ).
- **✨ AI proofreading** on phones with Google's on-device AI (Gemini Nano): an extra English check in the Check card, done on the phone.

### ✓ Spelling and grammar check (offline)
- **Check** in the top bar lists what may be wrong in the text you're writing: **spelling** (English and Bangla, including Bangla word endings and look-alike letters such as ি/ী, শ/ষ/স), **punctuation** (spaces around marks, দাঁড়ি in Bangla, a missing full stop) and common **English grammar** (a/an, "i" → "I", "could of", "better then", "he don't" …). With the on-device model it also catches **wrong word choices** ("their going" → they're, then/than, its/it's, your/you're) and ranks spelling fixes by the sentence.
- Fix one, **Fix all**, ignore, or add a word to your dictionary. Names, links, numbers and e-mail addresses are left alone.

### 🏠 An easy app, in English or বাংলা
- **Settings in Bangla**: tap **বাংলা** at the top of the home page (English | বাংলা) and every page switches at once.
- **Simple pages**: big tiles for what people change most, short descriptions, quick choice chips; a **Themes** grid with the filters pinned on top.
- **Try the keyboard from anywhere**: a floating keyboard button on every page opens a test box with text, number, phone, email and password fields.

### 🎨 Make it yours
- **Key fonts**: 30 fonts for the keys, Bangla (Kalpurush, Baloo Da 2, Galada …) and English (Poppins, Dancing Script, Lobster …), a different one for each script if you like, or your own font file. No dotted circle on vowel-sign keys.
- **Sound packs**: Soft tap, Typewriter, Bubble or Wooden key sounds, made on the phone.
- **Split keyboard** for landscape or tablets.
- **Typing stats**: words per day, typing speed (WPM, best, accuracy), English vs বাংলা, autocorrections and letters saved (counts only, never words).
- **Inline calculator**: type `250*4` and tap `= 1000`.

### 🌐 Offline translation, voice and more
- **English ↔ Bangla translation inside the keyboard.** Download a ~30 MB pack once; after that it works with **no internet**. Spelling fixes for what you type show as chips under the box.
- **Voice typing** in Bangla or English, with spoken punctuation ("comma", "দাঁড়ি", "নতুন লাইন"), a voice bar, and a floating mic pill.
- **Emoji, GIFs, stickers and kaomoji**, always one tap away in the panel's bottom bar: emoji search in English *and* Bangla with live results above the keys, skin tones, recents, favourites, and **built-in GIFs** (powered by KLIPY, no key needed) with quick topics (Haha, Love, Eid Mubarak …), your recent GIFs and moving previews. Your own stickers too.

### 📋 Clipboard and productivity
- **Clipboard history** (text and images), with pins, folders and **automatic categories** (links, emails, OTP codes, phone numbers, addresses, code).
- **Snippets / text expansion**: type `@addr` + space to insert your address. Snippets can hold `{date}`, `{bangla_date}`, `{day}`, `{time}`, `{clipboard}` and `{cursor}`; ready-made packs of everyday messages and Islamic greetings (`@salam` → আসসালামু আলাইকুম).
- **Editing panel**: select, cut/copy/paste, arrow keys, word delete, undo/redo, date & time, and **বাংলা তারিখ** (today's Bangla calendar date, e.g. ২৩ কার্তিক ১৪৩৩).
- **Find and replace** in your own text, with Undo.
- **Smart actions**: select a phone number, link or email address to call, open or write to it; a code or number in a copied message gets its own paste button; `15000 tk` offers পনেরো হাজার টাকা.
- **Text styles**: 𝐁𝐨𝐥𝐝, 𝐼𝑡𝑎𝑙𝑖𝑐, 𝓢𝓬𝓻𝓲𝓹𝓽, 𝔊𝔬𝔱𝔥𝔦𝔠, 𝕆𝕦𝕥𝕝𝕚𝕟𝕖, 𝙼𝚘𝚗𝚘, Ⓒⓘⓡⓒⓛⓔ, Sᴍᴀʟʟ ᴄᴀᴘs, S̶t̶r̶i̶k̶e̶ and more for Facebook, WhatsApp and bios: restyle a selection, or type in a style.
- **Learn gestures:** a card at the top of the app's home page opens animated lessons and a practice pad for every gesture.
- **Language button gestures:** swipe for the next or previous layout, hold and slide to pick one, double-tap to jump back.
- **Gestures, on by default**: hold and slide on the **space bar** to move the cursor (an iPhone-style trackpad), **swipe ⌫ left** to delete whole words, **swipe the top bar** left to undo and right to redo, **swipe up on space** for the clipboard and **down** for emoji, and **swipe a panel down** to close it. Optional **hold-Enter gestures**: emoji, or slide to select text.
- **Custom gestures**: assign swipes, holds and double-taps on Space, comma, full stop, Shift, Backspace or the top bar to actions, or to insert your own text (e.g. `@gmail.com`).
- **Smart field handling**: calculator number pad, phone dial pad, and Send/Search/Go Enter keys.

### 🎨 Themes and customisation
- **195 built-in themes** in groups: Material You (default; follows your wallpaper, light and dark), **Chameleon** themes in the colour of the app you're typing in, cool dark and ambient glows, themes that follow the time of day, gentle key-press effects and bouncy keys, soft pastels, jewel tones, gradients, AMOLED black, High contrast, and soft dark themes like *Olive night*, *Misty blue* and *Moonlight*.
- **Theme editor**: your own colours, gradients or a background photo. Share themes as text.
- **Festival themes**: পহেলা বৈশাখ, একুশে ফেব্রুয়ারি, বিজয় দিবস, রমজান and ঈদ themes, used automatically on those days (you can turn it off).
- Keyboard **height** (portrait/landscape), **number row**, **one-handed** mode, **floating** keyboard.
- Key **sound and vibration** strength, long-press delay, and soft key-press animations.

### 🔒 Privacy and security
- **Everything stays on your phone**: no account, analytics, crash SDK or ads.
- Learned words and clipboard live in an **encrypted database** (SQLCipher, key in the Android Keystore), excluded from cloud backups.
- **Password and incognito fields**: no suggestions, no learning, no clipboard capture (🔒 shown).
- Internet is used **only** for GIFs (when you open the GIF tab; only your GIF search words are sent), downloading the translation pack, and checking for updates.
- Backup and restore to a file **you** choose. Read the [privacy policy](docs/PRIVACY.md).

## 🎬 See it in action

<div align="center">

<table>
<tr>
<td align="center" width="33%"><img src="docs/images/demo/demo-english.webp" width="240" alt="Jolpai Keyboard English typing on Android: word suggestions, next-word prediction and auto-capitals"><br><b>English typing</b></td>
<td align="center" width="33%"><img src="docs/images/demo/demo-avro.webp" width="240" alt="Avro phonetic Bangla typing in Jolpai Keyboard: ami becomes আমি with dictionary candidates"><br><b>অভ্র phonetic</b></td>
<td align="center" width="33%"><img src="docs/images/demo/demo-national.webp" width="240" alt="National (Jatiya) Bangla keyboard layout in Jolpai: every letter one tap away"><br><b>জাতীয় layout</b></td>
</tr>
<tr>
<td align="center"><img src="docs/images/demo/demo-spell-check.webp" width="240" alt="Offline spelling and grammar check for Bangla and English in Jolpai Keyboard"><br><b>Spelling &amp; grammar check</b></td>
<td align="center"><img src="docs/images/demo/demo-translator.webp" width="240" alt="Offline English to Bangla translator inside the Jolpai keyboard"><br><b>Offline translator</b></td>
<td align="center"><img src="docs/images/demo/demo-voice.webp" width="240" alt="Bangla and English voice typing with spoken punctuation in Jolpai Keyboard"><br><b>Voice typing</b></td>
</tr>
<tr>
<td align="center"><img src="docs/images/demo/demo-autocorrect.webp" width="240" alt="Smart autocorrect in Jolpai Keyboard fixes typos on space, backspace undoes it"><br><b>Smart autocorrect</b></td>
<td align="center"><img src="docs/images/demo/demo-predictive-touch.webp" width="240" alt="Predictive touch: likely next letters get a bigger tap target in Jolpai Keyboard"><br><b>Predictive touch</b></td>
<td align="center"><img src="docs/images/demo/demo-language-switch.webp" width="240" alt="One-tap switch between English, Avro Bangla and National Bangla in Jolpai Keyboard"><br><b>One-tap language switch</b></td>
</tr>
<tr>
<td align="center"><img src="docs/images/demo/demo-emoji.webp" width="240" alt="Emoji search in English and Bangla with skin tones in Jolpai Keyboard"><br><b>Emoji search (EN + বাংলা)</b></td>
<td align="center"><img src="docs/images/demo/demo-clipboard.webp" width="240" alt="Clipboard history with codes, links and notes in Jolpai Keyboard"><br><b>Clipboard</b></td>
<td align="center"><img src="docs/images/demo/demo-gestures.webp" width="240" alt="Gestures in Jolpai Keyboard: slide on the space bar to move the cursor"><br><b>Gestures</b></td>
</tr>
</table>

*Recorded from the live demo on the [website](https://yeamin-talukder.github.io/jolpai-keyboard/), which uses the app's real layouts, icons and the Olive night theme.*

</div>

## 📸 Screenshots

<div align="center">

<table>
<tr>
<td align="center" width="25%"><img src="docs/images/screenshots/screenshot-english.webp" width="200" alt="Jolpai Keyboard on Android: English typing with auto-capitals, word suggestions and an emoji suggestion"><br><sub><b>English</b> with suggestions</sub></td>
<td align="center" width="25%"><img src="docs/images/screenshots/screenshot-national.webp" width="200" alt="Jolpai Keyboard National (Jatiya) Bangla layout on Android typing জলপাই কিবোর্ড"><br><sub><b>জাতীয়</b> (National) layout</sub></td>
<td align="center" width="25%"><img src="docs/images/screenshots/screenshot-check.webp" width="200" alt="Jolpai Keyboard spelling check card: takl corrected to talk, with tail and tall as other choices"><br><sub><b>✓ Check</b>: takl → talk · tail · tall</sub></td>
<td align="center" width="25%"><img src="docs/images/screenshots/screenshot-translate.webp" width="200" alt="Jolpai Keyboard offline translator: good morning, how are you translated to শুভ সকাল, তুমি কেমন আছো"><br><sub><b>Offline translator</b> EN → বাংলা</sub></td>
</tr>
<tr>
<td align="center"><img src="docs/images/screenshots/screenshot-emoji.webp" width="200" alt="Jolpai Keyboard emoji panel with search in English and Bangla"><br><sub><b>Emoji</b>, search in EN + বাংলা</sub></td>
<td align="center"><img src="docs/images/screenshots/screenshot-home.webp" width="200" alt="Jolpai Keyboard app home screen with setup card"><br><sub><b>App home</b> and test field</sub></td>
<td align="center"><img src="docs/images/screenshots/screenshot-themes.webp" width="200" alt="Jolpai Keyboard themes screen with live keyboard preview in the Olive night theme"><br><sub><b>Themes</b> with live preview</sub></td>
<td align="center"><img src="docs/images/screenshots/screenshot-about.webp" width="200" alt="Jolpai Keyboard About page with in-app update check, what's new, report a problem and share"><br><sub><b>About</b>: in-app updates</sub></td>
</tr>
</table>

*Real screenshots from Jolpai 0.10.1 on a Pixel 7 Pro (Android 17), Olive night theme.*

### Layouts and themes

<img src="docs/images/layouts.png" alt="Jolpai Keyboard layouts: English QWERTY, Avro phonetic Bangla and National (Jatiya) Bangla keyboard on Android" width="100%">

*English QWERTY · Avro phonetic (ami → আমি) · National (জাতীয়) layout, shown in the Olive night theme*

<img src="docs/images/themes.png" alt="Jolpai Keyboard themes: Material You, light pastel themes and soft dark themes for the Android Bangla keyboard" width="100%">

*20 of the 195 built-in themes. Material You follows your wallpaper colours.*

</div>

## 📥 Download & install

> **Current version: v0.18.0.** All seven development phases are built and 650+ unit tests pass. The app runs
> daily on a Pixel 7 Pro (Android 17); testing on more phones is ongoing. See the [roadmap](docs/ROADMAP.md)
> for exactly what works and what is pending.

**[⬇️ Download the latest APK](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/latest)** from the Releases page, or visit the website: **[yeamin-talukder.github.io/jolpai-keyboard](https://yeamin-talukder.github.io/jolpai-keyboard/)**.
Most phones need the **`arm64-v8a`** file; older 32-bit phones need `armeabi-v7a`. Android 8.0 or newer.
Or [build it from source](#-build-from-source) (about 5 minutes with Android Studio).

> **Coming from 0.7.0 or 0.8.0?** From 0.9.0 the app ID is `com.yeamin.jolpai` (it was
> `com.yeamin.lipi`), so Android installs it as a new app instead of an update. To keep your words,
> settings and themes: in the old app open **Backup & restore → Save backup**, install the latest version,
> restore the file there, then uninstall the old one. Later versions update it normally, right inside the app.

Releases are built and signed by GitHub Actions from the tagged source, with SHA-256 checksums in
`SHA256SUMS.txt`. Every release uses the same signing key, so a new version **installs as an update**
and keeps your words and settings. After that, Jolpai updates itself: **Check for updates** on the home page asks GitHub
for a newer version only when you tap it, and checks the download before it installs.

**Turn it on after installing:**
1. Open **Jolpai Keyboard**.
2. Step 1: switch on **Jolpai Keyboard** in Android's keyboard list. Android warns that keyboards can see what you type; Jolpai keeps everything on your phone.
3. Step 2: choose **Jolpai Keyboard** as your current keyboard.
4. Try it: tap the floating keyboard button at the bottom right of any page in the app (text, number, phone, email and password boxes, and more field types from there).

On first start, a short welcome walks you through these steps and sets the keyboard up like the one you used before (Ridmik or Gboard style); find it again in **Typing → Easy setup**. Tap **বাংলা** at the top of the home page to use the app in Bangla.

## 🏗️ Architecture

Jolpai is a native Android **`InputMethodService`** written in **Kotlin**, split into Gradle modules (15 in all, counting the desktop engine, the benchmark and the model trainer).
The hardest logic (the Bangla engines and suggestions) is **plain Kotlin with no Android dependency**,
so it is fast to unit-test on a PC.

```mermaid
flowchart TD
    APP["app-shell<br/>Settings app (Compose), setup, backup"]
    UI["keyboard-ui<br/>JolpaiImeService · Canvas key grid · panels"]
    CORE["keyboard-core<br/>KeyboardController state machine · layouts · EditorSession"]
    BN["bangla-engine (JVM)<br/>Avro phonetic · National composer"]
    SG["suggestion-engine (JVM)<br/>dictionaries · autocorrect · next-word"]
    EM["emoji-engine (JVM)<br/>emoji + EN/BN keywords"]
    TH["theme-engine (JVM)<br/>195 themes · import/export"]
    CB["clipboard-manager<br/>history · snippets · categories"]
    VO["voice-input<br/>speech · spoken punctuation"]
    ME["media<br/>GIFs · stickers"]
    DATA["core-data<br/>Room + SQLCipher · DataStore"]

    APP --> UI
    APP --> DATA
    UI --> CORE
    UI --> CB
    UI --> VO
    UI --> ME
    UI --> EM
    CORE --> BN
    CORE --> SG
    CORE --> TH
    CB --> DATA
    SG -.learning.-> DATA
```

**The typing path** is built for speed: a key press reaches the app in well under one frame (16 ms).

```mermaid
flowchart LR
    T["Touch"] --> KV["KeyboardView<br/>(Canvas hit-test)"]
    KV --> KA["KeyAction"]
    KA --> P{"Input processor"}
    P -->|English| E["EnglishProcessor"]
    P -->|অভ্র| A["AvroProcessor"]
    P -->|জাতীয়| N["NationalProcessor"]
    P -->|প্রভাত| N
    E & A & N --> ES["EditorSession<br/>(InputConnection, batched)"]
    ES --> APPX["Your app's text field"]
    ES -. async, cancelled per key .-> S["SuggestionEngine"]
    S --> STRIP["Suggestion strip"]
```

| Area | Choice and why |
|---|---|
| **Key grid** | A custom `View` drawn on a `Canvas` (not Compose) for the lowest per-key latency and full multi-touch control |
| **Panels and settings** | Jetpack Compose + Material 3 (emoji, clipboard, voice, editing, translate, settings app) |
| **Text editing** | `EditorSession` wraps `InputConnection`, batches edits and tracks the cursor itself (fast even in WebView) |
| **Bangla engines** | Avro phonetic transliterator and the National / Probhat composer in pure Kotlin |
| **Suggestions** | Sorted word lists with frequencies, typo-aware correction search (weighted edit costs tuned on public misspelling lists), an on-device neural next-word model for English (LSTM, 4.7 MB, read in plain Kotlin), Bangla next-word lists, learned pairs and triples with fading, Avro dictionary candidates, on-device learning |
| **Writing check** | Rule-based spelling, punctuation and grammar checker in plain Kotlin (English and Bangla); optional ML Kit GenAI proofreading where the phone has Gemini Nano |
| **Storage** | Room on **SQLCipher** (encrypted), key in Android Keystore; DataStore for settings |
| **DI and async** | Hilt, Kotlin coroutines and Flow; suggestions run off the main thread and are cancelled per keystroke |
| **Translation** | Google ML Kit on-device translation (English ↔ Bangla), pack downloaded on request |
| **Voice** | Android `SpeechRecognizer` (on-device where the phone supports it) |
| **Build** | AGP 9.4, Gradle 9.6, Kotlin 2.3, KSP, compile/target SDK 37, min SDK 26, R8 for release; GitHub Actions for tests, lint and signed releases |

Full design notes, platform limits and the privacy model: **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**.

<details>
<summary><b>📁 Project layout (modules)</b></summary>

| Module | What it holds |
|---|---|
| `engine-platform` | Kotlin Multiplatform: files, locks and the clock for each platform (JVM for Android, native for macOS, Windows and Linux), so the engines below run on all of them |
| `bangla-engine` | Plain Kotlin (no Android). National-layout composer, Avro phonetic engine and its rule table |
| `suggestion-engine` | Plain Kotlin. English and Bangla word lists and frequencies, completion, autocorrect, the spelling/punctuation/grammar checker, Avro dictionary candidates, learning model, the next-word model reader (`NextWordModel`, `LanguageModel`) and emoji by meaning |
| `lm-trainer` | PC-only Gradle tool, not in the app: prepares Bangla text and trains/exports next-word models in the format the app reads |
| `core-data` | Encrypted Room database: learned words, word pairs, Avro picks, personal dictionary, clipboard history, snippets |
| `clipboard-manager` | Clipboard capture and history, private image copies, snippets, the 📋 panel shown in the keyboard |
| `emoji-engine` | Plain Kotlin. Unicode emoji with English and Bangla keywords, skin tones, kaomoji |
| `voice-input` | Voice typing with Android's speech service, spoken punctuation, offline status |
| `media` | GIFs (KLIPY built in, or GIPHY with your own key) and your own stickers |
| `theme-engine` | Plain Kotlin. Theme model, 195 built-in themes (live, Chameleon and press effects), theme import/export |
| `keyboard-core` | Keyboard state machine, layouts, field detection, text editing over `InputConnection`, suggestion strip logic, editing commands, calculator, settings |
| `keyboard-ui` | The keyboard service (`JolpaiImeService`), the Canvas key grid, key popups, suggestion strip, gestures, panels, translation |
| `app-shell` | The app you open (English or Bangla, `AppLanguage`): setup, the floating try-the-keyboard panel, settings, personal dictionary, clipboard manager, snippets, themes, backup |
| `desktop/engine` | Kotlin Multiplatform (`:desktop-engine`): `MacEngine`, the small API the desktop apps call, built as the `JolpaiKit` framework; Bijoy-style composer; learned-words file |
| `desktop/macos` | The macOS input method and app (Swift, InputMethodKit): candidate list, installer, settings; `build.sh` and `make-dmg.sh` |
| `desktop/windows` | The Windows input method and app (C++, Text Services Framework): candidate list, settings, Inno Setup installer; `build.ps1` |
| `desktop/linux` | The Linux keyboards for IBus and Fcitx5 and the Jolpai window (C++, GTK 4); `build.sh` makes the .deb and .rpm |
| `benchmark` | On-device performance tests and Baseline Profile generation (run by hand) |
| `tools/` | Perl scripts that regenerate dictionaries, emoji data and icons from upstream sources |

</details>

## 🛠️ Build from source

### Requirements
- Android Studio 2026.1 or newer, using its bundled JDK
- Android SDK Platform 37 and Build Tools 36.0.0
- An Android phone with **Android 8.0 (API 26) or newer** and USB debugging on

### Build and install
Open the folder in Android Studio and run the `app-shell` configuration, or use a terminal (Git Bash on Windows):

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
```

```bash
./gradlew :app-shell:assembleFullDebug
```

The build makes one APK per processor type (the offline translator's native library is large).
Most phones need `arm64-v8a`; older ones `armeabi-v7a`:

```bash
adb install -r app-shell/build/outputs/apk/full/debug/app-shell-full-arm64-v8a-debug.apk
```

### Testing
```bash
./gradlew test
```
650+ JVM unit tests cover the Avro engine (including a 413-case reference corpus), the National
composer, suggestions and autocorrect, the writing check, translate and check modes, typing stats,
gestures, themes (including label contrast checks), clipboard, update checks and more. GitHub Actions
runs them, a release build and lint on every push.

English correction accuracy is measured by `SpellingEvalTest` against Wikipedia's list of common
misspellings, Peter Norvig's spelling test sets and synthetic phone slips. The lists aren't bundled;
point `SPELL_EVAL_DIR` at a folder holding them to run it. Latest results are in the
[roadmap](docs/ROADMAP.md).

<details>
<summary><b>Release builds and signing</b></summary>

The release build is shrunk with R8 and not debuggable. By default it is signed with your PC's
debug key, so it can update a test install in place and keep its data:

```bash
./gradlew :app-shell:assembleFullRelease
```

To sign with your own store key (for publishing), create `keystore.properties` in the project root
(git-ignored) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, and pass `-PstoreKey`:

```bash
./gradlew :app-shell:assembleFullRelease -PstoreKey
```

Android only installs an update signed with the same key as the installed app. Moving a phone from
a debug-signed build to a store-signed one needs an uninstall (back up in the app first).

**Publishing a release:** the store key lives in four repository secrets (`KEYSTORE_BASE64`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`; `tools/set-release-secrets.sh` sets them from
`keystore.properties` with the GitHub CLI). Raise `versionCode`/`versionName`, add
`docs/release-notes/vX.Y.Z.md`, then push a `vX.Y.Z` tag: the Release workflow tests, builds the
signed APKs, and publishes them with the notes and checksums.

</details>

## 📖 How to use

<details>
<summary><b>Typing, layouts and suggestions</b></summary>

- **Language button (top bar, right):** tap to switch between English, বাংলা (অভ্র), বাংলা (জাতীয়) and বাংলা (প্রভাত). Hold it for Android's keyboard chooser. Choose which layouts are on in the app.
- **Avro:** type how a word sounds (`ami` → আমি). The underlined word is the best dictionary match; the strip shows the other candidates, with your English spelling last. Tap one to use it, and Jolpai remembers your pick for that spelling. Case matters (`t` ত, `T` ট); reph is `rr` (`korrm` → কর্ম).
- **জাতীয়:** Ridmik-style National layout. Hold a key to type the small letter in its corner (ু → উ, ত → ৎ). ্র is ্ then র (or hold র); reph is Shift + ্.
- **প্রভাত:** Probhat, laid out 12 · 9 · 9 like popular Bangla phone keyboards. The corner shows the shifted letter (য়: য-ফলা, ্: ঁ); hold a key for it. ৃ and ্ sit beside ম (shifted: ৃ and ঁ); ঞ is on জ, ৎ on ত. Off until you turn it on in Languages & layouts.
- **Suggestions:** the strip shows what you typed, the best suggestion and one more. With Autocorrect on (Suggestions settings; off by default), a highlighted middle suggestion is what space turns your word into; press Backspace right after to undo. Tap your own word to keep it, then "Add to dictionary".
- **Next word:** after a space, the strip suggests words you often type next (after the last one or two words; recent habits count more). In Bangla it also uses a ranked list from open text, so it works from the first word.
- **Shift:** tap for one capital; double-tap for caps lock. **Two spaces** type `. ` (English) or `। ` (Bangla).
- **Hold a key** for more characters (accents, digits, the shifted Bangla letter, ৎ ঃ ঁ). Set the hold time (40–800 ms, 200 ms by default) in Typing & gestures.
- **Number fields** get a calculator-style pad, phone fields a dial pad. Hold a digit for its Bangla form (hold 0 on the dial pad for +).
- **Calculator:** type `250*4` and tap `= 1000` in the strip (or type `12*3+4=` to add the answer after "=").
- **Predictive touch:** likely next keys get a little more room near their edges; a tap in the middle of a key always types it. Turn it off or reset it in Typing & gestures.
- In password and private fields, a 🔒 label shows that nothing is saved.

</details>

<details>
<summary><b>Cursor, editing and gestures</b></summary>

- **Space bar:** slide along it to move the cursor. Hold it still and it becomes a trackpad: move to place the cursor exactly, up and down to change line.
- **Backspace swipe:** slide left from ⌫ to select words, back right to select fewer, and let go to delete (slide all the way back to cancel). Hold ⌫ to keep deleting.
- **Hold Enter (optional, off by default):** turn on *Hold Enter for emoji* and/or *Hold Enter and slide to select* in Typing & gestures. Hold Enter to open emoji; hold and slide sideways to select text a letter at a time, up or down for whole lines, and let go to keep the selection for copy or cut. With both on, hold still and let go for emoji, hold and slide to select. A tap on Enter still sends or starts a new line, and neither gesture works in password fields.
- **Cut, copy, paste:** hold x, c or v (English and Avro).
- **✎ Editing tools:** select, copy, cut, paste, cursor keys, word selection and deletion, undo/redo (where the app supports it), date and time.
- **Custom gestures:** swipe up on space for the clipboard, down for emoji; swipe the top bar left to undo, right to redo. Assign your own swipes, holds and double-taps on Space, comma, full stop, Shift, Backspace or the top bar, including inserting your own text such as `@gmail.com`.
- **Toolbar:** choose and order 😊 📋 🎤 ✎ 🌐 ✓ in the app. Tap a toolbar icon to open its panel, and tap it again to go back to the keys. Emoji and clipboard open above the keyboard (the keys stay) or, if you prefer, in place of the keys: choose in Top bar & panels.
- **Swipe down to close:** Translate, Check, emoji and clipboard open above the top bar; swipe down on them to close (scroll a list to the top first).

</details>

<details>
<summary><b>Clipboard and snippets</b></summary>

- **📋 Clipboard:** your recent copies (text and images), pinned items, folders and snippets. Tap to paste; long-press for more. Only copies made while Jolpai is your keyboard are saved, never from password fields or copies an app marks sensitive.
- **Categories:** copies are sorted automatically into links, emails, codes, phone numbers, addresses and code; tap a category to filter.
- **Snippets:** save text with a shortcut (e.g. `@addr`), then type the shortcut and press space to insert it. Snippets have categories and ready-made templates.

</details>

<details>
<summary><b>Translate, voice, emoji and GIFs</b></summary>

- **✓ Check (offline):** tap Check in the top bar and a card opens above the keys with what may be wrong in the text field: spelling (English and Bangla, from the word lists and your own words), punctuation (spaces around marks, doubled marks, দাঁড়ি instead of "." in Bangla, a missing full stop) and common English grammar (a/an, "i" → "I", sentence capitals, repeated words, "could of", "better then", "he don't", "its a", alot …). Each card shows the mistake → the fix and why; tap Fix, Ignore, or Fix all; ↻ checks again after you type more. Links, e-mail addresses, numbers and names are left alone. Nothing leaves the phone.
- **Emoji and clipboard above the keys:** they open in a section above the top bar, so the keys stay where they are; press any key (or swipe the section down) to close it and keep typing.
- **🌐 Translate (offline):** tap Translate in the top bar and a box opens above the keys. Type English and the Bangla translation appears as you type; tap ➤ or Enter to insert it. Spelling and grammar fixes show as chips under the box (tap to fix, nothing changes on its own). ⇄ turns it round (Bangla → English). Download the Bangla pack once (about 30 MB); after that it works without internet and the text never leaves the phone.
- **🎤 Voice typing:** tap the mic and speak; words appear in the top bar and the keys stay usable. Hold the mic for the full voice panel. Swipe the voice bar down to hide the keys, or left/right to turn it into a floating pill you can drag. Say "comma", "full stop", "new line" (or "কমা", "দাঁড়ি", "নতুন লাইন"). Offline support depends on your phone; the Voice screen shows what it supports.
- **😊 Emoji:** the bottom bar switches between Emoji, GIF, Stickers and Kaomoji. Emoji scroll as one list with a category row on top; long-press for skin tones and ☆ favourite. Tap the search box and type: results appear right above the keys, in English or Bangla.
- **GIFs** are built in (powered by KLIPY): trending, one-tap topics, your recent GIFs, and search with moving results above the keys. Turn GIF search off, or use your own GIPHY key instead, in Emoji, GIFs & stickers.

</details>

<details>
<summary><b>Themes, size and feel</b></summary>

- **Themes:** 195 built-in themes in groups (Basics, Chameleon, Dark, Light, Ambient, Dynamic, iPhone, Glass) or your own (colours, gradient or a picture). Pick one from the app's home page or the Themes screen; changes show immediately. Share a theme by copying it as text.
- **Size & layout:** keyboard height (portrait and landscape separately), number row, one-handed (left/right) and a floating keyboard you can drag.
- **Sound & vibration:** vibration strength, key sounds and volume.
- **Feel:** keys sink and spring back softly, and the letter bubble pops up and fades.
- **Key font, sound pack, split keyboard:** pick a Bangla-friendly key font with a live preview in Size & layout; Soft tap, Typewriter, Bubble or Wooden sounds in Sound & vibration; split the keys in landscape or always.
- **Typing stats** (home page): words today and per day, typing speed (words per minute counted only while you type, best burst, accuracy), English vs বাংলা, and what autocorrect and suggestions saved you. Only numbers are kept, never words, and nothing from password fields.
- **Backup & restore:** save settings, personal dictionary, snippets and custom themes to a file you choose (learned words only if you tick the box).

</details>

## ❓ FAQ

**What is the best Bangla keyboard for Android?**
It depends on what you need. Jolpai is a strong choice if you want everything in one free app: Avro
phonetic typing, the National (জাতীয়) and প্রভাত layouts, on-device AI predictions, an offline Bangla and
English spelling check, offline translation and 195 themes, with no ads and no tracking. It is open
source, so anyone can check what it does with your typing.

**Is there an AI-powered Bangla keyboard?**
Yes. Jolpai runs small neural models on your phone, in English, Bangla and Banglish: they read your
sentence to suggest the next word, rank suggestions, fix typos and help Avro pick the right word. The Bangla
and Banglish models were trained for Jolpai. Nothing is sent to a server.

**How does Jolpai choose which word to suggest?**
Jolpai combines its dictionary, on-device AI and the words you've typed before, then ranks them to suggest the best word. The dictionary knows real words and how common they are, the AI reads your sentence to find the words that fit, and your typing history brings up the words you use. The more you type, the better it fits you: Jolpai learns your words, your phrases and your Avro picks. All of it happens on your device.

**How does the AI know which Bangla word I mean?**
It reads the words before the one you're typing. In Avro, `pore` can be পড়ে or পরে: after সে বই Jolpai puts পড়ে first (reads a book), and
after এক ঘণ্টা it puts পরে first (an hour later). [More examples](#same-letters-the-right-word). It works the same way on Android, Mac and
Windows, offline.

**Which Bangla keyboard has the best design?**
Jolpai is built for a clean, modern look: centred Bangla vowel signs without dotted circles, Material You
colours, 195 themes (light, dark, Chameleon, glowing and bouncy ones, and your own photo), rounded keys, key fonts and smooth
animations. See the [screenshots](#-screenshots) and the [live demo](https://yeamin-talukder.github.io/jolpai-keyboard/).

**How do I type Bangla on Android with Jolpai Keyboard?**
Install Jolpai, turn it on in the app's two setup steps, then tap the 🌐 language button to choose
বাংলা (অভ্র) for phonetic typing (`ami` → আমি) or বাংলা (জাতীয়) for the National layout, or বাংলা (প্রভাত) for Probhat (turn it on in Languages & layouts first).

**Does Jolpai Keyboard support Avro phonetic typing?**
Yes. It has a built-in Avro phonetic engine using the open Avro rule table from OpenBangla, with
dictionary candidates and learning of your choices. It works fully offline.

**Does it have the National (জাতীয়) / Jatiya layout? What about Probhat or Bijoy?**
Yes, the Bangladesh National layout is built in, arranged like Ridmik Keyboard. The Probhat (প্রভাত)
layout is built in too (turn it on in Languages & layouts). The Bijoy layout is not included on Android; [Jolpai for Mac](#-jolpai-for-mac) and [Jolpai for Windows](#-jolpai-for-windows) have a Bijoy-style layout.

**Is Jolpai Keyboard safe? Does it collect what I type?**
No. It has no account, analytics, ads or crash-reporting SDK, and stores learned words and clipboard
history only on your phone, in an encrypted database. Password and incognito fields are never learned.
The code is open source, so you can check this yourself.

**Does Jolpai Keyboard work offline?**
Yes. Typing, suggestions, Avro, the spelling and grammar check, the clipboard and themes need no
internet. Translation works offline after a one-time pack download. Only GIFs need the internet
(and checking for updates, when you tap it).

**Can I translate English to Bangla inside the keyboard?**
Yes. The 🌐 Translate box translates English → Bangla (and back) as you type, on your device.

**Does it check Bangla spelling and grammar?**
Yes. ✓ Check finds Bangla spelling mistakes (look-alike letters, vowel signs, word endings) and
punctuation such as দাঁড়ি, plus English spelling, punctuation and common grammar, all offline. It is
rule-based, so it won't judge meaning or style.

**Which Android versions are supported?**
Android 8.0 (Oreo, API 26) and newer. Material You colours need Android 12 or newer.

**Is it free?**
Yes. It is free and open source under the Apache License 2.0, with no ads and no in-app purchases.

**How is it different from Gboard or Ridmik Keyboard?**
Jolpai combines Avro phonetic, the National layout and English in one open-source keyboard that keeps
everything on your device, with an offline Bangla and English writing check, offline translation, a
full clipboard manager and 195 themes.

**Is there a Bangla keyboard for Mac?**
Yes. [Jolpai for Mac](#-jolpai-for-mac) is a free Bangla input method for macOS 12 or newer, on Apple silicon (M1 to M5) and Intel. It is tested on M1 and M5.
It types Unicode Bangla in every Mac app with **Avro phonetic** (`ami` → আমি), ranked by the same on-device Bangla AI
as the Android keyboard, and a **Bijoy-style** layout. [Download the .dmg](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/mac-v0.1.1/Jolpai-0.1.1.dmg) or read the [Mac page](https://yeamin-talukder.github.io/jolpai-keyboard/mac/).

**Can I type Bangla phonetically on a Mac with Avro?**
Yes. Pick **Jolpai Avro** in the input menu and type as it sounds: `ami banglay likhi` → আমি বাংলায় লিখি. Choices appear under
the word; Space takes the first one. It works offline and remembers your picks.

**Is Jolpai available for Windows PC or Linux?**
Windows: yes, as an early test release. [Jolpai for Windows](#-jolpai-for-windows) has the same Avro phonetic and Bijoy-style keyboards
and Bangla AI as the Mac version, for 64-bit Windows 10 and 11. [Download the installer](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/windows-v0.1.1/Jolpai-0.1.1-Setup.exe) or read the [Windows page](https://yeamin-talukder.github.io/jolpai-keyboard/pc/).
Linux: yes, also as an early test release. [Jolpai for Linux](#-jolpai-for-linux) is for Ubuntu 22.04, Debian 12, Fedora and newer, through IBus or Fcitx5.

**Is there an AI Bangla keyboard for PC?**
Yes. [Jolpai for Windows](#-jolpai-for-windows) runs Jolpai's own Bangla AI model on your PC to rank Avro's choices by your sentence. It needs no
internet, and nothing you type is sent anywhere. You can turn the AI off in the Jolpai window.

**I use Ridmik Keyboard. Will Jolpai feel familiar?**
Yes. The জাতীয় layout is arranged like Ridmik's. জাতীয় types exactly like Ridmik
(checked key by key on a phone), and a **Classic** style works like Ridmik: slide the space bar to
change language, symbol hints on the letters, and emoji and clipboard in place of the keys. A short
welcome on first start, or **Typing → Easy setup** later, sets this up in one tap ("Set up like my old
keyboard"). There is a Gboard-like **Simple** style too.

## 🇧🇩 বাংলায়: জলপাই কিবোর্ড

**জলপাই কিবোর্ড** অ্যান্ড্রয়েডের জন্য একটি ফ্রি, ওপেন-সোর্স ও এআই-চালিত **বাংলা কিবোর্ড**।
এতে আছে **অভ্র ফোনেটিক** (`ami` → আমি), **জাতীয় কিবোর্ড লেআউট**, ইংরেজি QWERTY, স্মার্ট সাজেশন,
**অফলাইন বানান ও ব্যাকরণ চেক**, **অফলাইন ইংরেজি↔বাংলা অনুবাদ**, ভয়েস টাইপিং, ক্লিপবোর্ড ম্যানেজার এবং ১৯৫টি থিম।

💻 **ম্যাকেও জলপাই:** [জলপাই ফর ম্যাক](#-jolpai-for-mac) দিয়ে ম্যাকের যেকোনো অ্যাপে বাংলা লিখুন, **অভ্র** বা **বিজয়-ধাঁচের** কিবোর্ডে, একই বাংলা এআই দিয়ে। [ডাউনলোড (.dmg)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/mac-v0.1.1/Jolpai-0.1.1.dmg)

🪟 **উইন্ডোজেও জলপাই (পরীক্ষামূলক সংস্করণ):** [জলপাই ফর উইন্ডোজ](#-jolpai-for-windows) দিয়ে উইন্ডোজ ১০ আর ১১-তে **অভ্র** বা **বিজয়-ধাঁচের** কিবোর্ডে বাংলা লিখুন, একই বাংলা এআই দিয়ে। **Windows + Space** চেপে কিবোর্ড বদলান। [ডাউনলোড (.exe)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/windows-v0.1.1/Jolpai-0.1.1-Setup.exe) · লিনাক্স শিগগিরই আসছে।

- 🧠 **এআই বাক্য পড়ে শব্দ বাছে:** অভিধান, এআই আর আপনার আগের লেখা মিলিয়ে জলপাই সঠিক শব্দটি আগে দেখায়। অভ্রতে `pore` লিখলে “সে বই”-এর পরে আসে পড়ে, আর “এক ঘণ্টা”-র পরে আসে পরে।
- 🔒 **প্রাইভেসি আগে:** কোনো অ্যাকাউন্ট, বিজ্ঞাপন বা ট্র্যাকিং নেই। আপনি যা লেখেন তা আপনার ফোনেই থাকে, এনক্রিপ্টেড অবস্থায়।
- ⚡ **দ্রুত:** প্রতিটি কী-চাপ এক ফ্রেমেরও কম সময়ে লেখা হয়।
- 📴 **অফলাইন:** টাইপিং, সাজেশন, বানান চেক ও অনুবাদ ইন্টারনেট ছাড়াই চলে।
- ✓ **বানান চেক:** বাংলা ও ইংরেজি লেখার বানান, যতিচিহ্ন ও ব্যাকরণের ভুল দেখায়, এক ট্যাপে ঠিক করা যায়।
- 📊 **টাইপিং পরিসংখ্যান:** প্রতিদিন কত শব্দ লিখলেন, টাইপিং স্পিড (WPM) ও নির্ভুলতা।
- 🎨 **Material You:** আপনার ওয়ালপেপারের রঙে কিবোর্ড সাজে, সাথে সফট ডার্ক থিম।
- 🆕 **নতুন (০.১৬):** ৫২টি গ্লাস থিম (মোট ১৯৫টি), ল্যাঙ্গুয়েজ বাটনে সোয়াইপ করে লেআউট বদলানো, জেসচার শেখার পাঠ, বাংলা ও বাংলিশ শব্দেও ইমোজি সাজেশন।
- **আগে (০.১৫.০):** জলপাইয়ের নিজের বাংলা ও বাংলিশ এআই মডেল (পরের শব্দের সাজেশন আরও ভালো, অভ্র ঠিক শব্দ বেশি বাছে), ইংরেজি কিবোর্ডে বাংলিশ (`valob` → valobashi), পুরো অ্যাপ এখন বাংলায়, কোনো সেটআপ ছাড়াই GIF আর নতুন ইমোজি প্যানেল।
- **তারও আগে (০.১৪.০):** রিদমিকের মতো ক্লাসিক আর জিবোর্ডের মতো সহজ স্টাইল, হুবহু রিদমিকের মতো জাতীয় লেআউট, ১৪০টির বেশি থিম, ৩০টি কী-ফন্ট (নিজের ফন্টও চলবে), আরও ভালো বানান চেক আর এক ট্যাপে বাগ রিপোর্ট।

## 🤝 Contributing

Bug reports, Bangla word-list fixes, new themes and pull requests are welcome.
Please open an [issue](https://github.com/Yeamin-Talukder/jolpai-keyboard/issues) first for larger changes.
If Jolpai is useful to you, **⭐ star the repo** so more Bangla users can find it.

## 📚 Documents
- [Architecture](docs/ARCHITECTURE.md): modules, typing pipeline, Bangla engines, privacy model, Android limits
- [Jolpai for desktop](desktop/README.md): the macOS, Windows and Linux input methods, how they share the Android engine, building the apps and installers
- [Roadmap](docs/ROADMAP.md): phases, feature checklist, what is pending
- [Privacy policy](docs/PRIVACY.md)
- [Release notes](docs/release-notes/): what changed in each version
- [`jatiya-keyboard-demo.html`](jatiya-keyboard-demo.html): browser demo of the National layout

## 📜 Third-party data
Each folder holds the licence text and a NOTICE with the exact source and commit.
- **Avro Phonetic rule table**: `bangla-engine/src/main/resources/avro/`, from [OpenBangla/rupantor-rs](https://github.com/OpenBangla/rupantor-rs) (MPL-2.0, unmodified).
- **English word list**: `suggestion-engine/src/main/resources/en/`, from AOSP LatinIME (Apache-2.0).
- **Bangla word list and Avro search patterns**: `suggestion-engine/src/main/resources/bn/`, from [OpenBangla/upodesh](https://github.com/OpenBangla/upodesh) (MIT).
- **Bangla word frequencies**: same folder, `bangla-frequency.tsv`, from [hermitdave/FrequencyWords](https://github.com/hermitdave/FrequencyWords) (code MIT; counts from OpenSubtitles 2018, CC BY-SA 4.0; this file is shared under CC BY-SA 4.0).
- **Bangla next-word lists**: `suggestion-engine/src/main/resources/bn/bangla-nextwords.tsv` (CC BY-SA 4.0) and `bangla-trigrams.tsv` (CC BY 4.0), counted by `tools/prepare-bangla-nextwords.pl` from [Bangla Wikipedia](https://bn.wikipedia.org) (pairs only, CC BY-SA 4.0), the [Leipzig Corpora Collection](https://wortschatz.uni-leipzig.de/en/download/ben) (ben-bd_web_2017_1M, ben_newscrawl_2017_1M; CC BY) and [Tatoeba](https://tatoeba.org) (CC BY 2.0 FR). Details in `bn/NOTICE.txt`.
- **Bangla and Banglish next-word models**: `suggestion-engine/src/main/resources/lm/bn.nwp.bin` and `banglish.nwp.bin`, trained for Jolpai with `lm-trainer` (Bangla: HPLT web text, YouTube and online comments, Common Voice, OpenSubtitles, Tatoeba, Wikipedia; Banglish: BanglaTLit, YouTube comments, BANTEN and other Mendeley comment sets). Bangla model CC BY-SA 4.0, Banglish model CC BY 4.0. Notices in `lm/NOTICE.txt`.
- **Banglish spellings**: `suggestion-engine/src/main/resources/bn/banglish-words.tsv`, from [BanglaTLit](https://github.com/farhanishmam/BanglaTLit) (Fahim et al., 2024; MIT).
- **English next-word model**: `suggestion-engine/src/main/resources/lm/en.nwp.bin`, [youcoded/next-word-english](https://huggingface.co/youcoded/next-word-english), models trained and released by Destin Moss via youcoded.ai, 2026 (ODC-By 1.0 and CC BY 2.0 FR; built from FineWeb by Hugging Face and [Tatoeba](https://tatoeba.org) sentences). Notices in the same folder.
- **Key fonts**: `keyboard-ui/src/main/res/font/`, unmodified: Hind Siliguri, Tiro Bangla, Galada, Atma, Baloo Da 2, Alkatra, Noto Serif Bengali, Poppins, Dancing Script and the other key fonts from Google Fonts, plus [Kalpurush](https://github.com/potasiyam/Kalpurush) and [Kalaa](https://github.com/danhhong/Kalaa); SIL Open Font License 1.1, except Satisfy and Permanent Marker (Apache-2.0). Full list, sources and notices in `keyboard-ui/src/main/resources/fonts/`.
- **Avro suffixes and Roman autocorrections**: same folder, from [OpenBangla/riti](https://github.com/OpenBangla/riti) (MPL-2.0, unmodified).
- **Emoji data**: `emoji-engine/src/main/resources/emoji/`, Unicode Emoji 17.0 and CLDR 49 annotations (Unicode License V3).
- **Icons**: Material Symbols (Apache-2.0).

MPL, CC BY-SA and OFL apply to those files only; the rest of the app is not affected.

## 📄 License
Copyright 2026 Md Yeamin Talukder

Jolpai Keyboard is licensed under the [Apache License, Version 2.0](LICENSE). The third-party data
files listed above keep their own licences (MPL-2.0, MIT, Apache-2.0, Unicode License V3), as stated
in the NOTICE file in each folder.

## 🙏 Copying Jolpai? Keep the credit

You are welcome to copy, change and share this code, even in an app with another name.
The original work still belongs to its author, **Md Yeamin Talukder**.

If you share a copy or a modified version, the Apache-2.0 licence requires you to:
- include the [LICENSE](LICENSE) file,
- keep the copyright line and the credit in the [NOTICE](NOTICE) file,
- clearly mark the files you changed.

The Bangla and Banglish next-word models also require credit under their own licences
(see `suggestion-engine/src/main/resources/lm/NOTICE.txt`).

Please also add this line to your README, About screen and website:

> Based on [Jolpai Keyboard](https://github.com/Yeamin-Talukder/jolpai-keyboard) by Md Yeamin Talukder

The licence does not give you the Jolpai name or logo for your own app.

<div align="center">
<img src="docs/images/icon-512.png" alt="Jolpai Keyboard app icon: a keyboard with an olive key and a leaf" width="72">
<br>
<sub><b>Jolpai Keyboard</b> · জলপাই কিবোর্ড · open-source Bangla keyboard for Android · Made in Bangladesh 🇧🇩</sub>
</div>
