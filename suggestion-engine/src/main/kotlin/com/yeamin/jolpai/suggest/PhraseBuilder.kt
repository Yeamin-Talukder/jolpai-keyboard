package com.yeamin.jolpai.suggest

import kotlin.math.exp

/**
 * Turns a next word into a short phrase by asking the next-word model again after each word:
 * "how" → "how are you". Stops where the model is no longer sure, so most of the time there is
 * no phrase at all: a wrong long suggestion costs the strip more room than a wrong word.
 */
internal class PhraseBuilder(
    /** What the model expects after these words (null: no model). */
    private val predict: (List<String>) -> Prediction?,
    /** Whether a word may be suggested (known, not a swear word). */
    private val accept: (String) -> Boolean,
    private val limits: Limits = Limits(),
) {
    /**
     * [whole]: how likely (0–1) the whole phrase must be; [step]: how likely each word after the
     * first; [maxWords]: the longest phrase. Chosen in PhraseEvalTest: looser limits offer more
     * phrases but are right less often.
     */
    internal data class Limits(val whole: Float = 0.08f, val step: Float = 0.55f, val maxWords: Int = 4)

    /**
     * The likeliest phrase of 2 or more words after [context] that begins with one of [firsts]
     * (as the model spells them), or null when none is sure enough.
     */
    fun build(context: List<String>, firsts: List<String>): List<String>? {
        val p = predict(context) ?: return null
        var best: List<String>? = null
        var bestSure = 0f
        for (first in firsts) {
            var sure = exp(p.logProb(first) ?: continue)
            val phrase = arrayListOf(first)
            while (phrase.size < limits.maxWords && sure >= limits.whole) {
                val next = predict(context + phrase) ?: break
                val (word, logProb) = next.top(1).firstOrNull() ?: break
                // Where the sentence may as well end, the phrase does too.
                if (next.endLogProb() > logProb || !accept(word) || word in phrase) break
                val chance = exp(logProb)
                if (chance < limits.step || sure * chance < limits.whole) break
                phrase += word
                sure *= chance
            }
            if (phrase.size > 1 && sure > bestSure) {
                best = phrase
                bestSure = sure
            }
        }
        return best
    }
}
