<div align="center">

<img src="images/banner.png" alt="Jolpai Keyboard: free AI Bangla keyboard for Android, Mac, Windows and Linux" width="100%">

<p align="center">
<a href="../README.md"><img src="https://img.shields.io/badge/Android-30363d?style=for-the-badge&logo=android&logoColor=white" alt="Android"></a>
<a href="../docs/mac.md"><img src="https://img.shields.io/badge/Mac-30363d?style=for-the-badge&logo=apple&logoColor=white" alt="Mac"></a>
<a href="../docs/windows.md"><img src="https://img.shields.io/badge/Windows-30363d?style=for-the-badge&logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZmlsbD0id2hpdGUiIGQ9Ik0wIDBoMTEuNHYxMS40SDB6TTEyLjYgMEgyNHYxMS40SDEyLjZ6TTAgMTIuNmgxMS40VjI0SDB6TTEyLjYgMTIuNkgyNFYyNEgxMi42eiIvPjwvc3ZnPg==" alt="Windows"></a>
<a href="../docs/linux.md"><img src="https://img.shields.io/badge/Linux-B5C94A?style=for-the-badge&logo=linux&logoColor=18200b" alt="Linux (this page)"></a>
</p>

# Jolpai for Linux: Free AI Bangla Keyboard (Avro Phonetic and Bijoy-style)

**Type Bangla on Ubuntu, Debian and Fedora.** Two keyboards for IBus and Fcitx5: **Avro phonetic**, with choices ranked by
Jolpai's own on-device Bangla AI model, and a **Bijoy-style** layout. Both type standard Unicode Bangla.
Free, open source, offline, and nothing you type leaves your computer.

[![Ubuntu, Debian: .deb · 8 MB](https://img.shields.io/badge/Ubuntu%2C%20Debian-.deb%20·%208%20MB-B5C94A?style=for-the-badge&logo=linux&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai_0.1.0_amd64.deb)
[![Fedora: .rpm · 8 MB](https://img.shields.io/badge/Fedora-.rpm%20·%208%20MB-B5C94A?style=for-the-badge&logo=linux&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai-0.1.0-1.x86_64.rpm)

Intel and AMD above · [ARM .deb](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai_0.1.0_arm64.deb) · [ARM .rpm](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai-0.1.0-1.aarch64.rpm) · test release 0.1.0 · [Linux website](https://yeamin-talukder.github.io/jolpai-keyboard/linux/) · [all releases](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/)

</div>

---

> **This is an early test release.** So far it has only been checked automatically, in basic text boxes on Ubuntu 24.04 and Fedora 43. It
> hasn't been tried on a full desktop, on Wayland, or in browsers and office apps. If something goes wrong, please
> [open an issue](https://github.com/Yeamin-Talukder/jolpai-keyboard/issues/new).

<p align="center"><img src="../website/images/linux-keyboards.png" alt="The Jolpai window on Linux, Keyboards page: both keyboards, AI ranking, the list of choices and learning" width="720"></p>

## The two keyboards

**Jolpai Avro** (অ): type how a word sounds, in English letters.

- `ami banglay likhi` → আমি বাংলায় লিখি
- **Space** types the highlighted choice, and **Enter** types it without a space. **1** to **9** type the choice with that number,
  **↑ ↓** move to another. **Esc** keeps what you typed in English.
- Jolpai's Bangla AI model reads the sentence so far and puts the likeliest word first.
- A word you pick is already highlighted next time, learned on your computer only.

**Jolpai Bijoy-style** (ক): the classic Bijoy key arrangement and typing order, in Unicode.

- ি ে ৈ are typed before their letter, and reph after it, as you're used to.
- `g` joins letters into conjuncts: `jgN` → ক্ষ.
- `gfmfv cnfbfv hfQVf` → আমার সোনার বাংলা
- The Jolpai window has a key chart. New to Bijoy? Learn it on [Jolpai Typing](https://yeamin-talukder.github.io/jolpai-typing/).

<p align="center"><img src="../website/images/linux-bijoy.png" alt="The Bijoy-style key chart in the Jolpai window on Linux" width="720"></p>

## AI suggestions that read your sentence

Many Bangla words are typed with the same letters. Jolpai combines its dictionary, on-device AI and the words you've picked before to put the
right one first:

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

On 9,579 test words, the first choice was the right one **61.5%** of the time with the AI, up from 57.5% without it. Everything runs on your computer,
with no internet, and you can turn the AI off in the Jolpai window.

## Install
1. Download the package for your system: [.deb for Ubuntu and Debian](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai_0.1.0_amd64.deb) or [.rpm for Fedora](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai-0.1.0-1.x86_64.rpm). For ARM computers: [ARM .deb](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai_0.1.0_arm64.deb) · [ARM .rpm](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/linux-v0.1.0/jolpai-0.1.0-1.aarch64.rpm).
2. In a terminal, in the folder you downloaded it to, run `sudo apt install ./jolpai_0.1.0_amd64.deb`, or on Fedora
   `sudo dnf install ./jolpai-0.1.0-1.x86_64.rpm`.
3. Open **Jolpai** from the app menu and press **Turn on**. If it isn't in your keyboard menu yet, sign out and back in.
4. Press **Super + Space** (IBus) or **Ctrl + Space** (Fcitx5) and pick **Jolpai Avro** or **Jolpai Bijoy-style**.

To check a download, compare its SHA-256 with the one in the [release notes](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/tag/linux-v0.1.0).

## At a glance

| | |
|---|---|
| **Version** | 0.1.0 ([test release](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/tag/linux-v0.1.0)) |
| **Download** | 8 MB package, .deb or .rpm; about 20 MB installed |
| **Needs** | Ubuntu 22.04, Debian 12, Fedora or newer, with IBus or Fcitx5; 64-bit Intel, AMD or ARM |
| **Keyboards** | Jolpai Avro (phonetic) and Jolpai Bijoy-style, both Unicode |
| **AI** | Jolpai's own on-device Bangla next-word model ranks Avro's choices |
| **Privacy** | Offline. No account, analytics or ads; learned words stay in a file in your account |
| **Price and licence** | Free, open source, Apache License 2.0 |

## Update or uninstall

- **Update:** install the newer package the same way. Jolpai doesn't update by itself yet.
- **Uninstall:** `sudo apt remove jolpai`, or `sudo dnf remove jolpai` on Fedora. Your learned words stay in `~/.local/share/jolpai` and
  your settings in `~/.config/jolpai`; delete those folders to remove them too.

## FAQ

**IBus or Fcitx5?**
Either. They are the programs Linux uses for typing other languages, and Jolpai's package has keyboards for both. The Jolpai window finds the one you have.

**I installed it, but I can't find the keyboard.**
Open **Jolpai** from the app menu and press **Turn on**. If it still isn't in your keyboard menu, sign out and back in.

**Does it work in Firefox, LibreOffice and chat apps?**
It is made to work wherever you can type, but this first release has only been tested in basic text boxes. Please report any app where it doesn't work.

**Is this the official Avro or Bijoy keyboard?**
No. Jolpai is a separate project. Bijoy is a trademark of its owner, and Jolpai is not affiliated with it.

## 🇧🇩 বাংলায়

**জলপাই ফর লিনাক্স** দিয়ে উবুন্টু, ডেবিয়ান আর ফেডোরায় বাংলা লিখুন, **অভ্র ফোনেটিক** বা **বিজয়-ধাঁচের** কিবোর্ডে, জলপাইয়ের নিজস্ব বাংলা এআই দিয়ে।
সম্পূর্ণ ফ্রি, ওপেন সোর্স আর অফলাইন; আপনি যা লেখেন তা কোথাও পাঠানো হয় না।

- **ইনস্টল:** ওপরের প্যাকেজ ডাউনলোড করে ইনস্টল করুন, অ্যাপের তালিকা থেকে **Jolpai** খুলে **Turn on** চাপুন। এবার **Super + Space** (Fcitx5 হলে **Ctrl + Space**) চেপে জলপাই বেছে নিন।
- **এটি পরীক্ষামূলক সংস্করণ।** কোনো অ্যাপে সমস্যা হলে [আমাদের জানান](https://github.com/Yeamin-Talukder/jolpai-keyboard/issues/new)।

## For developers

How it's built, and how to build the packages yourself: [desktop/README.md](../desktop/README.md#linux).
