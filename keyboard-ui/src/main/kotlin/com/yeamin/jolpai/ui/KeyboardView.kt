package com.yeamin.jolpai.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.view.accessibility.AccessibilityManager
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withScale
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.customview.widget.ExploreByTouchHelper
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import com.yeamin.jolpai.core.model.EditCommand
import com.yeamin.jolpai.core.model.Key
import com.yeamin.jolpai.core.model.KeyAction
import com.yeamin.jolpai.core.model.KeyIcon
import com.yeamin.jolpai.core.model.KeyStyle
import com.yeamin.jolpai.core.model.KeyboardLayout
import com.yeamin.jolpai.core.model.ShiftState
import com.yeamin.jolpai.core.touch.TouchCalibration
import com.yeamin.jolpai.core.gesture.EnterHold
import com.yeamin.jolpai.core.gesture.EnterHoldGesture
import com.yeamin.jolpai.core.gesture.GestureDispatcher
import com.yeamin.jolpai.core.gesture.GestureType
import com.yeamin.jolpai.core.gesture.GestureZone
import com.yeamin.jolpai.core.gesture.SwipeClassifier
import com.yeamin.jolpai.core.touch.TouchResolver
import com.yeamin.jolpai.core.touch.TouchTarget
import com.yeamin.jolpai.suggest.NextChars
import com.yeamin.jolpai.suggest.GlidePath
import android.os.SystemClock

/**
 * The key grid, drawn directly on a Canvas for the lowest possible latency.
 *
 * Touch model:
 * - Character keys commit on release. If another finger lands while one is still down
 *   (fast two-thumb typing), the earlier key is committed at that moment so the order of
 *   letters always matches the order of presses.
 * - Delete acts on press, then repeats while held.
 * - Holding a key that has choices opens them above the key; slide to pick, release to commit.
 * - Sliding a finger from one character key to another moves the press to the new key.
 *
 * Nothing in [onDraw] or the touch path allocates, apart from objects created once per press.
 *
 * Accessibility: keys are not separate views, so each key is exposed to TalkBack as a
 * virtual view ([ExploreByTouchHelper]) with a spoken name ([KeyAccessibility]). With
 * TalkBack's touch exploration on, lifting the finger over a key types it ("lift to type"),
 * and double-tap also works. Taps are handled in [onTouchEvent] per pointer, which is why the
 * performClick lint check doesn't apply here.
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility") // created in code only; see note above
class KeyboardView(context: Context, private val palette: KeyboardPalette) : View(context) {

    fun interface Listener {
        fun onKeyAction(action: KeyAction)
    }

    var listener: Listener? = null

    /** Vibration and sound for presses; null uses the plain system key haptic. */
    var feedback: KeyFeedback? = null

    /**
     * Told about each key as a finger comes down on it, for theme press effects: its drawn
     * bounds, the touch point, and the letter it shows (null for Space, Shift and other keys
     * that don't type one character).
     */
    var onKeyPressed: ((key: RectF, x: Float, y: Float, letter: String?) -> Unit)? = null

    /** The typeface letters are drawn in (the chosen key font). */
    val letterTypeface: Typeface get() = regular

    /** Corner radius of the keys, in px. */
    val keyCorner: Float get() = radius
    var popup: KeyPopupView? = null

    private class Cell(val key: Key, val hit: RectF, val draw: RectF) {
        // Prepared once, so drawing doesn't build strings.
        val label: String = DisplayLabel.of(key.label)
        val hint: String? = key.hint?.let(DisplayLabel::of)
        // Bangla labels use the Bangla letters font (they differ when the fonts are mixed).
        val bangla: Boolean = DisplayLabel.isBangla(label)
        val hintBangla: Boolean = hint != null && DisplayLabel.isBangla(hint)
    }

    private var layout = KeyboardLayout(emptyList())
    private var shift = ShiftState.OFF
    private var cells: List<Cell> = emptyList()
    private var targets: List<TouchTarget> = emptyList()

    /** Next-letter probabilities: likely letters win touches near their edges (predictive touch). */
    var nextChars: NextChars? = null

    /** This user's learned touch offsets, used with [nextChars]; learned from while [learnTouches]. */
    var calibration: TouchCalibration? = null
    var learnTouches = false

    private class Tap(val char: Char, val x: Float, val y: Float, val time: Long)
    private var lastTap: Tap? = null
    private var correction: Tap? = null

    private val density = resources.displayMetrics.density
    private val padH = 3 * density
    private val padV = 4 * density

    // Key shape and spacing come from the theme: the gap is split between neighbours.
    private val gapH = palette.keyGapDp / 2 * density
    private val gapV = (palette.keyGapDp / 2 + 2) * density
    private val radius = palette.keyRadiusDp * density

    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.shadow }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
        color = palette.border ?: 0
    }
    // Liquid glass: a unit-height gradient, stretched over each key with a matrix.
    private val glassMatrix = android.graphics.Matrix()
    private val glassShine = android.graphics.LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(0x66FFFFFF, 0x1AFFFFFF, 0x00FFFFFF, 0x14000000),
        floatArrayOf(0f, 0.35f, 0.6f, 1f), android.graphics.Shader.TileMode.CLAMP,
    )
    private val glassRim = android.graphics.LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(0xE6FFFFFF.toInt(), 0x66FFFFFF, 0x33FFFFFF),
        floatArrayOf(0f, 0.5f, 1f), android.graphics.Shader.TileMode.CLAMP,
    )
    private val glassShinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = glassShine }
    private val glassRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
        shader = glassRim
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        if (palette.boldLabels) typeface = Typeface.DEFAULT_BOLD
    }
    // The small corner symbols (a @, s #, 1 ১ …): big, solid and medium weight enough to read at a
    // glance on any theme, halfway between the hint and label colours.
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        color = ColorUtils.blendARGB(palette.hint, palette.text, 0.5f)
        textSize = sp(11.5f) * palette.labelScale
    }
    // Colour roles for icons: 0 = label, 1 = on the accent colour, 2 = accent.
    private val icons = KeyIconCache(context, intArrayOf(palette.text, palette.onAccent, palette.accent))
    private var regular: Typeface = if (palette.boldLabels) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    private var medium: Typeface = if (palette.boldLabels) Typeface.DEFAULT_BOLD else Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private var banglaRegular: Typeface = regular
    private var banglaMedium: Typeface = medium
    private var hintTypeface: Typeface = Typeface.DEFAULT
    private var banglaHintTypeface: Typeface = Typeface.DEFAULT

    /**
     * Uses the chosen key fonts (regular for letters, medium for labels): [fonts] for English
     * letters and other labels, [bangla] for Bangla ones; null means the phone's font. Bold labels
     * stay bold.
     */
    fun setKeyFont(fonts: Pair<Typeface, Typeface>?, bangla: Pair<Typeface, Typeface>? = fonts) {
        val bold = palette.boldLabels
        val defaultRegular = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        val defaultMedium = if (bold) Typeface.DEFAULT_BOLD else Typeface.create("sans-serif-medium", Typeface.NORMAL)
        regular = fonts?.first?.let { if (bold) KeyFonts.bold(it) else it } ?: defaultRegular
        medium = fonts?.second?.let { if (bold) KeyFonts.bold(it) else it } ?: defaultMedium
        banglaRegular = bangla?.first?.let { if (bold) KeyFonts.bold(it) else it } ?: defaultRegular
        banglaMedium = bangla?.second?.let { if (bold) KeyFonts.bold(it) else it } ?: defaultMedium
        hintTypeface = fonts?.second ?: Typeface.create("sans-serif-medium", Typeface.NORMAL)
        banglaHintTypeface = bangla?.second ?: Typeface.create("sans-serif-medium", Typeface.NORMAL)
        invalidate()
    }

    /**
     * Split keys: the left half of every row moves left and the right half moves right, leaving a
     * gap in the middle for wide screens (keys that cross the middle, like space, span the gap).
     */
    var split: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                computeCells()
                invalidate()
            }
        }

    /** Keyboard height relative to normal (from the size setting), e.g. 1.1 = 10 % taller. */
    var heightScale: Float = 1f
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
            }
        }

    private val handler = Handler(Looper.getMainLooper())
    private val pointers = HashMap<Int, Pointer>(4)
    private val location = IntArray(2)
    private val popupLocation = IntArray(2)

    private inner class Pointer(val id: Int, var cell: Cell?, val downX: Float, val downY: Float) {
        /** The key first pressed (the finger may slide to another). */
        val firstCell = cell
        var showingChoices = false
        var repeating = false
        var consumed = false

        /** A space-bar or backspace swipe is in progress; [swipeSteps] steps were emitted so far. */
        var swiping = false
        var swipeSteps = 0
        val longPress = Runnable { onLongPress(this) }
        val repeat = Runnable { onRepeat(this) }

        /** Space held still: trackpad mode. [trackX]/[trackY] are where the last cursor step happened. */
        var trackpad = false
        var lastX = downX
        var lastY = downY
        var trackX = 0f
        var trackY = 0f
        val trackpadStart = Runnable { onTrackpad(this) }

        /** A long-press gesture shortcut on this key (instead of its menu). */
        val gestureHold = Runnable { onGestureHold(this) }

        /** Long-press Enter (emoji / slide to select), when this touch started on Enter and it is on. */
        var enterGesture: EnterHoldGesture? = null

        /** Swipe typing: the finger's path so far (x, y pairs) when it started on a letter, else null. */
        var trail: FloatList? = null

        /** The finger has gone far enough over the letters to be typing a word. */
        var gliding = false
        val enterHoldStart = Runnable { onEnterHold(this) }
    }

    /** A growing list of floats, without boxing one per touch event. */
    private class FloatList {
        var values = FloatArray(256)
        var size = 0
        fun add(v: Float) {
            if (size == values.size) values = values.copyOf(size * 2)
            values[size++] = v
        }
    }

    /** Swipe typing is on: sliding over the letters types a word instead of picking the key slid to. */
    var glide = false

    private val glidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = palette.accent
    }

    /** Follows a finger that started on a letter. True once it is swiping a word. */
    private fun moveGlide(p: Pointer, x: Float, y: Float): Boolean {
        val trail = p.trail ?: return false
        if (p.consumed || p.showingChoices) return false
        trail.add(x)
        trail.add(y)
        if (p.gliding) {
            invalidate()
            return true
        }
        val key = p.firstCell?.hit ?: return false
        val away = kotlin.math.hypot(x - p.downX, y - p.downY)
        // A moving finger isn't holding the key: its menu must not open halfway through a word.
        if (away > key.width() * GLIDE_SLOP) handler.removeCallbacks(p.longPress)
        if (away < key.width() * GLIDE_START || pointers.size > 1) return false
        p.gliding = true
        p.cell = p.firstCell
        handler.removeCallbacks(p.longPress)
        popup?.hidePreview()
        invalidate()
        return true
    }

    private fun endGlide(p: Pointer) {
        val trail = p.trail ?: return
        val n = trail.size / 2
        val keyX = FloatArray(26) { Float.NaN }
        val keyY = FloatArray(26) { Float.NaN }
        var keyWidth = 0f
        var rowHeight = 0f
        for (cell in cells) {
            val c = letterOf(cell.key) ?: continue
            if (c !in 'a'..'z') continue
            keyX[c - 'a'] = cell.draw.centerX()
            keyY[c - 'a'] = cell.draw.centerY()
            keyWidth = cell.draw.width() + 2 * gapH
            rowHeight = cell.draw.height() + 2 * gapV
        }
        if (keyWidth <= 0f || n < 2) return
        emit(KeyAction.Glide(GlidePath(FloatArray(n) { trail.values[2 * it] }, FloatArray(n) { trail.values[2 * it + 1] }, keyX, keyY, keyWidth, rowHeight)))
    }

    /** The end of the path being swiped, thinning out behind the finger. */
    private fun drawTrail(canvas: Canvas) {
        for (p in pointers.values) {
            if (!p.gliding || p.consumed) continue
            val t = p.trail ?: continue
            val v = t.values
            var left = TRAIL_DP * density
            var i = t.size - 2
            while (i >= 2 && left > 0f) {
                val f = left / (TRAIL_DP * density)
                glidePaint.strokeWidth = (2f + 5f * f) * density
                glidePaint.alpha = (200 * f).toInt()
                canvas.drawLine(v[i], v[i + 1], v[i - 2], v[i - 1], glidePaint)
                left -= kotlin.math.hypot(v[i] - v[i - 2], v[i + 1] - v[i - 1])
                i -= 2
            }
        }
    }

    /** Long-press Enter options; null when off (and in password fields). */
    var enterHold: EnterHold? = null

    /** Enter held this long counts as a hold (Custom gestures → Enter hold time); never under [ENTER_HOLD_MIN_MS], so a tap still sends. */
    private val enterHoldMs: Long get() = maxOf(enterHold?.holdMs ?: ENTER_HOLD_MIN_MS, ENTER_HOLD_MIN_MS)

    private fun onEnterHold(p: Pointer) {
        val g = p.enterGesture ?: return
        if (!pointers.containsValue(p) || p.consumed) return
        val actions = g.onHold(p.lastX, p.lastY)
        if (actions.any { it is KeyAction.ShowPanel || it is KeyAction.Shortcut }) {
            feedback?.panelOpen(this) ?: performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        } else {
            feedback?.longPress(this) ?: performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        actions.forEach(::emit)
        invalidate()
    }

    /** Moves while Enter is held: selection steps, with a tick for each. */
    private fun moveEnterHold(p: Pointer, g: EnterHoldGesture, x: Float, y: Float) {
        val actions = g.onMove(x, y)
        if (actions.isEmpty()) return
        actions.forEach(::emit)
        stepTick()
    }

    /** Custom gesture shortcuts; null when off. */
    var gestures: GestureDispatcher? = null
        set(value) {
            if (value == null) flushPendingTap()
            field = value
        }

    /** A tap held back to see if it becomes a double-tap shortcut. */
    private class PendingTap(val cell: Cell, val action: KeyAction, val zone: GestureZone)
    private var pendingTap: PendingTap? = null
    private val flushPending = Runnable { flushPendingTap() }

    private fun flushPendingTap() {
        val pending = pendingTap ?: return
        pendingTap = null
        handler.removeCallbacks(flushPending)
        emit(pending.action)
    }

    /** Runs a recognised gesture: ends this touch (nothing else will come of it) and emits once. */
    private fun fireGesture(p: Pointer, action: KeyAction) {
        p.consumed = true
        handler.removeCallbacks(p.longPress)
        handler.removeCallbacks(p.repeat)
        handler.removeCallbacks(p.trackpadStart)
        handler.removeCallbacks(p.gestureHold)
        popup?.hideAll()
        feedback?.longPress(this) ?: performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        emit(action)
        invalidate()
    }

    private fun onGestureHold(p: Pointer) {
        if (!pointers.containsValue(p) || p.consumed || p.swiping || p.trackpad || p.showingChoices) return
        val zone = p.firstCell?.key?.zone ?: return
        gestures?.actionFor(zone, GestureType.LONG_PRESS)?.let { fireGesture(p, it) }
    }

    /** A swipe shortcut from this touch, once it is long and straight enough. */
    private fun checkSwipeGesture(p: Pointer, x: Float, y: Float): Boolean {
        val g = gestures ?: return false
        if (p.consumed || p.swiping || p.trackpad || p.showingChoices || p.repeating) return false
        val zone = p.firstCell?.key?.zone ?: return false
        if (!g.hasSwipe(zone)) return false
        val t = g.thresholds
        val dir = SwipeClassifier.classify(x - p.downX, y - p.downY, t.minSwipeDp * density, t.dominance) ?: return false
        val action = g.actionFor(zone, GestureType.swipe(dir)) ?: return false
        fireGesture(p, action)
        return true
    }

    /** True when a shortcut owns swipes this way, so the built-in swipe must not start. */
    private fun gestureOwns(zone: GestureZone?, dx: Float, dy: Float): Boolean {
        val g = gestures ?: return false
        if (zone == null) return false
        if (kotlin.math.abs(dy) > kotlin.math.abs(dx)) return g.hasVerticalSwipe(zone)
        return g.bindingFor(zone, if (dx < 0) GestureType.SWIPE_LEFT else GestureType.SWIPE_RIGHT) != null
    }

    /**
     * Swipe along the space bar to move the cursor (Gboard), and swipe left from backspace to
     * select words: move back right to shrink the range, release to delete it. When on,
     * backspace deletes on release instead of on press, so a swipe doesn't first delete a character.
     */
    var cursorSwipe = true

    /** Ridmik look: a slide along the space bar changes the language (once per slide). */
    var spaceLanguageSwipe = false

    /** In trackpad mode (hold the space bar), moving up and down moves between lines. */
    var trackpadVertical = true

    /** Hold time before a key shows its hidden characters (user setting). */
    var longPressMs = LONG_PRESS_MS

    /** True while a finger is in trackpad mode: keys are drawn blank, like iOS. */
    private var trackpadActive = false

    private val swipeStart = 14 * density
    private val cursorStep = 11 * density
    private val wordStep = 26 * density
    private val trackStepX = 8 * density
    private val trackStepY = 28 * density

    /** Exposes every key to accessibility services as its own virtual view. */
    private val accessibility = object : ExploreByTouchHelper(this) {
        override fun getVirtualViewAt(x: Float, y: Float): Int {
            val i = cells.indexOfFirst { it.hit.contains(x, y) }
            return if (i >= 0) i else INVALID_ID
        }

        override fun getVisibleVirtualViews(virtualViewIds: MutableList<Int>) {
            cells.indices.forEach { virtualViewIds.add(it) }
        }

        override fun onPopulateNodeForVirtualView(virtualViewId: Int, node: AccessibilityNodeInfoCompat) {
            val cell = cells.getOrNull(virtualViewId)
            if (cell == null) {
                node.contentDescription = ""
                node.setBoundsInParent(Rect(0, 0, 1, 1))
                return
            }
            node.contentDescription = KeyAccessibility.description(cell.key, shift)
            node.setBoundsInParent(Rect().also { cell.draw.roundOut(it) })
            node.className = "android.widget.Button"
            node.addAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK)
        }

        override fun onPerformActionForVirtualView(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
            if (action != AccessibilityNodeInfoCompat.ACTION_CLICK) return false
            val cell = cells.getOrNull(virtualViewId) ?: return false
            emit(cell.key.action)
            return true
        }
    }

    private val accessibilityManager = context.getSystemService(AccessibilityManager::class.java)

    init {
        contentDescription = "Keyboard"
        ViewCompat.setAccessibilityDelegate(this, accessibility)
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        // TalkBack "lift to type": exploring ends with the finger over a key → type that key.
        if (event.actionMasked == MotionEvent.ACTION_HOVER_EXIT && accessibilityManager?.isTouchExplorationEnabled == true) {
            val inside = event.x >= 0 && event.y >= 0 && event.x < width && event.y < height
            if (inside) findCell(event.x, event.y)?.let { emit(it.key.action) }
        }
        return accessibility.dispatchHoverEvent(event) || super.dispatchHoverEvent(event)
    }

    fun setKeyboard(newLayout: KeyboardLayout, newShift: ShiftState) {
        val changed = newLayout !== layout || newShift != shift
        if (newLayout !== layout) {
            val rowsChanged = newLayout.rows.size != layout.rows.size
            layout = newLayout
            computeCells()
            if (rowsChanged) requestLayout()
        }
        shift = newShift
        invalidate()
        if (changed) accessibility.invalidateRoot()
    }

    /** Ends every touch in progress, e.g. when the keyboard is hidden. */
    fun cancelTouches() {
        pointers.values.forEach {
            handler.removeCallbacks(it.longPress)
            handler.removeCallbacks(it.repeat)
            handler.removeCallbacks(it.trackpadStart)
            handler.removeCallbacks(it.gestureHold)
            handler.removeCallbacks(it.enterHoldStart)
        }
        val ended = pointers.values.flatMap { it.enterGesture?.onCancel().orEmpty() }
        pointers.clear()
        ended.forEach(::emit)
        trackpadActive = false
        flushPendingTap()
        popup?.hideAll()
        invalidate()
    }

    private val rowHeight: Float
        get() {
            val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            // A number row adds a fifth row; keep the keyboard's total height about the same.
            val rowsFactor = if (layout.rows.size > 4) 4f / layout.rows.size * 1.12f else 1f
            // dp already follow the screen width (UniformScale), so rows keep their shape on every phone.
            return (if (landscape) 44 else 56) * density * heightScale * rowsFactor.coerceAtMost(1f)
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val rows = layout.rows.size.coerceAtLeast(4)
        setMeasuredDimension(width, (rows * rowHeight + 2 * padV).toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = computeCells()

    private fun computeCells() {
        if (width == 0 || layout.rows.isEmpty()) {
            cells = emptyList()
            return
        }
        val unit = (width - 2 * padH) / layout.units
        val rh = rowHeight
        val out = ArrayList<Cell>()
        // Split: squeeze each half towards its side, opening a gap in the middle.
        val gap = if (split) width * SPLIT_GAP else 0f
        val squeeze = (width - gap) / width
        val middle = width / 2f
        fun fx(x: Float): Float = if (!split) x else if (x <= middle) x * squeeze else x * squeeze + gap
        layout.rows.forEachIndexed { r, row ->
            val top = padV + r * rh
            var x = padH + (layout.units - row.units) / 2f * unit
            row.keys.forEachIndexed { i, key ->
                val left = fx(x)
                val right = fx(x + key.width * unit)
                // Edge keys own the margin beside them, so a tap near the edge still hits a key.
                val hitLeft = if (i == 0) 0f else left
                val hitRight = if (i == row.keys.lastIndex) width.toFloat() else right
                out += Cell(
                    key = key,
                    hit = RectF(hitLeft, if (r == 0) 0f else top, hitRight, if (r == layout.rows.lastIndex) height.toFloat().coerceAtLeast(top + rh) else top + rh),
                    draw = RectF(left + gapH, top + gapV, right - gapH, top + rh - gapV),
                )
                x += key.width * unit
            }
        }
        cells = out
        resetPress()
        targets = out.map { TouchTarget(it.draw.left, it.draw.top, it.draw.right, it.draw.bottom, letterOf(it.key)) }
    }

    /** The lower-case character a letter key types (its first character), or null for other keys. */
    private fun letterOf(key: Key): Char? {
        val text = (key.action as? KeyAction.Text)?.text ?: return null
        return if (key.style == KeyStyle.CHARACTER && text.isNotEmpty()) text[0].lowercaseChar() else null
    }

    // ------------------------------------------------------------------ drawing

    // Soft key presses: each key has a press amount (0 up … 1 fully down) that rises quickly when
    // touched and eases back after release, so keys sink and spring back instead of blinking.
    private var press = FloatArray(0)
    private var lastFrame = 0L

    override fun onDraw(canvas: Canvas) = traced("Jolpai.drawKeys") { drawKeys(canvas) }

    private fun drawKeys(canvas: Canvas) {
        if (press.size != cells.size) resetPress()
        val now = android.os.SystemClock.uptimeMillis()
        val dt = if (lastFrame == 0L) FRAME_MS else (now - lastFrame).coerceIn(0L, 64L).toFloat()
        lastFrame = now
        var animating = false
        for (i in cells.indices) {
            val cell = cells[i]
            val down = isPressed(cell)
            var a = press[i]
            if (down && a < 1f) a = (a + dt / PRESS_IN_MS).coerceAtMost(1f)
            if (!down && a > 0f) a = (a - dt / PRESS_OUT_MS).coerceAtLeast(0f)
            press[i] = a
            if ((down && a < 1f) || (!down && a > 0f)) animating = true
            val e = a * a * (3 - 2 * a) // smoothstep: gentle start and end
            val sp = springiness
            if (sp != null) {
                // Bouncy keys: a spring per key squashes it from the top (its base stays put)
                // and lets it wobble back when released.
                val target = if (down) 1f else 0f
                com.yeamin.jolpai.theme.RubberSpring.step(rubberPos, rubberVel, i, target, dt, sp)
                if (!com.yeamin.jolpai.theme.RubberSpring.settled(rubberPos[i], rubberVel[i], target)) animating = true
                val s = rubberPos[i]
                canvas.withScale(
                    com.yeamin.jolpai.theme.RubberSpring.scaleX(s, sp), com.yeamin.jolpai.theme.RubberSpring.scaleY(s, sp),
                    cell.draw.centerX(), cell.draw.bottom,
                ) { drawKey(this, cell, e) }
            } else {
                val scale = 1f - PRESS_SCALE * e
                canvas.withScale(scale, scale, cell.draw.centerX(), cell.draw.centerY()) { drawKey(this, cell, e) }
            }
        }
        drawTrail(canvas)
        if (animating) postInvalidateOnAnimation() else lastFrame = 0L
    }

    /**
     * The spring of a bouncy-key theme (Rubber, Squish, Jelly), or null for the plain sink, which
     * is also used when the phone's animations are turned off.
     */
    private val springiness = com.yeamin.jolpai.theme.RubberSpring.forEffect(palette.pressEffect)
        ?.takeIf { android.animation.ValueAnimator.areAnimatorsEnabled() }
    private var rubberPos = FloatArray(0)
    private var rubberVel = FloatArray(0)

    /** Keeps one press amount (and rubber spring) per key (normally sized when the keys are laid out). */
    private fun resetPress() {
        press = FloatArray(cells.size)
        rubberPos = FloatArray(cells.size)
        rubberVel = FloatArray(cells.size)
    }

    private fun drawKey(canvas: Canvas, cell: Cell, pressAmount: Float) {
        val key = cell.key
        val pressed = pressAmount > 0f
        // Enter is always the accent key (the one action you look for); caps lock lights up too.
        val enter = key.style == KeyStyle.ENTER || key.style == KeyStyle.ENTER_ACTION
        val accentBg = enter || (key.style == KeyStyle.SHIFT && shift == ShiftState.LOCKED)
        val base = when {
            accentBg -> palette.accent
            key.style == KeyStyle.CHARACTER || key.style == KeyStyle.SPACE -> palette.key
            else -> palette.functionKey
        }
        keyPaint.color = if (accentBg || !pressed) base else ColorUtils.blendARGB(base, palette.keyPressed, pressAmount)
        if (palette.keyOpacity < 1f && !accentBg) {
            keyPaint.alpha = (keyPaint.alpha * palette.keyOpacity).toInt()
        }
        val r = cell.draw
        // The shadow shrinks as the key goes down, so it looks pressed into the board.
        if (palette.drawShadow && !accentBg) {
            val drop = density * 1.5f * (1f - pressAmount)
            if (drop > 0.2f) canvas.drawRoundRect(r.left, r.top + drop, r.right, r.bottom + drop, radius, radius, shadowPaint)
        }
        canvas.drawRoundRect(r, radius, radius, keyPaint)
        if (accentBg && pressed) {
            // A pressed accent key darkens instead of losing its colour.
            keyPaint.color = ColorUtils.setAlphaComponent(PRESSED_TINT, (0x33 * pressAmount).toInt())
            canvas.drawRoundRect(r, radius, radius, keyPaint)
        }
        if (palette.glass && !accentBg) {
            glassMatrix.setScale(1f, r.height())
            glassMatrix.postTranslate(0f, r.top)
            glassShine.setLocalMatrix(glassMatrix)
            glassRim.setLocalMatrix(glassMatrix)
            canvas.drawRoundRect(r, radius, radius, glassShinePaint)
            canvas.drawRoundRect(r, radius, radius, glassRimPaint)
        } else if (palette.border != null && !accentBg) canvas.drawRoundRect(r, radius, radius, borderPaint)

        // Trackpad mode: blank keys, so it is clear the keyboard is now a touchpad.
        if (trackpadActive) return

        val shiftOn = key.style == KeyStyle.SHIFT && shift == ShiftState.ON
        val icon = key.icon?.let(::keyboardIcon)
        if (icon != null) {
            val role = when {
                accentBg -> 1
                shiftOn -> 2
                else -> 0
            }
            val size = (palette.labelScale * ICON_DP * density).coerceAtMost(r.height() * 0.62f)
            icons.draw(canvas, icon, role, r.centerX(), r.centerY(), size)
        } else {
            labelPaint.color = when {
                accentBg -> palette.onAccent
                key.style == KeyStyle.SPACE -> palette.hint
                else -> palette.text
            }
            labelPaint.textSize = labelSize(key)
            labelPaint.typeface = when {
                key.style == KeyStyle.CHARACTER -> if (cell.bangla) banglaRegular else regular
                else -> if (cell.bangla) banglaMedium else medium
            }
            val fm = labelPaint.fontMetrics
            val baseline = r.centerY() - (fm.ascent + fm.descent) / 2
            if (DisplayLabel.isSign(cell.label)) DisplayLabel.drawSignCentered(canvas, cell.label, r.centerX(), r.centerY(), labelPaint)
            else canvas.drawText(cell.label, r.centerX(), baseline, labelPaint)
        }

        cell.hint?.let { hint ->
            hintPaint.typeface = if (cell.hintBangla) banglaHintTypeface else hintTypeface
            if (DisplayLabel.isSign(hint)) DisplayLabel.drawSignTopRight(canvas, hint, r.right - 5 * density, r.top + 5 * density, hintPaint)
            else canvas.drawText(hint, r.right - 5 * density, r.top + 2 * density - hintPaint.ascent() * 0.92f, hintPaint)
        }
    }

    private fun keyboardIcon(icon: KeyIcon): KeyboardIcon = when (icon) {
        KeyIcon.SHIFT -> when (shift) {
            ShiftState.OFF -> KeyboardIcon.SHIFT
            ShiftState.ON -> KeyboardIcon.SHIFT_ON
            ShiftState.LOCKED -> KeyboardIcon.CAPS_LOCK
        }
        KeyIcon.DELETE -> KeyboardIcon.BACKSPACE
        KeyIcon.ENTER -> KeyboardIcon.ENTER
        KeyIcon.GO -> KeyboardIcon.GO
        KeyIcon.SEARCH -> KeyboardIcon.SEARCH
        KeyIcon.SEND -> KeyboardIcon.SEND
        KeyIcon.NEXT -> KeyboardIcon.NEXT
        KeyIcon.PREVIOUS -> KeyboardIcon.PREVIOUS
        KeyIcon.DONE -> KeyboardIcon.DONE
        KeyIcon.LANGUAGE -> KeyboardIcon.LANGUAGE
        KeyIcon.EMOJI -> KeyboardIcon.EMOJI
    }

    private fun labelSize(key: Key): Float = palette.labelScale * when {
        key.style == KeyStyle.SPACE -> sp(13f)
        key.label.length > 2 -> sp(15f)
        key.style == KeyStyle.CHARACTER -> sp(23f)
        else -> sp(20f)
    }

    private fun isPressed(cell: Cell): Boolean {
        for (p in pointers.values) {
            val c = p.cell ?: continue
            if (!p.consumed && !p.showingChoices && c.hit == cell.hit) return true
        }
        return false
    }

    /**
     * Text size on keys. Keys are fixed-size boxes, so a larger phone font size doesn't grow the
     * labels (as on Gboard): letters and their corner symbols ran into each other. A smaller one
     * still shrinks them a little.
     */
    private fun sp(value: Float): Float {
        val fontScale = resources.configuration.fontScale.coerceIn(0.85f, MAX_KEY_FONT_SCALE)
        return value * resources.displayMetrics.density * fontScale
    }

    // ------------------------------------------------------------------ touch

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = event.actionIndex
                PerfProbe.listener?.onTouchDown(event.eventTime)
                pointerDown(event.getPointerId(i), event.getX(i), event.getY(i))
            }
            MotionEvent.ACTION_MOVE -> for (i in 0 until event.pointerCount) {
                // A swipe's path also needs the points between two frames.
                val p = pointers[event.getPointerId(i)]
                if (p?.trail != null) for (h in 0 until event.historySize) moveGlide(p, event.getHistoricalX(i, h), event.getHistoricalY(i, h))
                pointerMove(event.getPointerId(i), event.getX(i), event.getY(i))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> pointerUp(event.getPointerId(event.actionIndex))
            MotionEvent.ACTION_CANCEL -> cancelTouches()
        }
        return true
    }

    /** The key a new touch meant: the key under the finger, adjusted by predictive touch. */
    private fun resolveTouch(x: Float, y: Float): Cell? {
        val cx = x.coerceIn(0f, (width - 1).toFloat())
        val cy = y.coerceIn(0f, (height - 1).toFloat())
        var direct = -1
        for (i in cells.indices) if (cells[i].hit.contains(cx, cy)) { direct = i; break }
        if (direct < 0) return null
        val i = TouchResolver.resolve(targets, x, y, direct, nextChars, calibration)
        return cells[i]
    }

    /**
     * Personal touch calibration: every kept letter tap nudges that key's learned offset a
     * little; a correction (letter, Delete, then a neighbouring letter) teaches that the first
     * touch was meant for the neighbour.
     */
    private fun learnTap(p: Pointer, cell: Cell) {
        val cal = calibration ?: return
        if (!learnTouches || p.firstCell !== cell) return
        val c = letterOf(cell.key) ?: return
        val d = cell.draw
        val now = SystemClock.uptimeMillis()
        correction?.let { wrong ->
            val near = kotlin.math.abs(wrong.x - d.centerX()) < d.width() * 1.5f && kotlin.math.abs(wrong.y - d.centerY()) < d.height() * 1.5f
            if (wrong.char != c && near && now - wrong.time < CORRECTION_MS) {
                cal.learn(c, (wrong.x - d.centerX()) / d.width(), (wrong.y - d.centerY()) / d.height(), TouchCalibration.CORRECTION_RATE)
            }
        }
        correction = null
        cal.learn(c, (p.downX - d.centerX()) / d.width(), (p.downY - d.centerY()) / d.height(), TouchCalibration.TAP_RATE)
        lastTap = Tap(c, p.downX, p.downY, now)
    }

    /** A Delete right after a letter may be a correction; remember that letter's touch. */
    private fun noteDelete() {
        val tap = lastTap ?: return
        if (SystemClock.uptimeMillis() - tap.time < CORRECTION_MS) correction = tap
        lastTap = null
    }

    private fun findCell(x: Float, y: Float): Cell? {
        val cx = x.coerceIn(0f, (width - 1).toFloat())
        val cy = y.coerceIn(0f, (height - 1).toFloat())
        return cells.firstOrNull { it.hit.contains(cx, cy) }
    }

    private fun pointerDown(id: Int, x: Float, y: Float) {
        // A tap waiting for a possible double-tap: a second tap on the same key completes the
        // shortcut; any other key types the waiting tap first, so the order of text is kept.
        val target = resolveTouch(x, y)
        pendingTap?.let { pending ->
            if (target === pending.cell) {
                handler.removeCallbacks(flushPending)
                pendingTap = null
                val shortcut = gestures?.actionFor(pending.zone, GestureType.DOUBLE_TAP)
                if (shortcut != null) {
                    val p = Pointer(id, target, x, y)
                    pointers[id] = p
                    fireGesture(p, shortcut)
                    return
                }
                emit(pending.action)
            } else {
                flushPendingTap()
            }
        }
        // Fast typing: commit keys still held by other fingers, in the order they were pressed.
        for (other in pointers.values) {
            if (other.gliding && !other.consumed) {
                other.consumed = true
                endGlide(other)
                continue
            }
            val c = other.cell ?: continue
            if (!other.consumed && !other.showingChoices && !other.repeating && c.key.style == KeyStyle.CHARACTER) {
                handler.removeCallbacks(other.longPress)
                other.consumed = true
                popup?.hidePreview()
                emit(c.key.action)
            }
        }
        val cell = target
        val p = Pointer(id, cell, x, y)
        pointers[id] = p
        if (cell == null) return
        if (glide && letterOf(cell.key)?.let { it in 'a'..'z' } == true) p.trail = FloatList().apply { add(x); add(y) }
        feedback?.keyDown(this, cell.key.style) ?: performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        onKeyPressed?.invoke(cell.draw, x, y, cell.label.takeIf { cell.key.style == KeyStyle.CHARACTER && it.isNotBlank() && it.length <= 3 })
        startPress(p, cell)
        if (cell.key.style == KeyStyle.SPACE) handler.postDelayed(p.trackpadStart, TRACKPAD_MS)
        val hold = enterHold
        if (cell.key.action == KeyAction.Enter && hold != null) {
            p.enterGesture = EnterHoldGesture(hold, charStep = cursorStep, lineStep = trackStepY, slop = swipeStart)
            handler.postDelayed(p.enterHoldStart, enterHoldMs)
        }
        if (cell.key.action == KeyAction.Delete) {
            noteDelete()
            if (!cursorSwipe) emit(KeyAction.Delete)
            handler.postDelayed(p.repeat, REPEAT_START_MS)
        }
        invalidate()
    }

    /** Handles space-bar and backspace swipes. Returns true if the move was used for a swipe. */
    private fun handleSwipe(p: Pointer, x: Float): Boolean {
        if (p.consumed || p.repeating || p.showingChoices) return false
        val cell = p.cell ?: return false
        if (spaceLanguageSwipe && cell.key.style == KeyStyle.SPACE) {
            // Ridmik: slide right for the next language, left for the previous one. Holding
            // space (without sliding) still turns the keyboard into a cursor trackpad.
            val dx = x - p.downX
            if (!p.swiping && kotlin.math.abs(dx) < swipeStart * 2) return false
            if (!p.swiping && gestureOwns(cell.key.zone, dx, p.lastY - p.downY)) return false
            if (!p.swiping) {
                handler.removeCallbacks(p.trackpadStart)
                p.swiping = true
                emit(if (dx > 0) KeyAction.NextLayout else KeyAction.PreviousLayout)
                stepTick()
            }
            return true
        }
        if (!cursorSwipe) return false
        when (cell.key.style) {
            KeyStyle.SPACE -> {
                // Gboard: slide along the space bar to move the cursor a character at a time.
                val dx = x - p.downX
                if (!p.swiping && kotlin.math.abs(dx) < swipeStart) return false
                if (!p.swiping && gestureOwns(cell.key.zone, dx, p.lastY - p.downY)) return false
                if (!p.swiping) handler.removeCallbacks(p.trackpadStart)
                p.swiping = true
                val steps = (dx / cursorStep).toInt()
                if (steps != p.swipeSteps) {
                    emit(KeyAction.MoveCursor(steps - p.swipeSteps))
                    stepTick()
                    p.swipeSteps = steps
                }
                return true
            }
            KeyStyle.DELETE -> {
                // Slide left to select words before the cursor; slide back right to select fewer.
                val dx = p.downX - x
                if (!p.swiping && dx < swipeStart) return false
                if (!p.swiping && gestureOwns(cell.key.zone, x - p.downX, p.lastY - p.downY)) return false
                if (!p.swiping) {
                    p.swiping = true
                    handler.removeCallbacks(p.repeat)
                }
                val words = if (dx < swipeStart / 2) 0 else (dx / wordStep).toInt() + 1
                if (words != p.swipeSteps) {
                    emit(KeyAction.SelectBack(words))
                    stepTick()
                    p.swipeSteps = words
                }
                return true
            }
            else -> return false
        }
    }

    /** Space held without sliding: the keyboard becomes a trackpad for the cursor (like iOS). */
    private fun onTrackpad(p: Pointer) {
        if (!pointers.containsValue(p) || p.swiping || p.consumed) return
        p.trackpad = true
        p.trackX = p.lastX
        p.trackY = p.lastY
        trackpadActive = true
        popup?.hideAll()
        feedback?.longPress(this) ?: performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        invalidate()
    }

    /** One character per [trackStepX] sideways; one line per [trackStepY] up or down. */
    private fun moveTrackpad(p: Pointer, x: Float, y: Float) {
        var moved = false
        val stepsX = ((x - p.trackX) / trackStepX).toInt()
        if (stepsX != 0) {
            emit(KeyAction.MoveCursor(stepsX))
            p.trackX += stepsX * trackStepX
            moved = true
        }
        if (trackpadVertical) {
            val stepsY = ((y - p.trackY) / trackStepY).toInt()
            if (stepsY != 0) {
                val command = if (stepsY > 0) EditCommand.DOWN else EditCommand.UP
                repeat(kotlin.math.abs(stepsY)) { emit(KeyAction.Edit(command)) }
                p.trackY += stepsY * trackStepY
                moved = true
            }
        }
        // One tick per cursor step (at most one per touch event, so a fast slide doesn't buzz).
        if (moved) stepTick()
    }

    /** The light tick for one cursor or selection step (trackpad, space and backspace swipes, Enter slide). */
    private fun stepTick() {
        feedback?.tick(this) ?: performHapticFeedback(STEP_HAPTIC)
    }

    private fun startPress(p: Pointer, cell: Cell) {
        if (cell.key.style == KeyStyle.CHARACTER) popup?.showPreview(toPopup(cell.draw), cell.label)
        // A long-press shortcut on this key takes the place of its menu or built-in hold action.
        val zone = cell.key.zone
        val g = gestures
        if (zone != null && g != null && p.firstCell === cell && g.bindingFor(zone, GestureType.LONG_PRESS) != null) {
            handler.postDelayed(p.gestureHold, g.thresholds.longPressMs)
        } else if (cell.key.popup.isNotEmpty() || cell.key.longPress != null) {
            handler.postDelayed(p.longPress, longPressMs)
        }
    }

    private fun pointerMove(id: Int, x: Float, y: Float) {
        val p = pointers[id] ?: return
        p.lastX = x
        p.lastY = y
        if (p.trackpad) {
            moveTrackpad(p, x, y)
            return
        }
        val enter = p.enterGesture
        if (enter != null && enter.heldPastTap) {
            moveEnterHold(p, enter, x, y)
            return
        }
        if (moveGlide(p, x, y)) return
        if (checkSwipeGesture(p, x, y)) return
        if (handleSwipe(p, x)) return
        if (p.consumed || p.repeating) return
        if (p.showingChoices) {
            popup?.selectAt(x + popupOffsetX())
            return
        }
        val current = p.cell ?: return
        if (current.key.style != KeyStyle.CHARACTER) return
        val next = findCell(x, y) ?: return
        if (next === current || next.key.style != KeyStyle.CHARACTER) return
        handler.removeCallbacks(p.longPress)
        p.cell = next
        startPress(p, next)
        invalidate()
    }

    private fun pointerUp(id: Int) {
        val p = pointers.remove(id) ?: return
        handler.removeCallbacks(p.longPress)
        handler.removeCallbacks(p.repeat)
        handler.removeCallbacks(p.trackpadStart)
        handler.removeCallbacks(p.gestureHold)
        handler.removeCallbacks(p.enterHoldStart)
        if (p.trackpad) {
            trackpadActive = pointers.values.any { it.trackpad }
            invalidate()
            return
        }
        val enter = p.enterGesture
        if (enter != null && enter.heldPastTap) {
            // Held Enter: emoji on release, or the end of a slide (the selection stays). No new line.
            popup?.hidePreview()
            invalidate()
            val actions = enter.onRelease()
            if (actions.any { it is KeyAction.ShowPanel || it is KeyAction.Shortcut }) feedback?.panelOpen(this)
            actions.forEach(::emit)
            return
        }
        val cell = p.cell
        if (p.showingChoices) {
            val choice = popup?.selectedChoice()
            popup?.hideChoices()
            invalidate()
            choice?.let { emit(it.action) }
            return
        }
        popup?.hidePreview()
        invalidate()
        if (p.consumed || cell == null) return
        if (p.gliding) {
            endGlide(p)
            return
        }
        if (p.swiping) {
            // Space swipe already moved the cursor; a backspace swipe deletes what it selected
            // (or, slid back to where it started, deletes nothing).
            if (cell.key.action == KeyAction.Delete) emit(KeyAction.EndSelectBack(delete = p.swipeSteps > 0))
            return
        }
        if (cell.key.action == KeyAction.Delete) {
            // Deleted on press (swipe off) or by the repeat while held; otherwise delete now.
            if (cursorSwipe && !p.repeating) emit(KeyAction.Delete)
            return
        }
        learnTap(p, cell)
        // A double-tap shortcut on this key: hold the tap back briefly to see if a second follows.
        val zone = cell.key.zone
        val g = gestures
        if (zone != null && g != null && p.firstCell === cell && g.bindingFor(zone, GestureType.DOUBLE_TAP) != null) {
            pendingTap = PendingTap(cell, cell.key.action, zone)
            handler.postDelayed(flushPending, g.thresholds.doubleTapMs)
            return
        }
        emit(cell.key.action)
    }

    private fun onLongPress(p: Pointer) {
        val cell = p.cell ?: return
        cell.key.longPress?.let { action ->
            if (p.consumed) return
            p.consumed = true // released later: nothing more to type
            popup?.hidePreview()
            feedback?.longPress(this) ?: performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            emit(action)
            invalidate()
            return
        }
        if (p.consumed || cell.key.popup.isEmpty()) return
        p.showingChoices = true
        feedback?.longPress(this) ?: performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        popup?.showChoices(toPopup(cell.draw), cell.key.popup, 0)
        invalidate()
    }

    private fun onRepeat(p: Pointer) {
        if (!pointers.containsValue(p)) return
        p.repeating = true
        emit(KeyAction.Delete)
        handler.postDelayed(p.repeat, REPEAT_INTERVAL_MS)
    }

    private fun emit(action: KeyAction) {
        listener?.onKeyAction(action)
    }

    // ------------------------------------------------------------------ popup coordinates

    private fun toPopup(r: RectF): RectF {
        val target = popup ?: return RectF(r)
        getLocationInWindow(location)
        target.getLocationInWindow(popupLocation)
        return RectF(r).apply {
            offset((location[0] - popupLocation[0]).toFloat(), (location[1] - popupLocation[1]).toFloat())
        }
    }

    private fun popupOffsetX(): Float {
        val target = popup ?: return 0f
        getLocationInWindow(location)
        target.getLocationInWindow(popupLocation)
        return (location[0] - popupLocation[0]).toFloat()
    }

    override fun onDetachedFromWindow() {
        cancelTouches()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val LONG_PRESS_MS = 350L

        /** Swipe typing, in key widths from where the finger came down: no longer a hold; a swiped word. */
        const val GLIDE_SLOP = 0.35f
        const val GLIDE_START = 0.95f
        const val TRAIL_DP = 170f

        /** Width of the middle gap of a split keyboard, as a share of the keyboard's width. */
        const val SPLIT_GAP = 0.22f
        const val REPEAT_START_MS = 400L
        const val REPEAT_INTERVAL_MS = 50L
        const val TRACKPAD_MS = 400L
        const val MAX_KEY_FONT_SCALE = 1f
        const val ENTER_HOLD_MIN_MS = 150L

        /** Android's haptic for a moving text cursor: a crisp light tick (CLOCK_TICK is barely felt on Pixels). */
        val STEP_HAPTIC = if (android.os.Build.VERSION.SDK_INT >= 27) HapticFeedbackConstants.TEXT_HANDLE_MOVE else HapticFeedbackConstants.CLOCK_TICK
        const val CORRECTION_MS = 3000L
        const val PRESSED_TINT = 0x33000000
        const val FRAME_MS = 16f
        const val PRESS_IN_MS = 45f
        const val PRESS_OUT_MS = 170f
        const val PRESS_SCALE = 0.07f
        const val ICON_DP = 24f
    }
}
