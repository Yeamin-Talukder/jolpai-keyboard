package com.yeamin.jolpai.core.tools

/**
 * Typing an amount offers it in words and with commas: `15000 tk` → পনেরো হাজার টাকা, 15,000 tk;
 * `1500000` → 15,00,000, পনেরো লাখ. Works with Bangla digits, ৳, `tk`, `taka`, `BDT`, `টাকা` and `/-`.
 *
 * Without a currency only a number of 5 to 9 digits counts, so years and small numbers offer
 * nothing; a leading zero (phone numbers) or a number inside a word, date or code rules it out.
 */
object AmountWords {

    /** Tap replaces the [replace] characters before the cursor with [text]. */
    data class Offer(val text: String, val replace: Int)

    private const val D = "[0-9০-৯]"
    private val AMOUNT = Regex(
        """(?:^|[\s(])((৳\s?)?($D(?:,?$D)*)(\.$D{1,2})?(\s?(?:tk\.?|taka|bdt|টাকা|৳|/-|/=))?)$""",
        RegexOption.IGNORE_CASE,
    )
    private const val MAX_DIGITS = 12
    private val PLAIN_DIGITS = 5..9

    /** Offers for an amount right before the cursor; [english] adds the English words too. */
    fun offersFor(before: CharSequence, english: Boolean): List<Offer> {
        val m = AMOUNT.find(before) ?: return emptyList()
        val typed = m.groupValues[1]
        val prefix = m.groupValues[2]
        val number = m.groupValues[3]
        val decimals = m.groupValues[4]
        val suffix = m.groupValues[5]
        val currency = prefix.isNotEmpty() || suffix.isNotEmpty()
        val digits = number.replace(",", "")
        if (digits.length > MAX_DIGITS || asciiDigit(digits[0]) == 0) return emptyList()
        if (!currency && (digits.length !in PLAIN_DIGITS || decimals.isNotEmpty())) return emptyList()

        val value = digits.fold(0L) { n, c -> n * 10 + asciiDigit(c) }
        val paisa = decimals.drop(1).map(::asciiDigit).let { p -> if (p.isEmpty()) 0 else p[0] * 10 + (p.getOrNull(1) ?: 0) }
        val bangla = bangla(value) + when {
            !currency -> ""
            paisa > 0 -> " টাকা ${bangla(paisa.toLong())} পয়সা"
            else -> " টাকা"
        }
        val grouped = prefix + group(digits) + decimals + suffix
        val texts = buildList {
            if (currency) add(bangla)
            if (grouped != typed) add(grouped)
            if (!currency) add(bangla)
            if (english) {
                add(
                    english(value) + when {
                        !currency -> ""
                        paisa > 0 -> " taka ${english(paisa.toLong())} paisa"
                        else -> " taka"
                    },
                )
            }
        }
        return texts.map { Offer(it, typed.length) }
    }

    private fun asciiDigit(c: Char): Int = if (c in '০'..'৯') c - '০' else c - '0'

    /** Commas the South Asian way: the last three digits, then twos (12,34,567). */
    fun group(digits: String): String {
        if (digits.length <= 3) return digits
        val head = digits.dropLast(3)
        return head.reversed().chunked(2).joinToString(",").reversed() + "," + digits.takeLast(3)
    }

    fun bangla(n: Long): String = words(n, BANGLA, " কোটি", " লাখ", " হাজার") { BANGLA[it] + "শো" }

    fun english(n: Long): String = words(n, ENGLISH, " crore", " lakh", " thousand") { ENGLISH[it] + " hundred" }

    private fun words(n: Long, small: List<String>, crore: String, lakh: String, thousand: String, hundred: (Int) -> String): String {
        if (n == 0L) return small[0]
        val parts = ArrayList<String>()
        if (n >= 10_000_000) parts += words(n / 10_000_000, small, crore, lakh, thousand, hundred) + crore
        val rest = (n % 10_000_000).toInt()
        if (rest >= 100_000) parts += small[rest / 100_000] + lakh
        if (rest % 100_000 >= 1000) parts += small[rest % 100_000 / 1000] + thousand
        if (rest % 1000 >= 100) parts += hundred(rest % 1000 / 100)
        if (rest % 100 > 0) parts += small[rest % 100]
        return parts.joinToString(" ")
    }

    /** 0 to 99: every Bangla number below a hundred has its own word. */
    private val BANGLA: List<String> = (
        "শূন্য এক দুই তিন চার পাঁচ ছয় সাত আট নয় দশ এগারো বারো তেরো চৌদ্দ পনেরো ষোলো সতেরো আঠারো উনিশ " +
            "বিশ একুশ বাইশ তেইশ চব্বিশ পঁচিশ ছাব্বিশ সাতাশ আটাশ উনত্রিশ " +
            "ত্রিশ একত্রিশ বত্রিশ তেত্রিশ চৌত্রিশ পঁয়ত্রিশ ছত্রিশ সাঁইত্রিশ আটত্রিশ উনচল্লিশ " +
            "চল্লিশ একচল্লিশ বিয়াল্লিশ তেতাল্লিশ চুয়াল্লিশ পঁয়তাল্লিশ ছেচল্লিশ সাতচল্লিশ আটচল্লিশ উনপঞ্চাশ " +
            "পঞ্চাশ একান্ন বায়ান্ন তিপ্পান্ন চুয়ান্ন পঞ্চান্ন ছাপ্পান্ন সাতান্ন আটান্ন উনষাট " +
            "ষাট একষট্টি বাষট্টি তেষট্টি চৌষট্টি পঁয়ষট্টি ছেষট্টি সাতষট্টি আটষট্টি উনসত্তর " +
            "সত্তর একাত্তর বাহাত্তর তিয়াত্তর চুয়াত্তর পঁচাত্তর ছিয়াত্তর সাতাত্তর আটাত্তর উনআশি " +
            "আশি একাশি বিরাশি তিরাশি চুরাশি পঁচাশি ছিয়াশি সাতাশি আটাশি উননব্বই " +
            "নব্বই একানব্বই বিরানব্বই তিরানব্বই চুরানব্বই পঁচানব্বই ছিয়ানব্বই সাতানব্বই আটানব্বই নিরানব্বই"
        ).split(' ')

    private val ENGLISH: List<String> = run {
        val ones = ("zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen " +
            "fifteen sixteen seventeen eighteen nineteen").split(' ')
        val tens = "twenty thirty forty fifty sixty seventy eighty ninety".split(' ')
        ones + (20..99).map { tens[it / 10 - 2] + if (it % 10 > 0) "-" + ones[it % 10] else "" }
    }
}
