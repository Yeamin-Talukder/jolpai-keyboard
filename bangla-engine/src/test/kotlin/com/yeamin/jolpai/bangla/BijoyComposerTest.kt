package com.yeamin.jolpai.bangla

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BijoyComposerTest {

    /** Types [keys] into an empty field (after [start]) and returns the text. */
    private fun type(keys: String, start: String = ""): String {
        val composer = BijoyComposer()
        val text = StringBuilder(start)
        for (k in keys) {
            val edit = composer.compose(text, k)
            if (edit == null) {
                text.append(k)
            } else {
                text.setLength(text.length - edit.deleteBefore)
                text.append(edit.insert)
            }
        }
        return text.toString()
    }

    @Test fun letters() {
        assertEquals("আমার", type("gfmfv"))
        assertEquals("বাংলা", type("hfQVf"))
        assertEquals("সোনার", type("cnfbfv"))
    }

    @Test fun vowelSignTypedBeforeItsLetter() {
        assertEquals("কি", type("dj"))
        assertEquals("কিছু", type("djYs"))
        assertEquals("আমি", type("gfdm"))
        assertEquals("বিকেল", type("dhcjV"))
        assertEquals("দৈনিক", type("Cldbj"))
    }

    @Test fun vowelSignWaitsForTheWholeConjunct() {
        assertEquals("ক্ষি", type("djgN"))
        assertEquals("প্রি", type("drz"))
        assertEquals("ক্যে", type("cjZ"))
    }

    @Test fun oAndAuKar() {
        assertEquals("কো", type("cjf"))
        assertEquals("কৌ", type("cjX"))
        assertEquals("বোন", type("chfb"))
    }

    @Test fun reph() {
        assertEquals("কর্ম", type("jmA"))
        assertEquals("ধর্ম", type("LmA"))
        assertEquals("কার্য", type("jfwA"))
    }

    @Test fun fullVowels() {
        assertEquals("আ", type("gf"))
        assertEquals("ই", type("gd"))
        assertEquals("এ", type("gc"))
        assertEquals("ঐ", type("gC"))
        assertEquals("উ", type("s"))
        assertEquals("অ", type("F"))
        assertEquals("ও", type("x"))
    }

    @Test fun visibleHasanta() {
        assertEquals("ক্\u200C", type("jgg"))
    }

    @Test fun digitsAndSigns() {
        assertEquals("১২৩", type("123"))
        assertEquals("৳", type("$"))
        assertEquals("চাঁদ", type("yf&l"))
        assertEquals("।", type("G"))
    }

    @Test fun otherKeysPassThrough() {
        val composer = BijoyComposer()
        assertNull(composer.compose("", ' '))
        assertNull(composer.compose("", ','))
        assertEquals("আমি ভাত", type("gfdm Hfk"))
    }

    @Test fun waitingSignIsDroppedWhenTheTextChanged() {
        val composer = BijoyComposer()
        assertEquals(TextEdit.insert("ি"), composer.compose("", 'd'))
        // The cursor moved: the text before it no longer ends with the waiting sign.
        assertEquals(TextEdit.insert("ক"), composer.compose("আ", 'j'))
    }

    @Test fun rephAfterTheVowelSign() {
        assertEquals("কর্মী", type("jmDA"))
        assertEquals("কর্মী", type("jmAD"))
        assertEquals("ধর্মে", type("LcmA"))
        assertEquals("সূর্যের", type("nScwAv"))
    }

    @Test fun raWithYaPhalaKeepsTheJoiner() {
        assertEquals("র\u200D্যাব", type("vZfh"))
        assertEquals("কার্য", type("jfwA"))
        assertEquals("ক্য", type("jZ"))
    }

    @Test fun aThenAaKarIsAa() {
        assertEquals("আম", type("Ffm"))
    }

    @Test fun commonWords() {
        assertEquals("বাংলাদেশ", type("hfQVfclM"))
        assertEquals("ভালোবাসা", type("HfcVfhfnf"))
        assertEquals("স্কুল", type("ngjsV"))
        assertEquals("ক্লাস", type("jgVfn"))
        assertEquals("শিক্ষক", type("dMjgNj"))
        assertEquals("প্রতিদিন", type("rzdkdlb"))
        assertEquals("কৃষক", type("jaNj"))
        assertEquals("ঋণ", type("gaB"))
        assertEquals("উৎসব", type("s\\nh"))
        assertEquals("দুঃখ", type("ls|J"))
    }
}
