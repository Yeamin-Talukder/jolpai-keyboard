package com.yeamin.jolpai.suggest

import com.yeamin.jolpai.bangla.phonetic.AvroGrammar
import com.yeamin.jolpai.bangla.phonetic.PhoneticEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The space bar's shortcut must correct exactly what the full suggestions would. */
class EnglishCorrectionTest {
    private val en = EnglishDictionary.load()
    private val bn = BanglaDictionary.load()
    private val avro = AvroSuggester.load(PhoneticEngine(AvroGrammar.load()), AvroDictionarySearch.load(bn), bn::frequency)
    private val banglish = BanglishWords.load()
    private val model = NextWordModel.loadEnglish()!!
    private val banglishModel = NextWordModel.loadBanglish()
    private val banglaModel = NextWordModel.loadBangla()
    private val history = UserHistory().apply {
        repeat(3) { recordWord(Language.ENGLISH, "yeamo", null) }
        addPersonal(Language.ENGLISH, "Jolpai")
    }
    private val suggester = Suggester(
        { en }, { bn }, { avro }, history,
        model = { model }, banglaModel = { banglaModel }, banglish = { banglish }, banglishModel = { banglishModel },
    ).apply { contacts = ContactNames(listOf("Rahim Uddin", "Sumaiya")) }

    private val words = (
        "the i The I im dont cant wont shes hes teh adress recieve becuase tommorow freind wrok helo thnaks " +
            "definately seperate occured sned takl hte yuo ot fo si mkae knwo jsut waht thier wiht abuot " +
            "HELLO Helo iPhne NASAA rahim rahm sumaiya sumaya yeamo yeamp jolpai jolpa " +
            "valo bhalo achi asi kmn tmr ami tumi kemon onek bhalobashi korbo se e go a x qq zzzzqx " +
            "don't dn't o'clock email e-mail abc123 ভালো"
        ).split(' ')

    private val contexts = listOf(
        emptyList(),
        listOf("i", "want", "to"),
        listOf("please", "send", "me", "the"),
        listOf("tumi", "kemon", "acho"),
        listOf("ami", "ajke", "onek"),
    )

    @Test fun `the correction is the one the full suggestions give`() {
        var corrected = 0
        for (context in contexts) {
            for (options in listOf(
                SuggestOptions(context = context, useModel = true),
                SuggestOptions(context = context, useModel = false),
                SuggestOptions(context = context, useModel = true, banglish = false, blockOffensive = false),
                SuggestOptions(context = context, useModel = true, autoCorrect = false),
            )) {
                for (word in words) {
                    val expected = suggester.english(word, options).autoCorrect
                    assertEquals("$word after $context, $options", expected, suggester.englishCorrection(word, options))
                    if (expected != null) corrected++
                }
            }
        }
        // Guards against the comparison passing because nothing was ever corrected.
        assertTrue("only $corrected corrections", corrected > 200)
    }
}
