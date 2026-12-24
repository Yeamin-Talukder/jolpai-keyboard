<div align="center">

<img src="../website/images/mac-preview.png" alt="Jolpai for Mac (জলপাই — ম্যাকের বাংলা কিবোর্ড): free Bangla keyboard for macOS with its own Bangla AI model, Avro phonetic and Bijoy-style, for macOS 12+ on Apple silicon and Intel" width="100%">

<p align="center">
<a href="../README.md"><img src="https://img.shields.io/badge/Android-30363d?style=for-the-badge&logo=android&logoColor=white" alt="Android"></a>
<a href="../docs/mac.md"><img src="https://img.shields.io/badge/Mac-B5C94A?style=for-the-badge&logo=apple&logoColor=18200b" alt="Mac (this page)"></a>
<a href="../docs/windows.md"><img src="https://img.shields.io/badge/Windows-30363d?style=for-the-badge&logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZmlsbD0id2hpdGUiIGQ9Ik0wIDBoMTEuNHYxMS40SDB6TTEyLjYgMEgyNHYxMS40SDEyLjZ6TTAgMTIuNmgxMS40VjI0SDB6TTEyLjYgMTIuNkgyNFYyNEgxMi42eiIvPjwvc3ZnPg==" alt="Windows"></a>
<a href="../docs/linux.md"><img src="https://img.shields.io/badge/Linux%20%C2%B7%20soon-30363d?style=for-the-badge&logo=linux&logoColor=white" alt="Linux (coming soon)"></a>
</p>

# Jolpai for Mac: Free Bangla Keyboard for macOS (Avro Phonetic and Bijoy-style)

**Type Bangla in every Mac app.** Two keyboards in your Mac's input menu: **Avro phonetic**, with choices ranked by
Jolpai's own on-device Bangla AI model, and a **Bijoy-style** layout. Both type standard Unicode Bangla.
Free, open source, offline, and nothing you type leaves your Mac.

[![Download for Mac: .dmg, 11 MB](https://img.shields.io/badge/Download%20for%20Mac-.dmg%20·%2011%20MB-B5C94A?style=for-the-badge&logo=apple&logoColor=white)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/mac-v0.1.1/Jolpai-0.1.1.dmg)

macOS 12 or newer · Apple silicon (M1 to M5) and Intel · test release 0.1.1 · [Mac website](https://yeamin-talukder.github.io/jolpai-keyboard/mac/) · [all releases](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases)

</div>

---

## The two keyboards

**Jolpai Avro** (অ in the menu bar): type how a word sounds, in English letters.

- `ami banglay likhi` → আমি বাংলায় লিখি
- A list of dictionary words follows your typing. **Space** types the first one, **↑ ↓** or a **number** picks another,
  **Esc** keeps what you typed in English.
- Jolpai's Bangla AI model reads the sentence so far and puts the likeliest word first.
- A word you pick is already highlighted next time, learned on your Mac only.

**Jolpai Bijoy-style** (ক in the menu bar): the classic Bijoy key arrangement and typing order, in Unicode.

- ি ে ৈ are typed before their letter, and reph after it, as you're used to.
- `g` joins letters into conjuncts: `jgN` → ক্ষ.
- `gfmfv cnfbfv hfQVf` → আমার সোনার বাংলা
- The app has a key chart with a box to try it out. New to Bijoy? Learn it on [Jolpai Typing](https://yeamin-talukder.github.io/jolpai-typing/).

Keep both and switch with **Control-Space** or **🌐**, or keep only the one you use.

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

On 9,579 test words, the first choice was the right one **61.5%** of the time with the AI, up from 57.5% without it. Everything runs on your Mac,
with no internet, and you can turn the AI off in the Jolpai window.

## Install (about two minutes)

No password and no Terminal: Jolpai installs itself for your account.

1. [Download `Jolpai-0.1.1.dmg`](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/mac-v0.1.1/Jolpai-0.1.1.dmg), open it, and double-click **Jolpai.app** inside. You don't need to drag it to Applications.
2. **Allow it the first time.** Jolpai isn't signed with a paid Apple Developer ID, so macOS says it can't check the app.
   Open **System Settings → Privacy & Security**, scroll to the message about Jolpai, click **Open Anyway**, then open Jolpai again.
3. Click **Install**. Jolpai copies itself into your account's input methods and turns on both keyboards.
4. **Log out and back in, once.** macOS only finds a new keyboard after a logout; the installer has a **Log Out** button.
   If a keyboard is still missing: **System Settings → Keyboard → Text Input → Edit… → + → Bangla → Jolpai Avro** or **Jolpai Bijoy-style** → **Add**.
5. Pick Jolpai from the input menu in the menu bar (অ for Avro, ক for Bijoy-style) and type in any app.

## At a glance

| | |
|---|---|
| **Version** | 0.1.1 (test release) |
| **Download** | 11 MB disk image; about 21 MB installed |
| **Needs** | macOS 12 Monterey or newer, Apple silicon (M1 to M5; tested on M1 and M5) or Intel |
| **Keyboards** | Jolpai Avro (phonetic) and Jolpai Bijoy-style, both Unicode |
| **AI** | Jolpai's own on-device Bangla next-word model ranks Avro's choices |
| **Works in** | Every app: Notes, Pages, Word, browsers, chat and email |
| **Privacy** | Offline. No account, analytics or ads; learned words stay in a file in your account |
| **Price and licence** | Free, open source, Apache License 2.0 |

## Update or uninstall

- **Update:** download the new disk image and open Jolpai.app from it; it offers to install itself in place of the old one.
- **Uninstall:** remove Jolpai in **System Settings → Keyboard → Text Input → Edit…**, then delete `Jolpai.app` from
  `~/Library/Input Methods` (in Finder: **Go → Go to Folder…**) and log out.

## FAQ

**How do I type Bangla on a Mac?**
Install a Bangla input method such as Jolpai for Mac, then choose it from the input menu in the menu bar. With Jolpai Avro you type
how a word sounds in English letters (`ami` → আমি); with Jolpai Bijoy-style you type on the Bijoy key arrangement. Either way the text
is standard Unicode Bangla, so it works in every app, document and website.

**Why does macOS say it can't check Jolpai?**
Apps from outside the App Store need a paid Apple Developer ID to skip that check, and Jolpai doesn't have one yet. Its full source is
public, and each release lists the disk image's SHA-256 checksum. Allow it once in System Settings → Privacy & Security → Open Anyway.

**Why do I need to log out after installing?**
macOS reads the list of input methods when you log in, so a new keyboard appears only after logging out and back in. You do this once.

**How do I switch between Avro and Bijoy-style?**
Choose one from the input menu in the menu bar, or press **Control-Space** (or 🌐) to go back to the previous keyboard. The Keyboards page
in the Jolpai app has a **Use Now** button for each.

**Does it have English or Banglish suggestions like the Android keyboard?**
No. Jolpai for Mac is Bangla only, with the Bangla AI model. Use your Mac's own English keyboard alongside it.

**Is this the official Bijoy keyboard?**
No. Jolpai Bijoy-style follows the Bijoy key arrangement and typing order and types standard Unicode Bangla. Bijoy is a trademark of its
owner, and Jolpai is not affiliated with it.

**Does Jolpai send what I type anywhere?**
No. The dictionary and the AI model run on your Mac. Jolpai has no account, analytics or ads, and makes no network connections.

## 🇧🇩 বাংলায়

**জলপাই ফর ম্যাক** দিয়ে ম্যাকের যেকোনো অ্যাপে বাংলা লিখুন। দুটি কিবোর্ড: **অভ্র ফোনেটিক**, যার শব্দের তালিকা সাজায় জলপাইয়ের নিজস্ব
বাংলা এআই, আর **বিজয়-ধাঁচের** লেআউট। সম্পূর্ণ ফ্রি, ওপেন সোর্স আর অফলাইন; আপনি যা লেখেন তা কোথাও পাঠানো হয় না।

- **ইনস্টল:** [ডাউনলোড করে](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/mac-v0.1.1/Jolpai-0.1.1.dmg) **Install** চাপুন, একবার লগ আউট করে আবার লগ ইন করুন। তারপর মেনু বারের ইনপুট মেনু থেকে **Jolpai Avro** বা **Jolpai Bijoy-style** বেছে নিন।
- **অভ্র:** `ami banglay likhi` লিখলে হয় আমি বাংলায় লিখি।
- **বিজয়:** বিজয়ের মতো করেই লিখুন (ি ে ৈ আগে, রেফ পরে); লেখা হয় ইউনিকোডে।

## For developers

Jolpai for Mac runs the same Kotlin engine as the Android keyboard, compiled to native code with Kotlin Multiplatform, with a thin
Swift (InputMethodKit) layer. How it's built, and how to build the app and the .dmg yourself: [desktop/README.md](../desktop/README.md).

Found a problem? [Open an issue](https://github.com/Yeamin-Talukder/jolpai-keyboard/issues/new).
