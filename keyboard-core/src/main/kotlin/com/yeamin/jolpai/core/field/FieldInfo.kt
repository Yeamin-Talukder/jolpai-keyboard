package com.yeamin.jolpai.core.field

import android.text.InputType
import android.view.inputmethod.EditorInfo

enum class FieldKind { TEXT, EMAIL, URI, NUMBER, PHONE, DATETIME, RAW }

/** What the Enter key should do in the current field. */
enum class EnterAction { NEWLINE, GO, SEARCH, SEND, NEXT, DONE, PREVIOUS }

/**
 * Everything the keyboard needs to know about the focused text field, derived from
 * `EditorInfo.inputType` and `EditorInfo.imeOptions` by [FieldClassifier].
 */
data class FieldInfo(
    val kind: FieldKind = FieldKind.TEXT,
    val isPassword: Boolean = false,
    val multiline: Boolean = false,
    /** The app asked for no suggestions: words may be offered, never applied or learned. */
    val noSuggestions: Boolean = false,
    /** The app asked the keyboard not to learn (incognito tabs, banking apps). */
    val noPersonalizedLearning: Boolean = false,
    val enterAction: EnterAction = EnterAction.NEWLINE,
    /** The raw EditorInfo action id to send for [enterAction] (unused for NEWLINE). */
    val editorActionId: Int = EditorInfo.IME_ACTION_UNSPECIFIED,
) {
    /**
     * Sensitive fields get no learning and no clipboard capture; passwords get no suggestions
     * either (see [SuggestionPolicy]). See docs/ARCHITECTURE.md §8.
     */
    val isSensitive: Boolean get() = isPassword || noPersonalizedLearning

    companion object {
        val DEFAULT = FieldInfo()
    }
}

object FieldClassifier {

    fun classify(inputType: Int, imeOptions: Int): FieldInfo {
        val cls = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS

        val kind: FieldKind
        var password = false
        when (cls) {
            InputType.TYPE_CLASS_TEXT -> {
                kind = when (variation) {
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                    InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> FieldKind.EMAIL
                    InputType.TYPE_TEXT_VARIATION_URI -> FieldKind.URI
                    else -> FieldKind.TEXT
                }
                password = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            }
            InputType.TYPE_CLASS_NUMBER -> {
                kind = FieldKind.NUMBER
                password = variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            }
            InputType.TYPE_CLASS_PHONE -> kind = FieldKind.PHONE
            InputType.TYPE_CLASS_DATETIME -> kind = FieldKind.DATETIME
            else -> kind = FieldKind.RAW
        }

        val isText = cls == InputType.TYPE_CLASS_TEXT
        val multiline = isText && (flags and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        // Some apps (Instagram chats and comments, for one) set NO_SUGGESTIONS on ordinary writing
        // boxes. A box that also asks for sentence capitals, autocorrect or several lines is
        // meant for prose, so the flag is ignored there and autocorrect and learning work. Code,
        // captcha and similar fields lack these flags and keep it, which stops the keyboard from
        // changing or learning their text; password fields are handled separately.
        val proseFlags = InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_CAP_WORDS or
            InputType.TYPE_TEXT_FLAG_AUTO_CORRECT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        val looksLikeProse = (flags and proseFlags) != 0
        val noLearning = (imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        val actionId = imeOptions and EditorInfo.IME_MASK_ACTION
        // A search box wants suggestions whatever the app says (Facebook Lite sets the flag on its
        // search field); codes and captchas ask for Next or Done, not Search.
        val searchBox = actionId == EditorInfo.IME_ACTION_SEARCH && (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
        val noSuggestions = isText && !looksLikeProse && !searchBox && (flags and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        val enter = if ((imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
            EnterAction.NEWLINE
        } else {
            when (actionId) {
                EditorInfo.IME_ACTION_GO -> EnterAction.GO
                EditorInfo.IME_ACTION_SEARCH -> EnterAction.SEARCH
                EditorInfo.IME_ACTION_SEND -> EnterAction.SEND
                EditorInfo.IME_ACTION_NEXT -> EnterAction.NEXT
                EditorInfo.IME_ACTION_DONE -> EnterAction.DONE
                EditorInfo.IME_ACTION_PREVIOUS -> EnterAction.PREVIOUS
                else -> EnterAction.NEWLINE
            }
        }

        return FieldInfo(
            kind = kind,
            isPassword = password,
            multiline = multiline,
            noSuggestions = noSuggestions,
            noPersonalizedLearning = noLearning,
            enterAction = enter,
            editorActionId = actionId,
        )
    }
}
