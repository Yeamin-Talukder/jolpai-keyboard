package com.yeamin.jolpai.core.tools

/**
 * Phone numbers, web links, email addresses and one-time codes in a piece of text, found with
 * plain rules on the phone. Used for the actions on selected text and for pasting one part of a
 * copied message. It would rather miss something than call a date or a price a phone number.
 */
object TextEntities {
    enum class Kind { CODE, PHONE, LINK, EMAIL }

    /** [text] as it is written; [value] ready to use: English digits, a link with its https://. */
    data class Entity(val kind: Kind, val text: String, val value: String)

    /** Longer texts are not searched (a copied article, a whole chat). */
    const val MAX_LENGTH = 4000

    // A bare name.in or name.me may only be a full stop with no space after it, so those need a /page.
    private val EMAIL = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,24}""")
    private val LINK = Regex(
        """(?<![\w@.-])(?:https?://[^\s<>"“”]+|www\.[^\s<>"“”]+|(?:[a-z0-9-]+\.)+(?:(?:com|org|net|edu|gov|io|xyz|bd|uk)(?![\w-])(?!\.\w)(?:[/?][^\s<>"“”]*)?|(?:co|me|in|us|ly|gg|tv|be|gl|app|dev|info|link|shop|store|online|site)/[^\s<>"“”]+))""",
        RegexOption.IGNORE_CASE,
    )
    private val NUMBER = Regex("""(?<![\w০-৯.,/:-])(?:\+|\()?[0-9০-৯](?:[ ().-]{0,2}[0-9০-৯]){6,14}(?![\w০-৯/:]|[.,-][0-9০-৯])""")
    private val DIGITS = Regex("""(?<![\w০-৯.,/+-])(?:G-)?([0-9০-৯]{4,8}|[0-9০-৯]{3}[ -][0-9০-৯]{3})(?![\w০-৯/%-]|[.,:][0-9০-৯])""")
    private val CODE_WORD = Regex("""\b(?:otp|codes?|pin|passcode|password|verification)\b|ওটিপি|কোড|পিন|পাসওয়ার্ড|পাসওয়ার্ড""", RegexOption.IGNORE_CASE)

    /** What [text] holds, codes first and then in reading order; the same value only once. */
    fun find(text: String, limit: Int = 4): List<Entity> {
        if (text.length > MAX_LENGTH) return emptyList()
        val found = ArrayList<Pair<IntRange, Entity>>()
        fun add(range: IntRange, entity: Entity) {
            if (found.none { (r, _) -> range.first <= r.last && r.first <= range.last }) found += range to entity
        }
        EMAIL.findAll(text).forEach { add(it.range, Entity(Kind.EMAIL, it.value, it.value)) }
        LINK.findAll(text).forEach { m ->
            val link = trimLink(m.value)
            if (link.isNotEmpty()) add(m.range.first until m.range.first + link.length, Entity(Kind.LINK, link, linkUrl(link)))
        }
        NUMBER.findAll(text).forEach { m -> phone(m.value)?.let { add(m.range.first until m.range.first + it.text.length, it) } }
        code(text) { r -> found.any { (f, _) -> r.first <= f.last && f.first <= r.last } }?.let { (r, e) -> add(r, e) }
        return found.sortedWith(compareBy({ it.second.kind != Kind.CODE }, { it.first.first }))
            .map { it.second }.distinctBy { it.value }.take(limit)
    }

    /** The entity [selected] is (spaces around it don't matter), or null when it is anything else. */
    fun whole(selected: String): Entity? {
        val text = selected.trim()
        if (text.length !in 5..500) return null
        return find(text).firstOrNull { it.kind != Kind.CODE && it.text == text }
    }

    /**
     * The number that is most likely the code: only in a message that speaks of one, and the
     * nearest number to that word (one after it counts as nearer).
     */
    private fun code(text: String, taken: (IntRange) -> Boolean): Pair<IntRange, Entity>? {
        val words = CODE_WORD.findAll(text).map { it.range }.toList()
        if (words.isEmpty()) return null
        fun distance(r: IntRange) = words.minOf { w -> if (r.first > w.last) r.first - w.last else (w.first - r.last) * 2 }
        val best = DIGITS.findAll(text).filter { !taken(it.range) }.minByOrNull { distance(it.range) } ?: return null
        if (distance(best.range) > CODE_REACH) return null
        val digits = best.groupValues[1]
        return best.range to Entity(Kind.CODE, digits, english(digits).filter { it.isDigit() })
    }

    /**
     * The phone number [written] starts with, or null when it doesn't look like one. Another
     * number may follow after a space (an amount), so shorter pieces of it are tried too.
     */
    private fun phone(written: String): Entity? {
        val ends = written.indices.filter { written[it].isDigit() && written.getOrNull(it + 1)?.isDigit() != true }
        for (end in ends.asReversed()) {
            val part = written.substring(0, end + 1)
            phoneValue(part)?.let { return Entity(Kind.PHONE, part, it) }
        }
        return null
    }

    private fun phoneValue(written: String): String? {
        val digits = english(written).filter { it.isDigit() }
        val plus = written.trimStart('(').startsWith("+")
        val ok = when {
            digits.startsWith("8801") -> digits.length == 13
            plus -> digits.length in 8..15
            digits.startsWith("00") -> digits.length in 10..15
            digits.startsWith("01") -> digits.length == 11
            digits.startsWith("0") -> digits.length in 9..11
            // 555-123-4567, (555) 123-4567: written in groups, so not just any long number.
            else -> digits.length == 10 && GROUPED.matches(english(written))
        }
        return if (!ok) null else if (plus) "+$digits" else digits
    }

    private val GROUPED = Regex("""\(?\d{3}\)?[ .-]{1,2}\d{3}[ .-]\d{4}""")

    /**
     * [phone] the way WhatsApp's links want it, with its country code and no +; null when the
     * country isn't known. A number written 01XXXXXXXXX is a Bangladeshi mobile.
     */
    fun whatsAppNumber(phone: String): String? = when {
        phone.startsWith("+") -> phone.drop(1)
        phone.startsWith("00") -> phone.drop(2)
        phone.startsWith("8801") && phone.length == 13 -> phone
        phone.length == 11 && phone.startsWith("01") -> "88$phone"
        else -> null
    }

    private fun trimLink(raw: String): String {
        var s = raw.trimEnd('.', ',', ';', ':', '!', '?', '\'', '"', '।', '’')
        // "(see example.com)": the bracket belongs to the sentence unless the link opened one.
        while (s.isNotEmpty() && s.last() in ")]" && s.count { it == '(' || it == '[' } < s.count { it == ')' || it == ']' }) s = s.dropLast(1)
        return s
    }

    private fun linkUrl(link: String): String =
        if (link.startsWith("http://", ignoreCase = true) || link.startsWith("https://", ignoreCase = true)) link else "https://$link"

    private fun english(s: String): String = buildString(s.length) { s.forEach { append(if (it in '০'..'৯') '0' + (it - '০') else it) } }

    /** How far from the word "code" its digits may be, in letters. */
    private const val CODE_REACH = 80
}
