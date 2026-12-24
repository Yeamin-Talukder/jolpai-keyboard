<div align="center">

<img src="images/banner.png" alt="Jolpai Keyboard: free AI Bangla keyboard for Android, Mac and Windows; Linux coming soon" width="100%">

<p align="center">
<a href="../README.md"><img src="https://img.shields.io/badge/Android-30363d?style=for-the-badge&logo=android&logoColor=white" alt="Android"></a>
<a href="../docs/mac.md"><img src="https://img.shields.io/badge/Mac-30363d?style=for-the-badge&logo=apple&logoColor=white" alt="Mac"></a>
<a href="../docs/windows.md"><img src="https://img.shields.io/badge/Windows-B5C94A?style=for-the-badge&logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZmlsbD0iIzE4MjAwYiIgZD0iTTAgMGgxMS40djExLjRIMHpNMTIuNiAwSDI0djExLjRIMTIuNnpNMCAxMi42aDExLjRWMjRIMHpNMTIuNiAxMi42SDI0VjI0SDEyLjZ6Ii8+PC9zdmc+" alt="Windows (this page)"></a>
<a href="../docs/linux.md"><img src="https://img.shields.io/badge/Linux%20%C2%B7%20soon-30363d?style=for-the-badge&logo=linux&logoColor=white" alt="Linux (coming soon)"></a>
</p>

# Jolpai for Windows: Free AI Bangla Keyboard for PC (Avro Phonetic and Bijoy-style)

**Type Bangla on your Windows PC or laptop.** Two keyboards in the Windows keyboard list: **Avro phonetic**, with choices ranked by
Jolpai's own on-device Bangla AI model, and a **Bijoy-style** layout. Both type standard Unicode Bangla.
Free, open source, offline, and nothing you type leaves your PC.

[![Download for Windows: .exe, 10 MB](https://img.shields.io/badge/Download%20for%20Windows-.exe%20·%2010%20MB-B5C94A?style=for-the-badge&logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZmlsbD0id2hpdGUiIGQ9Ik0wIDBoMTEuNHYxMS40SDB6TTEyLjYgMEgyNHYxMS40SDEyLjZ6TTAgMTIuNmgxMS40VjI0SDB6TTEyLjYgMTIuNkgyNFYyNEgxMi42eiIvPjwvc3ZnPg==)](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/windows-v0.1.1/Jolpai-0.1.1-Setup.exe)

Windows 10 or 11, 64-bit · Intel and AMD · test release 0.1.1 · [Windows website](https://yeamin-talukder.github.io/jolpai-keyboard/pc/) · [all releases](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases)

</div>

---

> **This is an early test release.** So far it has only been checked automatically, in basic text boxes on Windows Server 2025. It is made to
> work in every app, but Word, browsers and chat apps haven't been tested yet. If something goes wrong, please [open an issue](https://github.com/Yeamin-Talukder/jolpai-keyboard/issues/new).

<p align="center"><img src="../website/images/windows-keyboards.png" alt="The Jolpai window on Windows, Keyboards page: both keyboards, AI ranking, the list of choices, learning and text size" width="720"></p>

## The two keyboards

**Jolpai Avro** (অ in the taskbar): type how a word sounds, in English letters.

- `ami banglay likhi` → আমি বাংলায় লিখি
- A list of dictionary words follows your typing. **Space** types the highlighted one, and **Enter** types it without a space.
  **1** to **9** type the choice with that number, **↑ ↓** or **Tab** move to another, or click one. **Esc** keeps what you typed in English.
- Jolpai's Bangla AI model reads the sentence so far and puts the likeliest word first.
- A word you pick is already highlighted next time, learned on your PC only.

**Jolpai Bijoy-style** (ক in the taskbar): the classic Bijoy key arrangement and typing order, in Unicode.

- ি ে ৈ are typed before their letter, and reph after it, as you're used to.
- `g` joins letters into conjuncts: `jgN` → ক্ষ.
- `gfmfv cnfbfv hfQVf` → আমার সোনার বাংলা
- The Jolpai window has a key chart. New to Bijoy? Learn it on [Jolpai Typing](https://yeamin-talukder.github.io/jolpai-typing/).

<p align="center"><img src="../website/images/windows-bijoy.png" alt="The Bijoy-style key chart in the Jolpai window on Windows" width="720"></p>

Keep both and switch with **Windows + Space**, or keep only the one you use.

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

On 9,579 test words, the first choice was the right one **61.5%** of the time with the AI, up from 57.5% without it. Everything runs on your PC,
with no internet, and you can turn the AI off in the Jolpai window.

## Install

1. [Download `Jolpai-0.1.1-Setup.exe`](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/windows-v0.1.1/Jolpai-0.1.1-Setup.exe) and open it.
2. **Allow it the first time.** The installer isn't signed yet, so Windows may show *"Windows protected your PC"*:
   click **More info**, then **Run anyway**.
3. Allow it to make changes and follow the steps. It needs administrator permission because Windows loads a keyboard into every app.
4. Press **Windows + Space** and pick **Jolpai Avro** or **Jolpai Bijoy-style**.
   If an app that was already open doesn't type Bangla, close it and open it again.

To check the download, compare its SHA-256: `9a3ddb5dee6d0dddb86242fcf2a11b666532b8f3f04dc015b02d8599b3fa1c8d`

## At a glance

| | |
|---|---|
| **Version** | 0.1.1 ([test release](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/tag/windows-v0.1.1)) |
| **Download** | 10 MB installer; about 20 MB installed |
| **Needs** | Windows 10 (version 1607 or later) or Windows 11, 64-bit, Intel or AMD. Not Windows on ARM |
| **Keyboards** | Jolpai Avro (phonetic) and Jolpai Bijoy-style, both Unicode |
| **AI** | Jolpai's own on-device Bangla next-word model ranks Avro's choices |
| **Privacy** | Offline. No account, analytics or ads; learned words stay in a file in your account |
| **Price and licence** | Free, open source, Apache License 2.0 |

## Update or uninstall

- **Update:** download the new installer and run it. Windows may ask you to restart.
- **Uninstall:** **Settings → Apps**, then **Jolpai Keyboard → Uninstall**. Your learned words stay in `%LOCALAPPDATA%\Jolpai`; delete that folder to remove them too.

## FAQ

**How do I type Bangla on a Windows PC?**
Install a Bangla keyboard such as Jolpai for Windows, then press **Windows + Space** to choose it. With Jolpai Avro you type how a word
sounds in English letters (`ami` → আমি); with Jolpai Bijoy-style you type on the Bijoy key arrangement. Either way the text is standard Unicode Bangla.

**Why does Windows say it protected my PC?**
Windows shows that for new installers without a paid signing certificate, and Jolpai doesn't have one yet. Its full source is public, and
each release lists the installer's SHA-256 checksum. Click **More info**, then **Run anyway**.

**Does it work in Word, Chrome and Messenger?**
It is a real Windows input method (Text Services Framework), so it is made to work wherever you can type. This first release has only been
tested in basic text boxes, so please report any app where it doesn't work.

**Does it have English or Banglish suggestions like the Android keyboard?**
No. Jolpai for Windows is Bangla only, with the Bangla AI model. Use your own English keyboard alongside it.

**Is this the official Avro or Bijoy keyboard?**
No. Jolpai is a separate project. Jolpai Avro uses Avro-style phonetic typing, and Jolpai Bijoy-style follows the Bijoy key arrangement and
types standard Unicode Bangla. Bijoy is a trademark of its owner, and Jolpai is not affiliated with it.

**Does Jolpai send what I type anywhere?**
No. The dictionary and the AI model run on your PC. In password boxes, keys are typed as they are and never reach Jolpai's engine.

## 🇧🇩 বাংলায়

**জলপাই ফর উইন্ডোজ** দিয়ে উইন্ডোজ পিসি বা ল্যাপটপে বাংলা লিখুন। দুটি কিবোর্ড: **অভ্র ফোনেটিক**, যার শব্দের তালিকা সাজায় জলপাইয়ের নিজস্ব
বাংলা এআই, আর **বিজয়-ধাঁচের** লেআউট। সম্পূর্ণ ফ্রি, ওপেন সোর্স আর অফলাইন; আপনি যা লেখেন তা কোথাও পাঠানো হয় না।

- **ইনস্টল:** [ডাউনলোড করে](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/download/windows-v0.1.1/Jolpai-0.1.1-Setup.exe) খুলুন। উইন্ডোজ সতর্ক করলে **More info**, তারপর **Run anyway** চাপুন। ইনস্টল হলে **Windows + Space** চেপে **Jolpai Avro** বা **Jolpai Bijoy-style** বেছে নিন।
- **অভ্র:** `ami banglay likhi` লিখলে হয় আমি বাংলায় লিখি।
- **বিজয়:** বিজয়ের মতো করেই লিখুন (ি ে ৈ আগে, রেফ পরে); লেখা হয় ইউনিকোডে।
- **এটি পরীক্ষামূলক সংস্করণ।** কোনো অ্যাপে সমস্যা হলে [আমাদের জানান](https://github.com/Yeamin-Talukder/jolpai-keyboard/issues/new)।

## For developers

Jolpai for Windows runs the same Kotlin engine as the Android keyboard, compiled to native code with Kotlin Multiplatform, with a
C++ (Text Services Framework) layer. How it's built, and how to build the installer yourself: [desktop/README.md](../desktop/README.md#windows).
