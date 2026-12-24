package com.yeamin.jolpai.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Bundle
import android.util.Size
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InlineSuggestionsRequest
import android.view.inputmethod.InlineSuggestionsResponse
import android.widget.inline.InlinePresentationSpec
import androidx.annotation.RequiresApi
import androidx.autofill.inline.UiVersions
import androidx.autofill.inline.common.ImageViewStyle
import androidx.autofill.inline.common.TextViewStyle
import androidx.autofill.inline.common.ViewStyle
import androidx.autofill.inline.v1.InlineSuggestionUi

/**
 * Logins and codes from the user's password manager, shown in the bar above the keys (Android 11
 * and later). Android and the password manager draw each one: the keyboard gives a place and a
 * look, and can't read what is on it. A tap goes to the password manager, which fills the field.
 */
@RequiresApi(30)
object InlineAutofill {
    private const val MAX = 6
    private const val HEIGHT_DP = 36f

    @SuppressLint("RestrictedApi") // the builders are the library's documented way to give a style
    fun request(context: Context, palette: KeyboardPalette): InlineSuggestionsRequest {
        val density = context.resources.displayMetrics.density
        fun dp(v: Float) = (v * density).toInt()
        val chip = ViewStyle.Builder()
            .setBackground(Icon.createWithResource(context, R.drawable.autofill_chip).setTint(opaque(palette.key, palette.background)))
            .setPadding(dp(12f), 0, dp(12f), 0)
            .build()
        val style = InlineSuggestionUi.newStyleBuilder()
            .setSingleIconChipStyle(chip)
            .setChipStyle(chip)
            .setStartIconStyle(ImageViewStyle.Builder().setLayoutMargin(0, 0, dp(4f), 0).build())
            .setTitleStyle(TextViewStyle.Builder().setTextColor(palette.text).setTextSize(14f).build())
            .setSubtitleStyle(TextViewStyle.Builder().setTextColor(palette.hint).setTextSize(12f).build())
            .build()
        val styles: Bundle = UiVersions.newStylesBuilder().addStyle(style).build()
        val spec = InlinePresentationSpec.Builder(Size(dp(48f), dp(HEIGHT_DP)), Size(dp(260f), dp(HEIGHT_DP))).setStyle(styles).build()
        return InlineSuggestionsRequest.Builder(listOf(spec)).setMaxSuggestionCount(MAX).build()
    }

    /** Asks for each suggestion's view; [done] gets those that arrived, in order, once all have answered. */
    fun inflate(context: Context, response: InlineSuggestionsResponse, done: (List<View>) -> Unit) {
        val suggestions = response.inlineSuggestions
        if (suggestions.isEmpty()) return done(emptyList())
        val height = (HEIGHT_DP * context.resources.displayMetrics.density).toInt()
        val views = arrayOfNulls<View>(suggestions.size)
        var waiting = suggestions.size
        suggestions.forEachIndexed { i, suggestion ->
            val size = Size(ViewGroup.LayoutParams.WRAP_CONTENT, height)
            runCatching {
                suggestion.inflate(context, size, context.mainExecutor) { view ->
                    views[i] = view
                    if (--waiting == 0) done(views.filterNotNull())
                }
            }.onFailure { if (--waiting == 0) done(views.filterNotNull()) }
        }
    }

    /** The key colour as it looks over the keyboard: a see-through chip would show the app behind. */
    private fun opaque(color: Int, over: Int): Int =
        androidx.core.graphics.ColorUtils.compositeColors(color, over or Color.BLACK)
}
