package com.yeamin.jolpai.core

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.yeamin.jolpai.core.field.FieldClassifier
import com.yeamin.jolpai.core.field.FieldInfo
import com.yeamin.jolpai.core.field.FieldKind
import com.yeamin.jolpai.core.field.SuggestionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionPolicyTest {

    private val text = InputType.TYPE_CLASS_TEXT

    private fun policy(inputType: Int, imeOptions: Int = 0) = SuggestionPolicy.of(FieldClassifier.classify(inputType, imeOptions))

    private val textFlags = listOf(
        InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS, InputType.TYPE_TEXT_FLAG_AUTO_CORRECT,
        InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE, InputType.TYPE_TEXT_FLAG_MULTI_LINE,
        InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
    )

    /** Every mix of [textFlags], including none. */
    private val flagMixes = (0 until (1 shl textFlags.size)).map { mask ->
        textFlags.indices.filter { mask and (1 shl it) != 0 }.fold(0) { acc, i -> acc or textFlags[i] }
    }

    @Test fun `passwords and pins get nothing whatever the flags`() {
        val passwords = listOf(
            text or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            text or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            text or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        )
        passwords.forEach { p ->
            flagMixes.forEach { flags ->
                assertEquals(SuggestionPolicy.OFF, policy(p or flags))
                assertEquals(SuggestionPolicy.OFF, policy(p or flags, EditorInfo.IME_ACTION_SEARCH))
            }
        }
        assertEquals(SuggestionPolicy.OFF, policy(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
    }

    @Test fun `every other text field offers words`() {
        flagMixes.forEach { flags ->
            assertTrue(policy(text or flags).words)
            assertTrue(policy(text or InputType.TYPE_TEXT_VARIATION_URI or flags).words)
            assertTrue(policy(text or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS or flags).words)
            assertTrue(policy(text or InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT or flags).words)
        }
    }

    @Test fun `no suggestions stops changes and learning`() {
        val p = policy(text or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)
        assertTrue(p.words)
        assertFalse(p.autoCorrect)
        assertFalse(p.dictionaryDefault)
        assertFalse(p.learn)
        assertFalse(p.tools)
    }

    @Test fun `incognito never learns`() {
        val p = policy(text, EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)
        assertTrue(p.words)
        assertFalse(p.learn)
    }

    @Test fun `fields without words get nothing`() {
        listOf(FieldKind.NUMBER, FieldKind.PHONE, FieldKind.DATETIME, FieldKind.RAW).forEach {
            assertEquals(SuggestionPolicy.OFF, SuggestionPolicy.of(FieldInfo(kind = it)))
        }
    }
}
