package com.yeamin.jolpai

/**
 * Every setting a person might look for, with the screen it lives on, so the search box can
 * find it by name, by a similar word ("vibrate" → Sound & vibration) or by a Banglish spelling
 * ("shobdo" → sound). Searching opens the screen that holds the setting.
 */
data class SettingEntry(
    val en: String,
    val bn: String,
    val sectionEn: String,
    val sectionBn: String,
    val screen: Destination,
    /** Other words for it, in English, Bangla and Banglish (Bangla in English letters). */
    val keywords: String,
    val isScreen: Boolean = false,
    /** The row's title on its page when it isn't the entry's own name ("Keyboard height" is under "Height"). */
    val rowEn: String = en,
    val rowBn: String = bn,
) {
    /** The title of the row to point out on the page, in the app's language. */
    val row: String get() = tr(rowEn, rowBn)
}

object SettingsIndex {

    val entries: List<SettingEntry> = buildList {
        fun screen(d: Destination, en: String, bn: String, kw: String) = add(SettingEntry(en, bn, "", "", d, kw, isScreen = true))
        fun s(d: Destination, secEn: String, secBn: String, en: String, bn: String, kw: String, rowEn: String = en, rowBn: String = bn) =
            add(SettingEntry(en, bn, secEn, secBn, d, kw, rowEn = rowEn, rowBn = rowBn))

        // ---- whole screens
        screen(Destination.LANGUAGES, "Languages & layouts", "ভাষা ও লেআউট", "language layout bangla english avro national jatiya probhat keyboard type bhasha layout")
        screen(Destination.TYPING, "Typing & gestures", "টাইপিং ও জেসচার", "typing type gesture swipe hold touch accuracy typing")
        screen(Destination.GESTURES, "Custom gestures", "নিজের মতো জেসচার", "gesture swipe shortcut action custom own")
        screen(Destination.LEARN_GESTURES, "Learn gestures", "জেসচার শিখুন", "learn teach lesson tutorial practice how to gesture shikhun")
        screen(Destination.SUGGESTIONS, "Suggestions & spelling", "সাজেশন ও বানান", "suggestion spelling prediction autocorrect word contact names shajesion banan")
        screen(Destination.DICTIONARY, "Personal dictionary", "নিজের অভিধান", "dictionary words learned my words add word remove ovidhan")
        screen(Destination.THEMES, "Themes", "থিম", "theme colour color look appearance dark light design skin thim")
        screen(Destination.SIZE, "Size & layout", "আকার ও লেআউট", "size height number row floating one hand split resize akar")
        screen(Destination.KEY_FONT, "Key font", "কী-এর ফন্ট", "font typeface letters text style fonts")
        screen(Destination.SOUND, "Sound & vibration", "শব্দ ও ভাইব্রেশন", "sound vibration vibrate haptic click volume noise shobdo vaibreshon")
        screen(Destination.CLIPBOARD_SETTINGS, "Clipboard & snippets", "ক্লিপবোর্ড ও স্নিপেট", "clipboard copy paste snippet history shortcut")
        screen(Destination.CLIPBOARD, "Clipboard history", "ক্লিপবোর্ডের ইতিহাস", "clipboard copied paste pin history copy")
        screen(Destination.SNIPPETS, "Snippets", "স্নিপেট", "snippet text shortcut expand saved text template email")
        screen(Destination.TOOLBAR, "Top bar & panels", "ওপরের বার ও প্যানেল", "toolbar top bar panel tools buttons emoji clipboard order")
        screen(Destination.VOICE, "Voice typing", "ভয়েস টাইপিং", "voice speech dictate microphone mic speak bolun")
        screen(Destination.MEDIA, "Emoji, GIFs & stickers", "ইমোজি, GIF ও স্টিকার", "emoji gif sticker skin tone giphy klipy kaomoji")
        screen(Destination.PRIVACY, "Privacy", "গোপনীয়তা", "privacy private learning data delete clear incognito secret")
        screen(Destination.BACKUP, "Backup & restore", "ব্যাকআপ ও রিস্টোর", "backup restore save export import transfer move phone")
        screen(Destination.ABOUT, "About Jolpai", "জলপাই সম্পর্কে", "about version info help")
        screen(Destination.STATS, "Typing stats", "টাইপিংয়ের হিসাব", "stats statistics speed wpm accuracy count words typed gati")
        screen(Destination.QUICK_SETUP, "Easy setup", "সহজ সেটআপ", "easy setup quick start welcome ridmik gboard old keyboard style classic simple modern")
        screen(Destination.REPORT_BUG, "Report a problem", "সমস্যা জানান", "bug problem report issue feedback complaint error shomoshya email mail contact facebook instagram linkedin developer")

        // ---- Home
        if (IN_APP_UPDATES) s(Destination.HOME, "Home", "হোম", "Check for updates", "আপডেট দেখুন", "update upgrade version new release download latest")
        s(Destination.HOME, "Home", "হোম", "What's new", "নতুন কী আছে", "changelog release notes changes version update")

        // ---- Languages & layouts
        val lang = Destination.LANGUAGES
        s(lang, "Languages & layouts", "ভাষা ও লেআউট", "Bangla layouts", "বাংলা লেআউট", "avro phonetic national jatiya probhat probhat english qwerty banglish bijoy turn on off enable disable", "Layouts", "লেআউট")
        s(lang, "Languages & layouts", "ভাষা ও লেআউট", "Remember last layout", "শেষ লেআউট মনে রাখুন", "start default language first layout remember last used")
        s(lang, "Languages & layouts", "ভাষা ও লেআউট", "Remember for each app", "প্রতিটি অ্যাপে আলাদা মনে রাখুন", "per app language layout each app messenger gmail remember")
        s(lang, "Languages & layouts", "ভাষা ও লেআউট", "Default layout", "ডিফল্ট লেআউট", "always start with default first language")
        if (com.yeamin.jolpai.ui.OfflineTranslator.AVAILABLE) s(lang, "Languages & layouts", "ভাষা ও লেআউট", "Offline translation", "অফলাইন অনুবাদ", "translate translation english bangla pack download offline onubad")
        // ---- Typing & gestures
        val typ = Destination.TYPING
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Automatic capitals", "নিজে থেকে বড় হাতের অক্ষর", "auto capital capitalise capitalize uppercase shift sentence start big letter")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Double-space full stop", "দুই স্পেসে দাঁড়ি", "period dari dot space space full stop sentence end")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Fix vowel signs", "কার নিজে থেকে ঠিক হবে", "kar vowel sign auto fix correct ridmik jatiya probhat reorder")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Hold for more characters", "চেপে ধরলে আরও অক্ষর", "long press hold time delay popup accents symbols duration")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Swipe gestures", "সোয়াইপ জেসচার", "swipe space cursor trackpad slide move backspace delete words clipboard emoji")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Trackpad: change lines", "ট্র্যাকপ্যাডে লাইন বদল", "trackpad cursor move up down line space hold")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Hold Enter for emoji", "এন্টার চেপে ধরলে ইমোজি", "enter return long press emoji")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Hold Enter to select", "এন্টার চেপে ধরে সিলেক্ট", "enter return select text slide cursor")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Swipe typing", "সোয়াইপ করে লেখা", "glide typing gesture typing slide letters word swype")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Predictive touch", "স্মার্ট টাচ", "touch accuracy tap target miss typo wrong key bigger keys")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Learn my touch", "আমার টাচ শেখা", "touch calibration learn tap fingers thumb accuracy")
        s(typ, "Typing & gestures", "টাইপিং ও জেসচার", "Reset learned touch", "শেখা টাচ রিসেট", "reset forget touch calibration")
        // ---- Custom gestures
        val ges = Destination.GESTURES
        s(ges, "Custom gestures", "নিজের মতো জেসচার", "Gesture shortcuts", "জেসচার শর্টকাট", "gesture swipe shortcuts turn on off enable")
        s(ges, "Custom gestures", "নিজের মতো জেসচার", "Add a gesture", "জেসচার যোগ করুন", "new gesture assign action key swipe hold double tap insert text")
        s(ges, "Custom gestures", "নিজের মতো জেসচার", "How straight to swipe", "সোয়াইপ কতটা সোজা হবে", "swipe sensitivity straight angle direction")
        s(ges, "Custom gestures", "নিজের মতো জেসচার", "Shortest swipe", "সবচেয়ে ছোট সোয়াইপ", "swipe distance length minimum sensitivity")
        s(ges, "Custom gestures", "নিজের মতো জেসচার", "Hold time", "কতক্ষণ চেপে ধরতে হবে", "hold long press duration delay sensitivity")
        // ---- Suggestions
        val sug = Destination.SUGGESTIONS
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "Show suggestions", "সাজেশন দেখান", "suggestion bar word choices strip hide show predictions")
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "Autocorrect", "অটোকারেক্ট", "auto correct typo fix spelling mistake wrong word")
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "Next-word suggestions", "পরের শব্দের সাজেশন", "next word prediction predict suggest following")
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "Emoji suggestions", "ইমোজি সাজেশন", "emoji suggest smiley picture words pizza")
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "On-device AI predictions", "ফোনেই এআই সাজেশন", "ai artificial intelligence smart model neural machine learning prediction offline")
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "Banglish suggestions", "বাংলিশ সাজেশন", "banglish bangla in english letters roman transliteration phonetic")
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "Block offensive words", "খারাপ শব্দ বাদ দিন", "offensive bad words swear profanity filter block abusive gali")
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "English model", "ইংরেজি মডেল", "ai model english next word")
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "Bangla model", "বাংলা মডেল", "ai model bangla avro jatiya probhat")
        s(sug, "Suggestions & spelling", "সাজেশন ও বানান", "Banglish model", "বাংলিশ মডেল", "ai model banglish")
        // ---- Clipboard
        val clip = Destination.CLIPBOARD_SETTINGS
        s(clip, "Clipboard & snippets", "ক্লিপবোর্ড ও স্নিপেট", "Actions for selected text", "সিলেক্ট করা লেখার কাজ", "select phone number call message whatsapp link open email")
        if (android.os.Build.VERSION.SDK_INT >= 30) s(clip, "Clipboard & snippets", "ক্লিপবোর্ড ও স্নিপেট", "Passwords and codes", "পাসওয়ার্ড ও কোড", "autofill password manager login otp code inline suggestions")
        s(clip, "Clipboard & snippets", "ক্লিপবোর্ড ও স্নিপেট", "Save clipboard history", "ক্লিপবোর্ডের ইতিহাস রাখুন", "clipboard history keep save copied text")
        s(clip, "Clipboard & snippets", "ক্লিপবোর্ড ও স্নিপেট", "Save copied images", "কপি করা ছবি রাখুন", "clipboard images pictures photos copied")
        s(clip, "Clipboard & snippets", "ক্লিপবোর্ড ও স্নিপেট", "Keep unpinned copies for", "পিন না করা কপি কতদিন থাকবে", "clipboard delete after days expire auto clear keep time pinned")
        // ---- Top bar
        s(Destination.TOOLBAR, "Top bar & panels", "ওপরের বার ও প্যানেল", "Emoji and clipboard open", "ইমোজি ও ক্লিপবোর্ড খুলবে", "emoji clipboard panel placement above keys replace keyboard open where")
        s(Destination.TOOLBAR, "Top bar & panels", "ওপরের বার ও প্যানেল", "Top bar tools", "ওপরের বারের টুল", "toolbar buttons reorder move add remove tools translate check voice number pad")
        // ---- Voice
        val vo = Destination.VOICE
        s(vo, "Voice typing", "ভয়েস টাইপিং", "Voice typing language", "ভয়েস টাইপিংয়ের ভাষা", "voice speech language bangla english listen", "Language", "ভাষা")
        s(vo, "Voice typing", "ভয়েস টাইপিং", "Spoken punctuation", "মুখে বলা যতিচিহ্ন", "say comma full stop question mark punctuation speak")
        s(vo, "Voice typing", "ভয়েস টাইপিং", "Offline on this phone", "এই ফোনে অফলাইন", "voice offline download pack internet")
        // ---- Media
        val med = Destination.MEDIA
        s(med, "Emoji, GIFs & stickers", "ইমোজি, GIF ও স্টিকার", "Emoji skin tone", "ইমোজির গায়ের রং", "emoji skin colour color tone dark light hand")
        s(med, "Emoji, GIFs & stickers", "ইমোজি, GIF ও স্টিকার", "GIF search", "GIF খোঁজা", "gif search animated internet turn off")
        s(med, "Emoji, GIFs & stickers", "ইমোজি, GIF ও স্টিকার", "Your own GIPHY key", "নিজের GIPHY কী", "giphy key api gif", "Your own GIPHY key (optional)", "নিজের GIPHY কী (ঐচ্ছিক)")
        s(med, "Emoji, GIFs & stickers", "ইমোজি, GIF ও স্টিকার", "Stickers", "স্টিকার", "sticker pictures add own images")
        // ---- Key font
        s(Destination.KEY_FONT, "Key font", "কী-এর ফন্ট", "Mix fonts", "দুই ফন্ট মেশান", "font english bangla different separate two")
        s(Destination.KEY_FONT, "Key font", "কী-এর ফন্ট", "Your own font", "নিজের ফন্ট", "custom font file ttf otf import")
        // ---- Themes
        val th = Destination.THEMES
        s(th, "Themes", "থিম", "Festival themes", "উৎসবের থিম", "eid ramadan boishakh victory day independence february festival special")
        s(th, "Themes", "থিম", "Import a theme", "থিম ইমপোর্ট করুন", "import share theme text paste export")
        s(th, "Themes", "থিম", "Custom theme", "নিজের থিম বানান", "create make edit own custom colours gradient picture background photo")
        s(th, "Themes", "থিম", "Glass themes", "কাচের থিম", "glass liquid frosted blur transparent iphone ios crystal see through")
        s(th, "Themes", "থিম", "Chameleon themes", "ক্যামেলিয়ন থিম", "chameleon app colour color match icon automatic")
        s(th, "Themes", "থিম", "Key corners", "কী-এর কোণ", "key round rounded corner radius shape")
        s(th, "Themes", "থিম", "Space between keys", "কী-গুলোর মাঝে ফাঁক", "gap spacing keys margin")
        s(th, "Themes", "থিম", "Key opacity", "কী-এর ঘনত্ব", "transparent transparency opacity alpha see through keys")
        s(th, "Themes", "থিম", "Frosted blur", "ঝাপসা কাচ", "blur glass frosted background")
        s(th, "Themes", "থিম", "Glass keys", "কাচের কী", "glass shine rim keys")
        s(th, "Themes", "থিম", "Label size", "লেখার আকার", "text size letters label font big small")
        s(th, "Themes", "থিম", "Bold labels", "মোটা লেখা", "bold thick letters text")
        s(th, "Themes", "থিম", "Key shadows", "কী-এর ছায়া", "shadow keys depth")
        s(th, "Themes", "থিম", "Key press effect", "কী চাপার ইফেক্ট", "animation effect press ripple sparkle ink glow")
        s(th, "Themes", "থিম", "Background picture", "ব্যাকগ্রাউন্ডের ছবি", "photo wallpaper image background picture own")
        s(th, "Themes", "থিম", "Wallpaper colours", "ওয়ালপেপারের রং", "material you wallpaper dynamic colours color android 12")
        s(th, "Themes", "থিম", "Time of day colours", "দিনের সময় অনুযায়ী রং", "time day night morning automatic dynamic change")
        s(th, "Themes", "থিম", "Dark theme", "গাঢ় থিম", "dark mode night amoled black")
        // ---- Size & layout
        val sz = Destination.SIZE
        s(sz, "Size & layout", "আকার ও লেআউট", "Keyboard height", "কীবোর্ডের উচ্চতা", "height tall short big small portrait landscape resize size", "Height", "উচ্চতা")
        s(sz, "Size & layout", "আকার ও লেআউট", "Number row", "সংখ্যার সারি", "digits numbers top row numeric 123")
        s(sz, "Size & layout", "আকার ও লেআউট", "Floating keyboard", "ভাসমান কীবোর্ড", "float move window small drag")
        s(sz, "Size & layout", "আকার ও লেআউট", "One-handed", "এক হাতে", "one hand left right thumb small side")
        s(sz, "Size & layout", "আকার ও লেআউট", "Split keyboard", "ভাগ করা কীবোর্ড", "split tablet fold two halves")
        s(sz, "Size & layout", "আকার ও লেআউট", "Reset position", "জায়গা রিসেট করুন", "floating position reset")
        // ---- Sound & vibration
        val so = Destination.SOUND
        s(so, "Sound & vibration", "শব্দ ও ভাইব্রেশন", "Vibrate on key press", "কী চাপলে ভাইব্রেশন", "vibration haptic feedback buzz strength light medium strong tap")
        s(so, "Sound & vibration", "শব্দ ও ভাইব্রেশন", "Key sounds", "কী-এর শব্দ", "click sound tap noise audio typing")
        s(so, "Sound & vibration", "শব্দ ও ভাইব্রেশন", "Sound volume", "শব্দের ভলিউম", "volume loud quiet", "Volume", "ভলিউম")
        s(so, "Sound & vibration", "শব্দ ও ভাইব্রেশন", "Sound style", "শব্দের ধরন", "click style type typewriter pack")
        // ---- Privacy / backup / about / easy setup
        s(Destination.PRIVACY, "Privacy", "গোপনীয়তা", "Learn from my typing", "আমার টাইপিং থেকে শেখা", "learning learn remember words history personal privacy")
        s(Destination.PRIVACY, "Privacy", "গোপনীয়তা", "Clear learned data", "শেখা তথ্য মুছে ফেলুন", "delete erase forget words reset history")
        s(Destination.BACKUP, "Backup & restore", "ব্যাকআপ ও রিস্টোর", "Save a backup", "ব্যাকআপ নিন", "backup export save file settings words")
        s(Destination.BACKUP, "Backup & restore", "ব্যাকআপ ও রিস্টোর", "Restore from a file", "ফাইল থেকে রিস্টোর করুন", "restore import load file settings new phone")
        s(Destination.BACKUP, "Backup & restore", "ব্যাকআপ ও রিস্টোর", "Include learned words", "শেখা শব্দও রাখুন", "backup words learned dictionary include")
        s(Destination.ABOUT, "About Jolpai", "জলপাই সম্পর্কে", "Share Jolpai", "জলপাই শেয়ার করুন", "share send link friend invite")
        s(Destination.ABOUT, "About Jolpai", "জলপাই সম্পর্কে", "Permissions", "অনুমতি", "permission microphone internet access allow")
        s(Destination.ABOUT, "About Jolpai", "জলপাই সম্পর্কে", "Source code", "সোর্স কোড", "github open source code star developer")
        s(Destination.QUICK_SETUP, "Easy setup", "সহজ সেটআপ", "Set up like Ridmik Keyboard", "রিদমিক কীবোর্ডের মতো সাজান", "ridmik classic old keyboard copy same switch from", "Ridmik Keyboard", "রিদমিক কীবোর্ড")
        s(Destination.QUICK_SETUP, "Easy setup", "সহজ সেটআপ", "Set up like Gboard", "জিবোর্ডের মতো সাজান", "gboard google simple style switch from", "Gboard", "জিবোর্ড")
        s(Destination.QUICK_SETUP, "Easy setup", "সহজ সেটআপ", "Keyboard style", "কীবোর্ডের স্টাইল", "style classic simple modern look", "Style", "স্টাইল")
        s(Destination.QUICK_SETUP, "Easy setup", "সহজ সেটআপ", "Show the welcome again", "স্বাগতম পাতা আবার দেখুন", "welcome tips intro tutorial first run again")
    }

    /** What people look for most, shown before anything is typed. */
    val popular: List<SettingEntry> =
        listOf("Themes", "Keyboard height", "Number row", "Vibrate on key press", "Autocorrect", "Bangla layouts", "Save a backup")
            .mapNotNull { name -> entries.firstOrNull { it.en == name } }

    /** Settings that match [query], best first; empty for a blank query. */
    fun search(query: String, limit: Int = 25): List<SettingEntry> {
        val tokens = tokens(query)
        if (tokens.isEmpty()) return emptyList()
        return entries.mapIndexedNotNull { i, e -> score(e, tokens).takeIf { it > 0 }?.let { Triple(it, i, e) } }
            .sortedWith(compareByDescending<Triple<Int, Int, SettingEntry>> { it.first }.thenBy { it.second })
            .map { it.third }
            .take(limit)
    }

    private fun tokens(text: String): List<String> =
        text.lowercase().split(Regex("[^\\p{L}\\p{M}\\p{N}]+")).filter { it.isNotEmpty() }

    private fun score(e: SettingEntry, query: List<String>): Int {
        val title = tokens(e.en + " " + e.bn)
        val keys = tokens(e.keywords)
        val section = tokens(e.sectionEn + " " + e.sectionBn)
        var total = 0
        for (q in query) {
            val s = maxOf(best(q, title, 10, 8, 6), best(q, keys, 7, 5, 3), best(q, section, 3, 2, 1))
            if (s == 0) return 0 // every word typed has to match something
            total += s
        }
        return total + if (e.isScreen) 2 else 0
    }

    /** [exact], [prefix] or [near] points for the best match of [q] among [words]. */
    private fun best(q: String, words: List<String>, exact: Int, prefix: Int, near: Int): Int {
        var out = 0
        for (w in words) {
            val s = when {
                w == q -> exact
                q.length >= 2 && w.startsWith(q) -> prefix
                q.length >= 4 && q.startsWith(w) && w.length >= 4 -> prefix - 1 // "vibration" ~ "vibrate"
                q.length >= 5 && w.length >= 5 && commonPrefix(q, w) >= minOf(q.length, w.length) - 2 && commonPrefix(q, w) >= 4 -> near + 1
                q.length >= 4 && w.length >= 4 && distance(q, w) <= (if (q.length >= 7) 2 else 1) -> near
                else -> 0
            }
            if (s > out) out = s
        }
        return out
    }

    private fun commonPrefix(a: String, b: String): Int {
        var i = 0
        while (i < a.length && i < b.length && a[i] == b[i]) i++
        return i
    }

    /** Edit distance (typos: a missing, extra or wrong letter). */
    private fun distance(a: String, b: String): Int {
        if (kotlin.math.abs(a.length - b.length) > 2) return 3
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return prev[b.length]
    }
}
