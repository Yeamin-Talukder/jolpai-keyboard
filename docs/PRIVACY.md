# Jolpai Keyboard — Privacy policy

Last updated: 2026-12-25

Jolpai is a keyboard. A keyboard can see everything you type, so Jolpai is built to keep that
on your phone. This page explains exactly what it stores, what it sends, and how to control it.

## What Jolpai stores on your phone
| Data | Why | Where | Your control |
|---|---|---|---|
| Words you type and which word usually follows which | Better suggestions and next-word predictions | App database on the phone | Settings → Privacy: turn off "Learn from my typing" or "Clear learned data" |
| Your Avro choices (e.g. you picked ভালোবাসি for "bhalobashi") | Show your choice first next time | App database | Cleared with learned data |
| One average tap position per key (how far from each key's centre you usually touch it) | Predictive touch: adjust key edges to how you type | Private preferences file, left out of cloud backup and device transfer | Typing & gestures: turn off "Learn my touch" or "Reset learned touch". Never learned in password or private fields; the letters you type are not stored |
| Personal dictionary | Words you added on purpose | App database | Edit in Personal dictionary |
| The text you just copied, for the paste chip above the keys (on unless you turn it off; works without clipboard history) | Paste it, or the code, phone number, link or email address in it, with one tap | Memory only, for up to a minute; never saved. Not shown in password fields, or when the copying app marks it sensitive | Settings → Clipboard: turn off "Suggest copied text", or hold the chip to hide one copy |
| Text you select that is a phone number, link or email address | Offer to call, message, open or write to it | Not stored. Looked at on the phone; it goes to the other app only when you tap | Settings → Clipboard: turn off "Actions for selected text" |
| Pictures of emoji you sent as stickers | Send them again at once | The app's cache, which Android may clear | Clear the app's cache |
| Clipboard history (text, and copies of pictures) | The 📋 clipboard panel | App database and private files | Settings → Clipboard: turn off, set how long items are kept, clear |
| Snippets, custom themes, stickers, settings | Features you set up | App database, settings file, private files | Edit or delete in the app |
| The layout you last used in each app (the app's package name and the layout, up to 100 apps; nothing you typed) | Open each app in the language you use there | Settings file; left out of Jolpai's own backup files, but Android's phone backup (if you use it) includes settings | Languages & layouts: turn off "Remember for each app", which also forgets the apps. Private fields are not remembered |
| Emoji you use | Recent and favourite emoji | App database | — |
| Names from your contacts, only if you turn on "Contact names" (off by default) | Suggest names and leave them uncorrected | Memory only, while the keyboard runs; the list is never saved. A name you type is learned like any other word | Suggestions & spelling → Contact names, or take the permission away in Android settings |

**Never stored:** anything typed in password fields; anything typed in fields that ask
keyboards not to learn (for example incognito browser tabs); copies made in a password field
or marked sensitive by the app (password managers, banking apps on Android 13+). Numbers you type
(card, account, phone numbers) are never learned: only words made of letters are.

**Your password manager's suggestions** (Android 11+) are drawn above the keys by Android and the
password manager. Jolpai gives them a place and a look; it can't read them and doesn't store them.

**Encrypted at rest:** the app database (learned words, clipboard text, snippets, dictionary,
themes) is encrypted with SQLCipher (AES-256), and copied clipboard pictures with AES-GCM. The key
is kept wrapped by a key in the Android Keystore (the phone's secure hardware where available),
which no app or person can read out, so copying Jolpai's files off the phone yields nothing
readable. The key never leaves the phone and is not backed up; uninstalling Jolpai destroys it.

**One-time codes:** a copied 4–8 digit code (an OTP) is deleted from clipboard history one
minute after it was copied, unless you pin it.

## What Jolpai sends over the internet
The version on F-Droid has no offline translation, Gemini Nano proofreading, KLIPY or in-app updates,
so what is said about those below applies only to the version from GitHub.

- **Nothing while you type.** Jolpai has no account, no analytics, no crash reporting service and no ads.
- **GIFs**, only when you open the GIF tab in the emoji panel (you can turn GIF search off in
  Emoji, GIFs & stickers): the app asks KLIPY (built in) for trending GIFs or for the words you
  type into the GIF search box, with your phone's country and a random id made once on this
  phone (not linked to you, your accounts or the device), and downloads the GIF previews and
  the GIFs you pick. When you send a GIF, KLIPY is told which one, so it can rank GIFs better.
  If you add your own GIPHY API key, GIPHY is used instead in the same way. KLIPY's or GIPHY's
  privacy policy applies to those requests. Nothing you type in other apps is sent.
- **Voice typing** uses your phone's speech recognition service (usually Google's). While the
  🎤 panel is listening, your voice goes to that service, which may process it online
  depending on your phone and language. Jolpai does not record or keep audio.
- **Offline translation** (🌐 Translate in the top bar) runs on your phone with Google's ML Kit
  translator: the text you translate never leaves the phone. The Bangla language pack (about
  30 MB) is downloaded from Google once, only when you tap Download (or in Languages & layouts),
  and can be deleted there. When translation is used, the ML Kit library may send Google
  diagnostic data about the library itself (app and phone model, Android version, how long
  translation took, a per-install identifier); it does not send the text.
- **Check for updates** (on the home page), only when you tap it: the app asks GitHub's public
  API for the latest Jolpai release (`api.github.com`). The request carries the app version
  in its User-Agent and, like any web request, your IP address; nothing you type is sent.
  **Update**, only when you tap it, downloads the new APK and its checksum file from the
  GitHub release into the app's cache, checks both and the signing key, and hands the APK to
  Android's installer, which asks you to confirm. The file is deleted afterwards.
  **Report a problem** opens a GitHub issue page in your browser, an email to the developer,
  or your phone's share sheet, with what you wrote and (unless you turn it off) your phone,
  app and settings details filled in; the page shows exactly what is included. Nothing is
  sent until you submit it yourself. Opening the developer's Facebook, Instagram or LinkedIn
  page from there copies the report, so you can paste it.
- **✨ AI proofreading** (Check card, only on phones with Google's on-device AI, Gemini Nano):
  the text is proofread on the phone by Android's AICore system app; it is not sent to a server.
  The AI model is managed and downloaded by AICore when you first use it. The button only
  appears on phones that support it, and only for English text.
- **On-device AI predictions** (next words and phrases, ranking, word choice, emoji by meaning):
  a small next-word model (4.7 MB) is part of the app and runs inside the keyboard on your
  phone. It reads only the sentence you are typing, keeps nothing (it does not learn), and
  nothing is downloaded or sent. Turn it off in Suggestions → On-device AI predictions.
- **Typing stats** are counts only (how many words, corrections, emoji), kept on the phone,
  never counted in password or private fields; reset them under Typing stats.

## Backups
- Android's automatic cloud backup and phone-to-phone transfer **exclude** Jolpai's database
  (typing history, clipboard, personal dictionary, themes) and its clipboard pictures and stickers.
  Settings may be included. They contain no typed text.
- "Backup & restore" in the app writes a file **you** choose where to save. It contains settings,
  personal dictionary, snippets and custom themes, and learned words only if you tick that box.
  It never contains clipboard history, pictures or your GIPHY key.

## Permissions
- **Microphone:** only for voice typing; asked for in the app with an explanation.
- **Contacts:** only for "Contact names", asked for when you turn it on. Jolpai reads names only, never numbers or email addresses, and sends nothing anywhere.
- **Internet:** only for GIFs (when the GIF tab is open), downloading the offline translation pack, and checking for and downloading updates, each only when you ask.
- **Install apps** (`REQUEST_INSTALL_PACKAGES`): only to install Jolpai's own update when you tap Update. Android asks you once to allow it for Jolpai, and asks you to confirm every install.
- **Vibration:** for the key-press vibration strength setting.

## Deleting everything
Clear learned data and clipboard history in the app, or uninstall Jolpai: Android deletes all
of its data.

## The website
The sections above are about the app. The website has no ads, no analytics and no cookies.
When you open it, your browser contacts:
- **GitHub**, which hosts the site (GitHub Pages) and, on some pages, is asked for the latest
  release and the star and download numbers. A copy of the star number may be kept in your
  browser for a short while so it is not asked for again.
- **Google Fonts**, for the lettering.
- **The live visitor count**, a small program of ours on Cloudflare
  ([source](https://github.com/Yeamin-Talukder/jolpai-keyboard/tree/main/presence)). While a
  page is in view, your browser keeps one connection open to it so the header can show how many
  people are on the site. The connection carries what any web request does, including your IP
  address and browser type. No cookie or id is set, nothing you do on the page is sent, and the
  program stores nothing. Cloudflare handles the connection under its own privacy policy.

## Contact
This is a personal project. Questions about privacy can be raised with the developer.
