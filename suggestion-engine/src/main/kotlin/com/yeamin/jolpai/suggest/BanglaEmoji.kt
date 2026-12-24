package com.yeamin.jolpai.suggest

import kotlin.math.sqrt

/**
 * Emoji for a Bangla sentence, from the meaning of its words: রিকশা → 🚗, though no list says so,
 * because the Bangla next-word model has seen রিকশা used like গাড়ি.
 *
 * The model puts words that are *used* alike close together, and opposites are used alike too
 * (হাসি and কান্না, রোদ and বৃষ্টি). So a word is not matched to every emoji keyword near it, as
 * [EmojiPredictor] does for English. It goes only to the one known word ([ANCHORS] and the words
 * of [EmojiHints]) it is closest to, only when it is really close ([MIN_CLOSENESS]), and not at
 * all when a known word with other emoji is about as close ([MARGIN]).
 *
 * Known words with an ending (বৃষ্টিতে, পরীক্ষার) are found by their stem first, without the model.
 * The words of the sentence must be in Bangla letters; others are skipped. Immutable, thread-safe.
 */
class BanglaEmoji(
    private val model: NextWordModel,
    /** Words that never get an emoji, nor words like them (swear words). */
    blocked: Collection<String> = emptyList(),
) {
    private val dim = model.dim
    private val exact = HashMap<String, List<String>>()
    private val anchorEmoji: List<List<String>>
    private val anchorVectors: FloatArray

    init {
        (EmojiHints.banglaWords + ANCHORS).forEach { (w, e) -> exact[BanglaNextWords.normalize(w)] = e }
        blocked.forEach { exact[BanglaNextWords.normalize(it)] = emptyList() }
        // Verb forms are close to every verb with the same ending (ঘুমাব to থাকব), জিম to every
        // English name: known, but not compared with.
        val alone = NOT_COMPARED.mapTo(HashSet(), BanglaNextWords::normalize)
        val known = exact.entries.filter { it.key !in alone && model.knows(it.key) }
        anchorEmoji = known.map { it.value }
        anchorVectors = FloatArray(known.size * dim)
        known.forEachIndexed { i, (w, _) -> unitVector(model.token(w)).copyInto(anchorVectors, i * dim) }
    }

    /** Up to [limit] emoji for the sentence [words] (oldest first), those of the newest words first. */
    fun predict(words: List<String>, limit: Int = 3): List<String> {
        val out = LinkedHashSet<String>()
        val recent = words.takeLast(RECENT_WORDS).map { BanglaNextWords.normalize(it) }
        for (i in recent.indices.reversed()) {
            // "খুশি না", "ভয় নেই": the word's emoji would say the opposite.
            if (recent.getOrNull(i + 1) in NEGATIONS) continue
            out += emojiFor(recent[i])
            if (out.size >= limit) break
        }
        return out.take(limit)
    }

    /** The emoji for one word (normalised), or none. */
    internal fun emojiFor(word: String): List<String> {
        if (word.length < 2 || word.none { it in 'ঀ'..'৿' }) return emptyList()
        exact[word]?.let { return it }
        val t = model.token(word)
        // The commonest words (আমি, করে, এখন) have no topic; words the model doesn't know have no vector.
        if (t in NextWordModel.FIRST_WORD until NextWordModel.FIRST_WORD + COMMON_WORDS) return emptyList()
        VERB_STEMS.forEach { (start, emoji) -> if (word.startsWith(start)) return emoji }
        stem(word)?.let { return it }
        return if (t >= NextWordModel.FIRST_WORD) closest(t) else emptyList()
    }

    /** By the word without its ending. Stems of 1–2 letters would read চাই as চা and আমরা as আম. */
    private fun stem(word: String): List<String>? {
        var found: List<String>? = null
        BanglaSpelling.isKnown(word) { s -> (if (s.length >= MIN_STEM) exact[s] else null)?.also { found = it } != null }
        return found
    }

    private fun closest(token: Int): List<String> {
        val v = unitVector(token)
        val closeness = FloatArray(anchorEmoji.size) { a ->
            var dot = 0f
            val base = a * dim
            for (d in 0 until dim) dot += v[d] * anchorVectors[base + d]
            dot
        }
        val best = closeness.indices.maxByOrNull { closeness[it] } ?: return emptyList()
        if (closeness[best] < MIN_CLOSENESS) return emptyList()
        val emoji = anchorEmoji[best]
        val rival = closeness.indices.filter { a -> anchorEmoji[a].none { it in emoji } }.maxOfOrNull { closeness[it] } ?: 0f
        return if (closeness[best] - rival >= MARGIN) emoji else emptyList()
    }

    private fun unitVector(token: Int): FloatArray {
        val v = model.vector(token)
        var n = 0f
        for (x in v) n += x * x
        val inv = if (n > 0f) 1f / sqrt(n) else 0f
        for (d in v.indices) v[d] *= inv
        return v
    }

    companion object {
        /** How close (cosine of word vectors, 0–1) a word must be to a known word. */
        internal const val MIN_CLOSENESS = 0.72f

        /** How much closer than the nearest known word with entirely different emoji. */
        internal const val MARGIN = 0.05f

        internal const val RECENT_WORDS = 5
        private const val MIN_STEM = 3

        /** The model's words are in order of how common they are. */
        private const val COMMON_WORDS = 250

        private val NEGATIONS = setOf("না", "নেই", "নাই", "নয়", "নি").map(BanglaNextWords::normalize).toSet()

        private val NOT_COMPARED = (
            "হাসছি হাসতে কাঁদছি কাঁদি কাঁদো রেগে ভাবছি জিতেছি ঘুমাচ্ছি ঘুমাব ঘুমাই খাচ্ছি পড়ছি পড়া গাইছি " +
                "খেলছি ঘুরতে ঘুরছি মারা মরে ভালোবাসি ভালবাসি " +
                "জিম রুটি পরোটা হাই হ্যালো মন্দির পূজা মৃত্যু"
            ).split(' ')

        /** Every form of these verbs. */
        private val VERB_STEMS = listOf(
            "ঘুমা" to listOf("😴", "💤"), "ঘুমি" to listOf("😴", "💤"), "কাঁদ" to listOf("😭", "😢"), "কেঁদে" to listOf("😭", "😢"),
            "ভালোবা" to listOf("❤️", "🥰", "😍"), "ভালবা" to listOf("❤️", "🥰", "😍"), "ভালোবে" to listOf("❤️", "🥰"), "ভালবে" to listOf("❤️", "🥰"),
        ).map { (w, e) -> BanglaNextWords.normalize(w) to e }

        /** Known words beside those of [EmojiHints]; an empty list keeps a word and its neighbours without emoji. */
        private val ANCHORS: Map<String, List<String>> = EmojiHints.table(
            // No emoji: words that only look like a known word with an ending …
            "বাড়িয়ে,সরিয়ে,কাকে,কাজেই,বাসো,ওকেও,ওকেই,মশাই,জামাই,ফলে,গানে,মায়া,চাচা,কলে,ঠিকই,ঠিকমতো,পাখা=",
            // … swear words the Banglish list lacks …
            "গুদ,ধোন,ধোনটা,বাঁড়া,পোঁদ,মুত,খিস্তি,হারামজাদা,জানোয়ার,সেক্সি,সেক্স=",
            // … and words whose neighbours would get a wrong one.
            "নারী,মহিলা,পুরুষ,মেয়ে,ছেলে,লোক=", "মামা,খালা,মামী,চাচী,ভাবী,বৌদি,দিদি,আন্টি,কাকা,দাদা,দাদু,নানা,দাদী,নানী,জামাইবাবু=",
            "তেল,গ্যাস,সাবান,লবণ,চিনি=", "মদ,সিগারেট,গাঁজা=", "ডাউনলোড,আপলোড,লিংক,পোস্ট,কমেন্ট,ভিডিও,গুগল,ওয়েবসাইট=", "শ্রদ্ধা,সম্মান,বিশ্বাস=",
            "শরীর,মাথা,হাত,পেট=", "পেট্রোল,বিষ,রক্ত=", "হিন্দু,মুসলিম,মুসলমান,খ্রিস্টান,ইহুদি=", "সোমবার,মঙ্গলবার,বুধবার,বৃহস্পতিবার,শনিবার,রবিবার=",
            "বিকেল,দুপুর,সন্ধ্যা,সন্ধ্যায়=", "অফার,ডিসকাউন্ট=", "নিষ্ঠুর,খারাপ,বাজে=",
            // Feelings
            "হতাশ,মনখারাপ,বিষণ্ণ,হতাশা=😔 😞",
            "ক্লান্ত,ক্লান্তি=😩 😴",
            "অসুখ,কাশি,সর্দি,বমি=🤒 🤧",
            "অবাক,আশ্চর্য,বিস্মিত=😮 😲",
            "ঘৃণা,জঘন্য,বিরক্ত,বিরক্তিকর=😒 🙄",
            "মৃত্যু,মারা,ইন্তেকাল,মরে,নিহত,লাশ,শোক=😢",
            "চুমু,আদর=😘 🥰",
            "লজ্জিত=😳 🙈",
            "অভিমান=😒 🥺",
            "মজা,মজার=😂 😄",
            "শুভেচ্ছা,শুভকামনা,মোবারকবাদ=🎉 💐",
            "স্বাগতম=🤗 👋",
            "দুঃখিত,সরি,ক্ষমা,মাফ=🙏 😔",
            "আশা,স্বপ্ন=✨ 🤞",
            // Food
            "চায়ের=☕", "আমের=🥭",
            "ক্ষুধা,ক্ষুধার্ত,নাস্তা=😋 🍽️",
            "মাংস,কাবাব=🍖 😋",
            "ডিম=🥚", "দুধ=🥛", "রুটি,পরোটা=🫓", "কলা=🍌", "আপেল=🍎", "তরমুজ=🍉", "কাঁঠাল,ফল=🍉 🍎",
            "সবজি,শাক,আলু,পেঁয়াজ=🥬 🥔", "পানি,পিপাসা=💧",
            // Animals
            "বিড়াল=🐱", "কুকুর=🐶", "গরু,মহিষ=🐄", "ছাগল,ভেড়া=🐐", "পাখি,কাক=🐦", "হাঁস=🦆", "সাপ=🐍", "বাঘ=🐯", "সিংহ=🦁",
            "হাতি=🐘", "ঘোড়া=🐴", "বানর=🐵", "ইঁদুর=🐭", "প্রজাপতি=🦋", "মশা=🦟",
            // Travel and places
            "রিকশা=🛺", "সিএনজি=🛺", "সাইকেল,বাইক=🚲 🏍️", "ট্রাক=🚚", "বিমান,ফ্লাইট,এয়ারপোর্ট=✈️", "নৌকা,লঞ্চ,জাহাজ=⛵ 🚢",
            "হাসপাতাল,ক্লিনিক=🏥", "মসজিদ,নামাজ,নামায=🕌 🤲", "মন্দির=🛕 🙏", "পাহাড়=⛰️", "রেস্টুরেন্ট,হোটেল=🍽️ 🏨", "বাজার,দোকান,শপিং=🛒 🛍️",
            "ব্যাংক=🏦", "ঢাকা,শহর=🏙️",
            // Things and activities
            "মোবাইল=📱", "কম্পিউটার,ল্যাপটপ=💻", "ঘড়ি=⌚", "চাকরি,মিটিং=💼", "বেতন=💰", "উপহার,গিফট=🎁", "জামা,শার্ট,শাড়ি=👕 👗", "জুতা=👟",
            "সিনেমা,মুভি,নাটক=🎬 🍿", "ওষুধ,ঔষধ=💊", "রান্না=🍳 🍲", "জিম,ব্যায়াম=💪 🏋️", "আগুন=🔥", "বিদ্যুৎ=⚡ 💡", "গেম,গেমস=🎮",
            "চিঠি,ইমেইল=✉️", "ক্যামেরা=📸", "কবিতা,গল্প,উপন্যাস=📖 ✍️", "ভোট,নির্বাচন=🗳️", "যুদ্ধ,হামলা=😟", "ভূমিকম্প,বন্যা,দুর্ঘটনা=😟 🙏",
            "বাচ্চা,শিশু=👶", "পরিবার=👨‍👩‍👧 ❤️", "পুলিশ=👮", "শিক্ষক,স্যার=🧑‍🏫",
            "কুয়াশা=🌫️", "গ্রীষ্ম=☀️ 🥵", "বসন্ত=🌸", "শুক্রবার=🕌", "টেনিস=🎾", "বাস্কেটবল=🏀", "দাবা=♟️",
        )
    }
}
