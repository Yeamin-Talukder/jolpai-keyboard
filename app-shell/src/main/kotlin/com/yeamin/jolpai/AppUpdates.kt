package com.yeamin.jolpai

import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

/** Where Jolpai lives on GitHub. Updates, bug reports and sharing all point here. */
object JolpaiLinks {
    const val DEVELOPER_NAME = "Md Yeamin Talukder"
    const val DEVELOPER_GITHUB = "https://github.com/Yeamin-Talukder"
    const val SUPPORT_EMAIL = "mdyeamen611@gmail.com"
    const val DEVELOPER_FACEBOOK = "https://www.facebook.com/2.YH.am.IN"
    const val DEVELOPER_INSTAGRAM = "https://www.instagram.com/yh_am_in/"
    const val DEVELOPER_LINKEDIN = "https://www.linkedin.com/in/yh-am-in/"
    const val DEVELOPER_WEBSITE = "https://yh-am-in.netlify.app/"
    const val REPO = "https://github.com/Yeamin-Talukder/jolpai-keyboard"
    const val RELEASES = "$REPO/releases"
    const val LATEST_RELEASE = "$REPO/releases/latest"
    const val F_DROID = "https://f-droid.org/packages/com.yeamin.jolpai/"
    const val NEW_ISSUE = "$REPO/issues/new"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/Yeamin-Talukder/jolpai-keyboard/releases/latest"
}

/**
 * One release in the in-app changelog ("What's new"). [date] is null for work that is built but
 * not released yet. Every release needs its entry here (with the same changes as
 * docs/release-notes): a test fails, and so does the release, until the versionName has one.
 */
data class ChangelogRelease(val version: String, val date: String?, val changes: List<String>) {
    val released: Boolean get() = date != null
}

object Changelog {
    /** Newest first. */
    val RELEASES: List<ChangelogRelease> = listOf(
        ChangelogRelease(
            "0.18.0", "29 Dec 2026",
            listOf(
                "An easier home page: What's new and Check for updates are on the first screen, with your current theme and short descriptions",
                "Undo after you pick a theme, use an Easy setup preset or clear learned words",
                "The keyboard preview stays in view on Themes, Size & layout and Easy setup",
                "Themes: one Customise button makes your own version of the theme in use",
                "Search opens the page and points out the setting, and lists common settings before you type",
                "Keyboard height has a Reset button",
                "Smaller titles, bigger choice buttons and shorter descriptions on every page",
            ),
        ),
        ChangelogRelease(
            "0.17.2", "26 Dec 2026",
            listOf(
                "Hold time goes down to 40 ms, in finer steps, for faster corner letters (Typing & gestures)",
                "Report a problem by email: it opens addressed to the developer with your report filled in",
                "Contact the developer on Facebook, Instagram, LinkedIn or the website from Report a problem",
            ),
        ),
        ChangelogRelease(
            "0.17.1", "25 Dec 2026",
            listOf(
                "10 new themes in place of older ones: Black ice, Clear ice, Terracotta, Plum dusk, Butter, Apricot, Cherry blush, Cobalt ink, Marina and Pine & cream",
                "iPhone green redrawn: the iPhone dark look with a green Enter key",
                "If you used a replaced theme, Jolpai moves you to the new one by itself",
                "Clearer keys on dark and festival themes, a stronger Enter key on light ones, and easier-to-read corner symbols on dark glass",
            ),
        ),
        ChangelogRelease(
            "0.17.0", "25 Dec 2026",
            listOf(
                "Swipe typing in English, Banglish and Bangla: slide over a word's letters on the English or Avro keyboard (Typing & gestures → Swipe typing)",
                "Short phrases in the suggestion bar when Jolpai is sure what comes next, in Bangla and English",
                "Emoji that fit the meaning in Bangla and Banglish too, worked out on your phone",
                "Find and replace in your own text, with Undo: in the editing tools, or added to the top bar",
                "Select a phone number, link or email address to call, message, open or write to it",
                "A code, phone number, link or email address in a message you copied gets its own paste button",
                "Amounts in words: 15000 tk offers পনেরো হাজার টাকা",
                "Hold an emoji to send it as a sticker; swipe left and right between emoji categories",
                "Your password manager's suggestions above the keys (Android 11 or newer)",
                "Each app opens with the layout you last used there (Languages & layouts → Remember for each app)",
                "Hold X, C or V with nothing selected to cut, copy or paste over the whole text; with text selected, Shift changes its case and brackets or quotes wrap it",
            ),
        ),
        ChangelogRelease(
            "0.16.12", "21 Dec 2026",
            listOf(
                "The same look on every phone: keys, panels and settings follow the screen's width, so narrow phones no longer get tall, thin keys",
                "Choose what holding Enter does in Custom gestures, and how long to hold (shorter by default), with a new pop sound and vibration",
                "Emoji: 9 per row and 5 rows on screen, a small search button instead of the search bar, no top bar over the panel, smoother scrolling",
                "Clipboard: one slim top row with a proper search icon and Recent · Pinned · Snippets at the right, smoother scrolling",
                "Long suggestions show in full and the suggestion bar scrolls sideways",
                "Clearer corner symbols on English keys",
                "English no longer starts with a capital letter by default (Typing & gestures → Automatic capitals)",
                "Less empty space under the keys with button navigation; the keyboard resizes right after a fold or Display size change; large phone fonts no longer crowd the keys",
            ),
        ),
        ChangelogRelease(
            "0.16.11", "20 Dec 2026",
            listOf(
                "Tapping the same emoji again types it again: Recent no longer reorders under your finger while the panel is open",
                "The emoji category bar jumps to the right section again after you tap an emoji",
            ),
        ),
        ChangelogRelease(
            "0.16.10", "20 Dec 2026",
            listOf(
                "English symbol pages like Ridmik's: Bangla digits in the corner of the digits, corner twins such as ৳ $, * ★ and ( <, and a second page with ৎ, ◂┆▸ and π",
                "Hold a symbol for a group of like characters: currencies, quotes, brackets, arrows, comparisons",
                "The corner symbols on the English letters (a @, s #, … m /) now show in the Jolpai look too",
            ),
        ),
        ChangelogRelease(
            "0.16.9", "19 Dec 2026",
            listOf(
                "Newer emoji on older phones: an emoji your Android is too old to show now appears in the panel and the suggestion bar, with a small dot",
            ),
        ),
        ChangelogRelease(
            "0.16.8", "16 Dec 2026",
            listOf(
                "Festival days: you can change the theme again; the one you pick stays until the festival ends",
                "What's new lists the recent versions again (it had stopped at 0.15.0)",
            ),
        ),
        ChangelogRelease(
            "0.16.7", "14 Dec 2026",
            listOf(
                "A quicker space bar: when you type fast, only the correction is worked out, so there is less waiting",
            ),
        ),
        ChangelogRelease(
            "0.16.6", "13 Dec 2026",
            listOf(
                "What you just copied shows in the suggestion bar for a minute: tap to paste, hold to hide",
                "Contact names in suggestions, if you turn them on (Suggestions & spelling); they stay on your phone",
                "Hold a learned word in the suggestion bar to remove it",
                "Report a problem by email or share, without a GitHub account",
            ),
        ),
        ChangelogRelease(
            "0.16.5", "11 Dec 2026",
            listOf(
                "Every panel that covers the keys has an ABC (কখগ) button at the bottom left to bring the keyboard back",
            ),
        ),
        ChangelogRelease(
            "0.16.4", "11 Dec 2026",
            listOf(
                "Faster typing, especially in busy apps",
            ),
        ),
        ChangelogRelease(
            "0.16.3", "11 Dec 2026",
            listOf(
                "Suggestions show in more places: boxes that ask for none, and email boxes",
                "Emoji or clipboard search closes when you move to another box, and a half-typed Avro word no longer carries over",
            ),
        ),
        ChangelogRelease(
            "0.16.2", "9 Dec 2026",
            listOf(
                "Search settings from the top of the home page, in English, বাংলা or Banglish, even with a typo",
            ),
        ),
        ChangelogRelease(
            "0.16.1", "9 Dec 2026",
            listOf(
                "Vibration on key press works on phones where it did nothing",
                "জাতীয়: the corner letter on the ৃ key is now ঐ, as on Ridmik",
            ),
        ),
        ChangelogRelease(
            "0.16.0", "9 Dec 2026",
            listOf(
                "52 new glass themes, including iPhone and Liquid glass",
                "Language button: swipe for the next layout, hold and slide to pick, double-tap to go back",
                "Learn gestures: short lessons with a practice pad",
                "Turn the English, Bangla and Banglish AI models on or off separately",
                "Up to three emoji in the suggestion bar, for Bangla and Banglish words too",
                "Suggestions in Instagram chats and Facebook Lite search; a download about 10 MB smaller",
            ),
        ),
        ChangelogRelease(
            "0.15.0", "26 Nov 2026",
            listOf(
                "Jolpai's own on-device AI for Bangla: better next words, and Avro picks the right word more often",
                "Banglish on the English keyboard: valob → valobashi in your own spelling, no autocorrect into English, Banglish next words",
                "The app speaks Bangla: tap বাংলা at the top of the home page (English | বাংলা)",
                "Simpler settings: big tiles for what you change most, shorter descriptions, quick choice chips",
                "Try the keyboard from any page with the floating keyboard button",
                "Number and phone boxes open the number pad, also in apps where they didn't before",
                "GIFs built in, no key needed (powered by KLIPY): trending, quick topics, moving previews",
                "New emoji panel: Emoji, GIF, Stickers and Kaomoji always in the bottom bar; search shows live results above the keys",
                "Themes page: a grid of theme cards with the filters pinned at the top",
            ),
        ),
        ChangelogRelease(
            "0.14.1", "21 Nov 2026",
            listOf(
                "Number pad in any text box: tap 123 in the top bar (or hold ?123); tap again or ABC for the letters",
                "\"Number pad\" is also a gesture action, and the 123 button stays in password fields for PINs",
            ),
        ),
        ChangelogRelease(
            "0.14.0", "21 Nov 2026",
            listOf(
                "A friendly welcome on first start, and Typing → Quick setup: \"Set up like my old keyboard\" (Ridmik or Gboard)",
                "Three styles: Classic (like Ridmik: slide the space bar to change language, symbol hints), Simple (like Gboard) and Modern",
                "জাতীয় types exactly like Ridmik; turn on \"Fix vowel signs automatically\" in Typing & gestures if you liked the old tidying",
                "Spelling check: Bangla in English letters is left alone, জাতীয় typed key by key is understood, fixes in the জাতীয় strip, more English mix-ups caught",
                "143 themes in groups: Chameleon (the colour of the app you're in), cool dark, ambient glows, time of day, key-press effects and bouncy keys",
                "30 key fonts, a different one for Bangla and English, or your own font file; no dotted circle on vowel-sign keys",
                "Tap 😊 or 📋 again to close it; Undo and Redo work in every app (swipe the top bar)",
                "Translate and Check stay readable on every theme, and an edited Chameleon or time-of-day theme keeps changing by itself",
                "🐞 Report a bug from the home screen: opens a GitHub issue filled in with your phone's details",
            ),
        ),
        ChangelogRelease(
            "0.13.3", "17 Nov 2026",
            listOf(
                "The keyboard chooser lists your keyboards on vivo (OriginOS 6) instead of opening empty",
                "A \"List empty? Set it in keyboard settings\" link under Choose keyboard",
            ),
        ),
        ChangelogRelease(
            "0.13.2", "17 Nov 2026",
            listOf(
                "Choose keyboard works on phones that block the keyboard chooser (seen on vivo OriginOS): Jolpai opens the keyboard settings instead",
                "Settings buttons (install permission, keyboard settings, microphone permission) fall back to other settings pages on phones that leave a page out, instead of doing nothing",
            ),
        ),
        ChangelogRelease(
            "0.13.1", "16 Nov 2026",
            listOf(
                "No more empty band under the keyboard on Android 14 and older phones (seen on Xiaomi HyperOS): the keys sit right on the system bar",
                "On those phones the bar under the keyboard takes the keyboard's colour instead of plain black",
                "Landscape: the keys, the floating keyboard and the voice pill stay clear of the camera cutout and a side navigation bar",
            ),
        ),
        ChangelogRelease(
            "0.13.0", "16 Nov 2026",
            listOf(
                "A new logo: a keyboard with an olive as the lit key and a leaf, on an olive tile (shared with Jolpai Type), with a themed-icon version",
                "A launch animation on Android 12+: the mark pops in, the leaf grows and waves, the keys tap and the olive key is pressed",
                "The logo on the About page is alive: keys tap, the leaf sways (still when animations are off)",
            ),
        ),
        ChangelogRelease(
            "0.12.0", "14 Nov 2026",
            listOf(
                "Hold Enter for emoji (optional, Typing & gestures): a tap still sends or starts a new line",
                "Hold Enter and slide to select text, a letter at a time sideways or whole lines up and down; let go and it stays selected for copy or cut (optional, off in password fields)",
                "The space-bar trackpad now ticks with every cursor step, with a clearer haptic for all cursor slides",
                "Choose where emoji and clipboard open: above the keyboard, or in place of the keys (Toolbar & panels)",
            ),
        ),
        ChangelogRelease(
            "0.11.0", "9 Nov 2026",
            listOf(
                "On-device AI for English: the next word from your whole sentence, smarter suggestions and autocorrect (\"i want to takl\" → talk), emoji by meaning (good night → 😴), and Check catches their/there and its/it's. Runs only on your phone",
                "Bangla next words from the very first word, ranked from 91 million words of open Bangla text (কেমন → আছেন), using the last one or two words",
                "Jolpai learns your phrases (the word after one word and after two), and old habits fade so new ones take over; learned data is kept on update",
                "New প্রভাত (Probhat) layout: turn it on in Languages & layouts",
                "Vowel-sign keys (া ি ে ু ্ …) are clean and centred, with no dotted circle",
                "Festival themes, snippet packs (everyday messages, Islamic greetings), date and Bangla calendar snippets, and Unicode text styles",
            ),
        ),
        ChangelogRelease(
            "0.10.1", "7 Nov 2026",
            listOf(
                "Check for updates works even when GitHub's hourly limit is used up (it said \"Couldn't reach GitHub\" before)",
                "Clearer messages when an update can't be checked or downloaded",
            ),
        ),
        ChangelogRelease(
            "0.10.0", "7 Nov 2026",
            listOf(
                "Update right inside Jolpai: About → Update downloads the new version with a progress ring (percent, size, speed, time left) and installs it after Android's confirmation",
                "Every download is checked before it installs: the checksum must match the release, and it must be Jolpai, newer, and signed with the same key",
            ),
        ),
        ChangelogRelease(
            "0.9.0", "7 Nov 2026",
            listOf(
                "Check offers the fix plus up to 2 other likely words to tap, ranked by what you usually type; a misspelt last word is no longer missed",
                "About: a new header card, Check for updates (asks GitHub only when you tap), What's new, Report a problem and Share Jolpai",
                "New app ID com.yeamin.jolpai (was com.yeamin.lipi): installs as a new app once; move your data with Backup & restore",
            ),
        ),
        ChangelogRelease(
            "0.8.0", "7 Nov 2026",
            listOf(
                "Check: finds spelling, punctuation and grammar mistakes in English and বাংলা, offline; fix one, fix all, ignore or add to your dictionary",
                "Translator: mistakes show as tap-to-fix chips; cut, copy and paste work inside the box",
                "More accurate English autocorrect that never changes correct words",
                "Better Bangla suggestions: common words first, likelier spelling fixes",
                "Typing stats: words per day, English vs বাংলা, typing speed and accuracy (counts only)",
                "Emoji and clipboard open above the top bar, with redesigned pages",
                "Swipe down to close Translate, Check, emoji and clipboard",
                "Key fonts, sound packs and a split keyboard",
                "AI proofreading in Check on phones with on-device Gemini Nano",
            ),
        ),
        ChangelogRelease(
            "0.7.0", "7 Nov 2026",
            listOf(
                "First public release, signed with the Jolpai release key",
                "Avro phonetic, National (জাতীয়) and English layouts with one-tap switching",
                "On-device suggestions, autocorrect and next-word prediction in English and Bangla",
                "Offline English ⇄ Bangla translation inside the keyboard",
                "Voice typing, emoji search in English and Bangla, stickers and GIFs",
                "Clipboard history with categories, snippets and the editing panel",
                "64 themes: Olive night is the default, plus soft dark themes and Material You",
            ),
        ),
    )
}

/**
 * The newest release on GitHub. [apkUrl] / [apkName] / [apkSize] describe the APK for this
 * phone's processor, when found; [sumsUrl] is the release's SHA256SUMS.txt, used to check the
 * download before installing it.
 */
data class LatestRelease(
    val version: String,
    val pageUrl: String,
    val apkUrl: String?,
    val apkName: String? = null,
    val apkSize: Long = 0,
    val sumsUrl: String? = null,
    /** What the release changes, one line each; empty when GitHub's API couldn't be used. */
    val notes: List<String> = emptyList(),
)

/** Facts about this install, for bug reports. Never anything the user typed. */
data class DeviceInfo(
    val appVersion: String,
    val versionCode: Long,
    val androidRelease: String,
    val sdk: Int,
    val manufacturer: String,
    val model: String,
    val abi: String,
)

/**
 * Update checks against GitHub Releases and the text for bug reports. The parsing and comparing
 * here is plain Kotlin so it is unit-tested on the PC; only [fetchLatest] touches the network.
 */
object AppUpdates {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Compares "0.7.0", "v0.10.1" or "1.0.0-beta" by their numbers: negative if [a] is older,
     * 0 if the same, positive if newer. Missing parts count as 0 ("1.0" == "1.0.0").
     */
    fun compareVersions(a: String, b: String): Int {
        fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+')
            .split('.').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val x = parts(a)
        val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return 0
    }

    fun isNewer(latest: String, installed: String): Boolean = compareVersions(latest, installed) > 0

    /**
     * Reads GitHub's "latest release" JSON. Picks the APK whose file name contains the first of
     * [abis] that matches (the phone's preferred processor type comes first), or null.
     */
    fun parseLatest(body: String, abis: List<String>): LatestRelease? = runCatching {
        val o = json.parseToJsonElement(body).jsonObject
        val tag = o["tag_name"]?.jsonPrimitive?.content ?: return null
        val page = o["html_url"]?.jsonPrimitive?.content ?: JolpaiLinks.LATEST_RELEASE
        class Asset(val name: String, val url: String, val size: Long)
        val assets = o["assets"]?.jsonArray.orEmpty().mapNotNull { a ->
            val obj = a.jsonObject
            val name = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val url = obj["browser_download_url"]?.jsonPrimitive?.content ?: return@mapNotNull null
            Asset(name, url, obj["size"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L)
        }
        val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        val apk = abis.firstNotNullOfOrNull { abi -> apks.firstOrNull { it.name.contains("-$abi.") || it.name.contains("-$abi-") } }
        val sums = assets.firstOrNull { it.name.equals("SHA256SUMS.txt", ignoreCase = true) }
        val notes = o["body"]?.jsonPrimitive?.contentOrNull?.let(::notesFrom).orEmpty()
        LatestRelease(tag.removePrefix("v"), page, apk?.url, apk?.name, apk?.size ?: 0L, sums?.url, notes)
    }.getOrNull()

    /**
     * The changes listed in a release's notes (docs/release-notes, written in Markdown): its bullet
     * points as plain text. Headings, tables and the download instructions are left out.
     */
    fun notesFrom(markdown: String): List<String> = markdown.lineSequence()
        .takeWhile { !Regex("^#+\\s*(download|install|which file).*", RegexOption.IGNORE_CASE).matches(it.trim()) }
        .mapNotNull { Regex("^[-*•]\\s+(.+)$").find(it.trim())?.groupValues?.get(1) }
        .map { it.replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1").replace("**", "").replace("`", "").trim() }
        .filter { it.isNotEmpty() }
        .toList()

    /** The SHA-256 (lower-case hex) listed for [fileName] in a SHA256SUMS.txt body, or null. */
    fun checksumFor(sums: String, fileName: String): String? = sums.lineSequence()
        .map { it.trim().split(Regex("\\s+"), limit = 2) }
        .firstOrNull { it.size == 2 && it[1].removePrefix("*") == fileName && it[0].length == 64 }
        ?.get(0)?.lowercase()

    /** A GitHub issue body with this install's details filled in and room for the problem. */
    fun issueBody(info: DeviceInfo): String = """
        |**What happened?**
        |
        |
        |**Steps to reproduce**
        |1.
        |
        |**What did you expect?**
        |
        |
        |---
        |- App: Jolpai Keyboard ${info.appVersion} (${info.versionCode})
        |- Android: ${info.androidRelease} (API ${info.sdk})
        |- Phone: ${info.manufacturer} ${info.model}
        |- Processor: ${info.abi}
        |
        |_Please don't paste passwords or other private text._
    """.trimMargin()

    /** The link that opens a new, pre-filled issue on GitHub. [encode] URL-encodes a value. */
    fun issueUrl(info: DeviceInfo, encode: (String) -> String): String =
        "${JolpaiLinks.NEW_ISSUE}?labels=bug&title=${encode("Problem: ")}&body=${encode(issueBody(info))}"

    /** Processor types the release workflow builds an APK for (file names end in -<abi>.apk). */
    val RELEASE_ABIS = listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")

    /**
     * The tag in the address GitHub's ".../releases/latest" page redirects to
     * (".../releases/tag/v0.10.0" → "v0.10.0"), or null (e.g. no release yet: ".../releases").
     */
    fun tagFromReleaseUrl(location: String?): String? =
        location?.let { Regex("/releases/tag/([^/?#]+)/?(?:[?#].*)?$").find(it)?.groupValues?.get(1) }
            ?.takeIf { it.isNotBlank() }

    /**
     * The release for [tag] built from the release workflow's fixed file names, for when GitHub's
     * API can't be used. The size is unknown (0): the download's own length is used.
     */
    fun releaseFromTag(tag: String, abis: List<String>): LatestRelease {
        val version = tag.removePrefix("v")
        val abi = abis.firstOrNull { it in RELEASE_ABIS }
        val base = "${JolpaiLinks.REPO}/releases/download/$tag"
        val apkName = abi?.let { "jolpai-keyboard-$version-$it.apk" }
        return LatestRelease(
            version = version,
            pageUrl = "${JolpaiLinks.REPO}/releases/tag/$tag",
            apkUrl = apkName?.let { "$base/$it" },
            apkName = apkName,
            apkSize = 0,
            sumsUrl = "$base/SHA256SUMS.txt",
        )
    }

    /**
     * Asks GitHub for the newest release, off the main thread.
     *
     * GitHub's API allows only 60 requests an hour per internet connection without an account
     * (shared by everyone on the same Wi-Fi, and by the website's download button). When it
     * refuses (403/429) or fails, the plain ".../releases/latest" page is used instead: it isn't
     * rate-limited, and its redirect names the newest tag.
     */
    suspend fun lookupLatest(installedVersion: String): LatestLookup = withContext(Dispatchers.IO) {
        val abis = Build.SUPPORTED_ABIS.toList()
        var connected = false
        // 1. The API: exact file names and sizes.
        try {
            val conn = URL(JolpaiLinks.LATEST_RELEASE_API).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "JolpaiKeyboard/$installedVersion")
                val code = conn.responseCode
                connected = true
                if (code == 200) {
                    val body = conn.inputStream.use { it.readBytes().decodeToString() }
                    parseLatest(body, abis)?.let { return@withContext LatestLookup.Found(it) }
                }
            } finally {
                conn.disconnect()
            }
        } catch (_: java.io.IOException) {
            // Try the web page below.
        }
        // 2. The release page's redirect.
        try {
            val conn = URL(JolpaiLinks.LATEST_RELEASE).openConnection() as HttpURLConnection
            try {
                conn.instanceFollowRedirects = false
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                conn.setRequestProperty("User-Agent", "JolpaiKeyboard/$installedVersion")
                val code = conn.responseCode
                connected = true
                if (code in 300..399) {
                    tagFromReleaseUrl(conn.getHeaderField("Location"))?.let {
                        return@withContext LatestLookup.Found(releaseFromTag(it, abis))
                    }
                }
            } finally {
                conn.disconnect()
            }
        } catch (_: java.io.IOException) {
            // Nothing reachable.
        }
        if (connected) LatestLookup.Unavailable else LatestLookup.Offline
    }
}

/** What [AppUpdates.lookupLatest] found. */
sealed interface LatestLookup {
    data class Found(val release: LatestRelease) : LatestLookup

    /** The phone couldn't connect to GitHub at all. */
    data object Offline : LatestLookup

    /** GitHub answered, but not with a release (busy, or no release published). */
    data object Unavailable : LatestLookup
}

/** This install's details for [AppUpdates.issueBody]. */
fun deviceInfo(context: Context): DeviceInfo {
    val pkg = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    @Suppress("DEPRECATION")
    val code = when {
        pkg == null -> 0L
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> pkg.longVersionCode
        else -> pkg.versionCode.toLong()
    }
    return DeviceInfo(
        appVersion = pkg?.versionName ?: "?",
        versionCode = code,
        androidRelease = Build.VERSION.RELEASE ?: "?",
        sdk = Build.VERSION.SDK_INT,
        manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
        model = Build.MODEL,
        abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "?",
    )
}

/** Opens [url] in the browser, or says so if the phone has no app for links. */
fun openLink(context: Context, url: String) {
    if (!context.startFirst(Intent(Intent.ACTION_VIEW, url.toUri()))) {
        Toast.makeText(context, tr("No app on this phone can open links", "এই ফোনে লিংক খোলার মতো কোনো অ্যাপ নেই"), Toast.LENGTH_SHORT).show()
    }
}

/**
 * Starts the first of [intents] the phone can open and returns whether one opened. Phone makers'
 * Android versions (vivo, Xiaomi, OPPO…) leave out or block some system screens, so every system
 * page Jolpai opens has fallbacks instead of a button that silently does nothing.
 */
fun Context.startFirst(vararg intents: Intent): Boolean = intents.any { intent ->
    runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}

/** Android's share sheet with a short pitch and the download link, in the app's language. */
fun shareJolpai(context: Context) {
    // The F-Droid build shares its F-Droid page, and doesn't promise the translation it leaves out.
    val link = if (IN_APP_UPDATES) JolpaiLinks.LATEST_RELEASE else JolpaiLinks.F_DROID
    val translation = com.yeamin.jolpai.ui.OfflineTranslator.AVAILABLE
    val text = tr(
        "Jolpai Keyboard (জলপাই) — a free, private Bangla & English keyboard for Android: " +
            "Avro phonetic, the National (জাতীয়) layout${if (translation) ", offline translation" else ""} and 64 themes. No ads.\n" +
            "Download: $link",
        "জলপাই কীবোর্ড — Android-এর জন্য ফ্রি ও প্রাইভেট বাংলা-ইংরেজি কীবোর্ড: " +
            "অভ্র ফোনেটিক, জাতীয় লেআউট${if (translation) ", অফলাইন অনুবাদ" else ""} আর ৬৪টি থিম। কোনো বিজ্ঞাপন নেই।\n" +
            "ডাউনলোড: $link",
    )
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, tr("Jolpai Keyboard", "জলপাই কীবোর্ড"))
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(
            Intent.createChooser(send, tr("Share Jolpai", "জলপাই শেয়ার করুন")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
