package com.yeamin.jolpai.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import com.yeamin.jolpai.core.FindUi
import com.yeamin.jolpai.core.model.KeyAction

/**
 * Find and replace, above the toolbar like the translate box (the keys don't move). Top row: how
 * many places were found, whole words on or off, previous, next and close. Then two boxes, what to
 * find and what to put there; the keys type into the one with the caret, a tap picks the other.
 */
@SuppressLint("ViewConstructor") // built in code only
class FindCardView(
    context: Context,
    private val palette: KeyboardPalette,
    private val onAction: (KeyAction) -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = (v * density).toInt()

    private var model: FindUi? = null
    private var hiding = false

    private val status = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        setTextColor(palette.card.hint)
        isSingleLine = true
        ellipsize = TextUtils.TruncateAt.END
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val undo = textButton("Undo", filled = false) { onAction(KeyAction.UndoReplace) }
    private val wholeWords = textButton("Whole word", filled = false) { onAction(KeyAction.ToggleWholeWords) }
    private val previous = circle(KeyboardIcon.EXPAND_UP, "Previous match") { onAction(KeyAction.FindNext(back = true)) }
    private val next = circle(KeyboardIcon.COLLAPSE, "Next match") { onAction(KeyAction.FindNext()) }

    private val findBox = Box("Find", replacement = false)
    private val replaceBox = Box("Replace with", replacement = true)
    private val replaceOne = textButton("Replace", filled = false) { onAction(KeyAction.ReplaceOne) }
    private val replaceAll = textButton("All", filled = true) { onAction(KeyAction.ReplaceAll) }.apply { contentDescription = "Replace all" }

    init {
        orientation = VERTICAL
        setPadding(dp(10f), dp(8f), dp(10f), dp(6f))
        isClickable = true // touches on the card never fall through to the app
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply {
                setImageDrawable(KeyboardIcon.SEARCH.drawable(context, palette.card.accentText, 18 * density))
                scaleType = ImageView.ScaleType.CENTER
            }, LayoutParams(dp(26f), dp(30f)))
            addView(status, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(4f) })
            addView(undo, LayoutParams(LayoutParams.WRAP_CONTENT, dp(30f)).apply { leftMargin = dp(6f) })
            addView(wholeWords, LayoutParams(LayoutParams.WRAP_CONTENT, dp(30f)).apply { leftMargin = dp(6f) })
            for (b in listOf(previous, next, circle(KeyboardIcon.CLOSE, "Close find and replace") { onAction(KeyAction.EndFind) }))
                addView(b, LayoutParams(dp(32f), dp(32f)).apply { leftMargin = dp(6f) })
        }, LayoutParams(LayoutParams.MATCH_PARENT, dp(34f)))
        addView(findBox, LayoutParams(LayoutParams.MATCH_PARENT, dp(40f)).apply { topMargin = dp(6f) })
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(replaceBox, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
            addView(replaceOne, LayoutParams(LayoutParams.WRAP_CONTENT, dp(36f)).apply { leftMargin = dp(6f) })
            addView(replaceAll, LayoutParams(LayoutParams.WRAP_CONTENT, dp(36f)).apply { leftMargin = dp(6f) })
        }, LayoutParams(LayoutParams.MATCH_PARENT, dp(40f)).apply { topMargin = dp(6f) })
        visibility = GONE
    }

    fun render(m: FindUi) {
        model = m
        if (!isVisible || hiding) show()
        val found = m.count > 0
        status.text = when {
            !m.available -> "This app's text can't be searched"
            m.replaced > 0 -> "Replaced ${m.replaced}"
            m.find.isBlank() -> "Find and replace"
            !found -> "Not found"
            m.current > 0 -> "${m.current} of ${m.count}"
            else -> "${m.count} found"
        }
        undo.isVisible = m.canUndo
        // The room goes to Undo when there is something to undo.
        wholeWords.isVisible = !m.canUndo
        wholeWords.background = pill(if (m.wholeWords) palette.accent else palette.card.raised)
        wholeWords.setTextColor(if (m.wholeWords) palette.onAccent else palette.card.text)
        wholeWords.isSelected = m.wholeWords
        for (b in listOf(previous, next, replaceOne, replaceAll)) {
            b.isEnabled = found
            b.alpha = if (found) 1f else 0.4f
        }
        findBox.update()
        replaceBox.update()
    }

    private fun show() {
        hiding = false
        animate().cancel()
        visibility = VISIBLE
        alpha = 0f
        translationY = 14 * density
        animate().alpha(1f).translationY(0f).setDuration(240).setInterpolator(PathInterpolator(0.2f, 0.9f, 0.25f, 1f)).withEndAction(null).start()
        removeCallbacks(blink)
        postDelayed(blink, CARET_MS)
    }

    fun hide() {
        if (!isVisible || hiding) return
        hiding = true
        removeCallbacks(blink)
        animate().cancel()
        animate().alpha(0f).translationY(12 * density).setDuration(170).setInterpolator(DecelerateInterpolator()).withEndAction {
            visibility = GONE
            alpha = 1f
            translationY = 0f
            hiding = false
        }.start()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(blink)
        super.onDetachedFromWindow()
    }

    private var caretOn = true
    private val blink = object : Runnable {
        override fun run() {
            caretOn = !caretOn
            findBox.update()
            replaceBox.update()
            postDelayed(this, CARET_MS)
        }
    }

    // ------------------------------------------------------------------ pieces

    /** One of the two boxes: its text with a blinking caret while the keys type into it. */
    private inner class Box(private val hint: String, private val replacement: Boolean) : FrameLayout(context) {
        private val outline = GradientDrawable().apply { cornerRadius = 14 * density; setColor(palette.card.surface) }
        private val label = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(palette.card.text)
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.START // keep the end, where you are typing, in view
            gravity = Gravity.CENTER_VERTICAL
        }
        private val clear = ImageView(context).apply {
            setImageDrawable(KeyboardIcon.CLOSE.drawable(context, palette.card.hint, 16 * density))
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = "Clear"
            setOnClickListener { onAction(KeyAction.ClearFind) }
        }

        init {
            background = outline
            addView(label, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT).apply { leftMargin = dp(14f); rightMargin = dp(36f) })
            addView(clear, LayoutParams(dp(36f), dp(36f), Gravity.END or Gravity.CENTER_VERTICAL))
            setOnClickListener { onAction(KeyAction.FindFocus(replacement)) }
        }

        fun update() {
            val m = model ?: return
            val typed = if (replacement) m.replacement else m.find
            val active = m.inReplacement == replacement
            val sb = SpannableStringBuilder(typed)
            fun color(from: Int, c: Int) = sb.setSpan(ForegroundColorSpan(c), from, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (active) {
                sb.append(CARET)
                color(typed.length, if (caretOn) palette.card.accentText else 0)
            }
            if (typed.isEmpty()) {
                val from = sb.length
                sb.append(hint)
                color(from, palette.card.hint)
            }
            label.text = sb
            contentDescription = "$hint: $typed"
            clear.isVisible = active && typed.isNotEmpty()
            outline.setStroke(dp(if (active) 1.5f else 1f).coerceAtLeast(1), if (active) palette.accent else ColorUtils.setAlphaComponent(palette.card.hint, 0x40))
        }
    }

    private fun pill(color: Int) = RippleDrawable(
        ColorStateList.valueOf(palette.keyPressed),
        GradientDrawable().apply { cornerRadius = 100 * density; setColor(color) },
        null,
    )

    private fun textButton(title: String, filled: Boolean, onClick: () -> Unit) = TextView(context).apply {
        text = title
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        setTextColor(if (filled) palette.onAccent else palette.card.text)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        gravity = Gravity.CENTER
        isSingleLine = true
        setPadding(dp(12f), 0, dp(12f), 0)
        background = pill(if (filled) palette.accent else palette.card.raised)
        setOnClickListener { onClick() }
    }

    private fun circle(icon: KeyboardIcon, description: String, onClick: () -> Unit) = ImageView(context).apply {
        setImageDrawable(icon.drawable(context, palette.card.text, 20 * density))
        scaleType = ImageView.ScaleType.CENTER
        contentDescription = description
        background = pill(palette.card.raised)
        setOnClickListener { onClick() }
    }

    private companion object {
        const val CARET = "▏"
        const val CARET_MS = 530L
    }
}
