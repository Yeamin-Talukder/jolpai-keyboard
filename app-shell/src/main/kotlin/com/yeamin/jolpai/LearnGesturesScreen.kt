package com.yeamin.jolpai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yeamin.jolpai.core.gesture.DoubleTapTracker
import com.yeamin.jolpai.core.gesture.GestureConfig
import com.yeamin.jolpai.core.gesture.GestureThresholds
import com.yeamin.jolpai.core.gesture.GestureType
import com.yeamin.jolpai.core.gesture.SwipeClassifier
import com.yeamin.jolpai.ui.R as UiR

/** What the finger does in a lesson's animation. */
private enum class Motion { SWIPE_LEFT, SWIPE_RIGHT, SWIPE_UP, SWIPE_DOWN, HOLD, HOLD_SLIDE, DOUBLE_TAP }

/** The part of the keyboard the animation draws the finger on. */
private enum class Target { LETTER, SPACE, BACKSPACE, SHIFT, ENTER, LANGUAGE, TOOLBAR, PANEL }

/** Whether a gesture works out of the box. */
private enum class Status { ALWAYS, DEFAULT_ON, OFF_BY_DEFAULT }

private data class Lesson(
    val title: String,
    val how: String,
    val result: String,
    val motion: Motion,
    val target: Target,
    val status: Status = Status.ALWAYS,
)

private data class LessonGroup(val title: String, val note: String?, val lessons: List<Lesson>)

private fun lessonGroups(): List<LessonGroup> = listOf(
    LessonGroup(
        tr("Letters", "অক্ষর"), null,
        listOf(
            Lesson(
                tr("Hold a key", "কী চেপে ধরুন"),
                tr("Press and hold any letter.", "যেকোনো অক্ষর চেপে ধরে রাখুন।"),
                tr("Extra characters pop up: accents, symbols, Bangla marks. Slide to one and let go.", "বাড়তি অক্ষর আসে: অ্যাকসেন্ট, চিহ্ন, বাংলা চিহ্ন। একটিতে স্লাইড করে ছেড়ে দিন।"),
                Motion.HOLD, Target.LETTER,
            ),
        ),
    ),
    LessonGroup(
        tr("Space bar", "স্পেস বার"), null,
        listOf(
            Lesson(
                tr("Slide to move the cursor", "কার্সর সরান"),
                tr("Slide your finger left or right along the space bar.", "স্পেস বারের ওপর আঙুল বাঁ বা ডানে স্লাইড করুন।"),
                tr("The cursor moves one character at a time. With the Ridmik look it changes the language instead.", "কার্সর একটি করে অক্ষর সরে। রিদমিক লুকে এটি ভাষা বদলায়।"),
                Motion.SWIPE_RIGHT, Target.SPACE,
            ),
            Lesson(
                tr("Cursor trackpad", "কার্সর ট্র্যাকপ্যাড"),
                tr("Hold the space bar, then slide.", "স্পেস বার চেপে ধরে স্লাইড করুন।"),
                tr("The keys go blank and the whole keyboard becomes a trackpad. Up and down move between lines.", "কী-গুলো ফাঁকা হয়ে পুরো কিবোর্ড ট্র্যাকপ্যাড হয়ে যায়। ওপর-নিচে গেলে লাইন বদলায়।"),
                Motion.HOLD_SLIDE, Target.SPACE,
            ),
            Lesson(
                tr("Swipe up for the clipboard", "ক্লিপবোর্ডের জন্য ওপরে সোয়াইপ"),
                tr("Swipe up on the space bar.", "স্পেস বারে ওপরে সোয়াইপ করুন।"),
                tr("Opens your clipboard. Swiping down opens emoji. Change these in Custom gestures.", "ক্লিপবোর্ড খোলে। নিচে সোয়াইপ করলে ইমোজি। এগুলো নিজের মতো জেসচারে বদলানো যায়।"),
                Motion.SWIPE_UP, Target.SPACE, Status.DEFAULT_ON,
            ),
        ),
    ),
    LessonGroup(
        tr("Delete and Shift", "ডিলিট ও শিফট"), null,
        listOf(
            Lesson(
                tr("Slide to select words", "শব্দ সিলেক্ট করুন"),
                tr("Slide left from the backspace key.", "ব্যাকস্পেস কী থেকে বাঁয়ে স্লাইড করুন।"),
                tr("Selects words before the cursor. Slide back to select fewer, and let go to delete them.", "কার্সরের আগের শব্দ সিলেক্ট হয়। পিছনে স্লাইড করলে কম সিলেক্ট হয়, ছেড়ে দিলে মুছে যায়।"),
                Motion.SWIPE_LEFT, Target.BACKSPACE,
            ),
            Lesson(
                tr("Keep deleting", "টানা মুছুন"),
                tr("Hold the backspace key.", "ব্যাকস্পেস কী চেপে ধরে রাখুন।"),
                tr("Deletes again and again until you let go.", "ছেড়ে না দেওয়া পর্যন্ত একটানা মুছতে থাকে।"),
                Motion.HOLD, Target.BACKSPACE,
            ),
            Lesson(
                tr("Caps lock", "ক্যাপস লক"),
                tr("Double-tap Shift.", "শিফটে দুইবার ট্যাপ করুন।"),
                tr("Locks capital letters on. Tap Shift again to turn it off.", "বড় হাতের অক্ষর চালু থাকে। বন্ধ করতে আবার শিফট চাপুন।"),
                Motion.DOUBLE_TAP, Target.SHIFT,
            ),
        ),
    ),
    LessonGroup(
        tr("Language button", "ভাষার বাটন"),
        tr("The button at the right end of the top bar, showing EN, অভ্র or জাতীয়.", "টপ বারের ডান দিকের বাটন, যেখানে EN, অভ্র বা জাতীয় লেখা থাকে।"),
        listOf(
            Lesson(
                tr("Swipe to switch language", "সোয়াইপ করে ভাষা বদলান"),
                tr("Swipe right for the next layout, left for the previous one.", "পরের লেআউটের জন্য ডানে, আগেরটির জন্য বাঁয়ে সোয়াইপ করুন।"),
                tr("Faster than tapping through every layout. A plain tap still goes to the next one.", "প্রতিটি লেআউটে ট্যাপ করার চেয়ে দ্রুত। সাধারণ ট্যাপে আগের মতোই পরেরটি আসে।"),
                Motion.SWIPE_RIGHT, Target.LANGUAGE,
            ),
            Lesson(
                tr("Pick a layout", "লেআউট বেছে নিন"),
                tr("Hold the button, then slide to a layout and let go.", "বাটন চেপে ধরে একটি লেআউটে স্লাইড করে ছেড়ে দিন।"),
                tr("A strip of your layouts appears under the button. Best when you use 3 or more.", "বাটনের নিচে আপনার লেআউটগুলোর একটি সারি আসে। ৩টি বা বেশি থাকলে সবচেয়ে কাজের।"),
                Motion.HOLD_SLIDE, Target.LANGUAGE,
            ),
            Lesson(
                tr("Jump back", "আগেরটিতে ফিরুন"),
                tr("Double-tap the button.", "বাটনে দুইবার ট্যাপ করুন।"),
                tr("Goes straight back to the layout you used before. Handy when you flip between two.", "আগে যে লেআউটে ছিলেন সরাসরি সেখানে ফেরে। দুটির মধ্যে বদলাতে খুব সুবিধার।"),
                Motion.DOUBLE_TAP, Target.LANGUAGE,
            ),
        ),
    ),
    LessonGroup(
        tr("Top bar and panels", "টপ বার ও প্যানেল"), null,
        listOf(
            Lesson(
                tr("Undo and redo", "আনডু ও রিডু"),
                tr("Slide along the top bar until the pill fills: left is undo, right is redo.", "টপ বারে স্লাইড করুন যতক্ষণ না পিলটি ভরে: বাঁয়ে আনডু, ডানে রিডু।"),
                tr("Takes back or puts back your last word, delete or paste, in any app.", "যেকোনো অ্যাপে আপনার শেষ শব্দ, ডিলিট বা পেস্ট ফিরিয়ে আনে বা আবার করে।"),
                Motion.SWIPE_LEFT, Target.TOOLBAR, Status.DEFAULT_ON,
            ),
            Lesson(
                tr("Close a panel", "প্যানেল বন্ধ করুন"),
                if (com.yeamin.jolpai.ui.OfflineTranslator.AVAILABLE) {
                    tr("Swipe down on the emoji, clipboard, translate or check panel.", "ইমোজি, ক্লিপবোর্ড, অনুবাদ বা চেক প্যানেলে নিচে সোয়াইপ করুন।")
                } else {
                    tr("Swipe down on the emoji, clipboard or check panel.", "ইমোজি, ক্লিপবোর্ড বা চেক প্যানেলে নিচে সোয়াইপ করুন।")
                },
                tr("The panel closes and the keys come back.", "প্যানেল বন্ধ হয়ে কী-গুলো ফিরে আসে।"),
                Motion.SWIPE_DOWN, Target.PANEL,
            ),
            Lesson(
                tr("Shrink the voice bar", "ভয়েস বার ছোট করুন"),
                tr("While voice typing, swipe the voice bar left or right.", "ভয়েস টাইপিংয়ের সময় ভয়েস বার বাঁ বা ডানে সোয়াইপ করুন।"),
                tr("It turns into a small floating pill you can move out of the way.", "এটি ছোট ভাসমান পিল হয়ে যায়, যা সরিয়ে রাখা যায়।"),
                Motion.SWIPE_RIGHT, Target.TOOLBAR,
            ),
        ),
    ),
    LessonGroup(
        tr("Enter key (optional)", "এন্টার কী (ঐচ্ছিক)"),
        tr("These are off until you turn them on in Typing & gestures.", "টাইপিং ও জেসচারে চালু না করা পর্যন্ত এগুলো বন্ধ থাকে।"),
        listOf(
            Lesson(
                tr("Hold Enter for emoji", "ইমোজির জন্য এন্টার ধরুন"),
                tr("Press and hold Enter, then let go.", "এন্টার চেপে ধরে ছেড়ে দিন।"),
                tr("Opens the emoji panel.", "ইমোজি প্যানেল খোলে।"),
                Motion.HOLD, Target.ENTER, Status.OFF_BY_DEFAULT,
            ),
            Lesson(
                tr("Hold Enter and slide", "এন্টার ধরে স্লাইড করুন"),
                tr("Hold Enter, then slide sideways or up and down.", "এন্টার চেপে ধরে পাশে বা ওপর-নিচে স্লাইড করুন।"),
                tr("Selects text from the cursor, one character at a time.", "কার্সর থেকে একটি একটি করে অক্ষর সিলেক্ট হয়।"),
                Motion.HOLD_SLIDE, Target.ENTER, Status.OFF_BY_DEFAULT,
            ),
        ),
    ),
)

/**
 * Teaches the keyboard's gestures: a practice pad that names what you just did, then short
 * lessons (what to do, what happens, an animated sketch) grouped by where on the keyboard.
 */
@Composable
fun LearnGesturesScreen(onOpenCustom: () -> Unit, onBack: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "lesson")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart), label = "t")
    SettingsScaffold(tr("Learn gestures", "জেসচার শিখুন"), onBack) {
        SettingsNote(
            tr(
                "Jolpai has quick finger moves that save taps. Try them on the pad, then see where each one works.",
                "জলপাইয়ে কিছু দ্রুত আঙুলের চালনা আছে, যা ট্যাপ বাঁচায়। আগে প্যাডে চেষ্টা করুন, তারপর দেখুন কোনটি কোথায় কাজ করে।",
            ),
        )
        PracticePad()
        lessonGroups().forEach { group ->
            SettingsGroup(group.title) {
                group.note?.let { SettingsNote(it) }
                group.lessons.forEach { LessonCard(it, t) }
            }
        }
        SettingsGroup {
            SettingsItem(
                tr("Make your own", "নিজের মতো বানান"),
                tr("Give any key a swipe, hold or double-tap shortcut", "যেকোনো কী-তে সোয়াইপ, হোল্ড বা ডাবল-ট্যাপ শর্টকাট দিন"),
                UiR.drawable.ms_gesture,
                onClick = onOpenCustom,
            )
        }
    }
}

@Composable
private fun LessonCard(lesson: Lesson, t: Float) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(lesson.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            when (lesson.status) {
                Status.ALWAYS -> Unit
                Status.DEFAULT_ON -> StatusTag(tr("On by default", "ডিফল্টে চালু"), true)
                Status.OFF_BY_DEFAULT -> StatusTag(tr("Turn on in settings", "সেটিংসে চালু করুন"), false)
            }
        }
        Text(lesson.how, style = MaterialTheme.typography.bodyMedium)
        Text(lesson.result, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LessonDemo(lesson.motion, lesson.target, t)
    }
}

@Composable
private fun StatusTag(text: String, on: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** A looping sketch: the key the gesture is on, and a finger doing it. [t] runs 0 to 1. */
@Composable
private fun LessonDemo(motion: Motion, target: Target, t: Float) {
    val keyColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val accent = MaterialTheme.colorScheme.primary
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().height(88.dp)) {
        Canvas(Modifier.fillMaxWidth().height(88.dp)) {
            val w = size.width
            val h = size.height
            val keyH = if (target == Target.PANEL) 60.dp.toPx() else 44.dp.toPx()
            val keyW = when (target) {
                Target.LETTER -> 56.dp.toPx()
                Target.SPACE -> w * 0.62f
                Target.BACKSPACE -> 84.dp.toPx()
                Target.SHIFT -> 72.dp.toPx()
                Target.ENTER -> 84.dp.toPx()
                Target.LANGUAGE -> 72.dp.toPx()
                Target.TOOLBAR -> w * 0.8f
                Target.PANEL -> w * 0.7f
            }
            val left = (w - keyW) / 2
            val top = (h - keyH) / 2
            drawRoundRect(keyColor, Offset(left, top), Size(keyW, keyH), CornerRadius(12.dp.toPx()))
            val c = Offset(w / 2, h / 2)
            val dot = 9.dp.toPx()
            val reach = minOf(keyW * 0.7f, 120.dp.toPx())

            fun trail(from: Offset, to: Offset) {
                drawLine(accent.copy(alpha = 0.3f), from, to, strokeWidth = dot * 1.6f)
                drawCircle(accent, dot, to)
            }
            fun ring(centre: Offset, progress: Float) {
                drawCircle(accent, dot, centre)
                drawArc(
                    accent, -90f, 360f * progress.coerceIn(0f, 1f), false,
                    Offset(centre.x - 20.dp.toPx(), centre.y - 20.dp.toPx()), Size(40.dp.toPx(), 40.dp.toPx()),
                    style = Stroke(3.dp.toPx()),
                )
            }
            fun pulse(centre: Offset, p: Float) {
                drawCircle(accent.copy(alpha = 1f - p), dot + 18.dp.toPx() * p, centre)
                drawCircle(accent, dot, centre)
            }
            when (motion) {
                Motion.SWIPE_LEFT, Motion.SWIPE_RIGHT, Motion.SWIPE_UP, Motion.SWIPE_DOWN -> {
                    val dir = when (motion) {
                        Motion.SWIPE_LEFT -> Offset(-1f, 0f)
                        Motion.SWIPE_RIGHT -> Offset(1f, 0f)
                        Motion.SWIPE_UP -> Offset(0f, -1f)
                        else -> Offset(0f, 1f)
                    }
                    val len = if (dir.y != 0f) 30.dp.toPx() else reach
                    val start = Offset(c.x - dir.x * len / 2, c.y - dir.y * len / 2)
                    val p = (t * 1.25f).coerceAtMost(1f)
                    trail(start, Offset(start.x + dir.x * len * p, start.y + dir.y * len * p))
                }
                Motion.HOLD -> ring(c, t * 1.2f)
                Motion.HOLD_SLIDE -> {
                    if (t < 0.45f) {
                        val start = Offset(c.x - reach / 2, c.y)
                        ring(start, t / 0.45f)
                    } else {
                        val p = ((t - 0.45f) / 0.45f).coerceIn(0f, 1f)
                        val start = Offset(c.x - reach / 2, c.y)
                        trail(start, Offset(start.x + reach * p, c.y))
                    }
                }
                Motion.DOUBLE_TAP -> when {
                    t < 0.3f -> pulse(c, t / 0.3f)
                    t in 0.45f..0.75f -> pulse(c, (t - 0.45f) / 0.3f)
                    else -> drawCircle(accent.copy(alpha = 0.35f), dot, c)
                }
            }
        }
    }
}

/**
 * A pad that recognises the keyboard's gestures with its own rules (same classifier and
 * thresholds) and says what the gesture you just made does on the keyboard.
 */
@Composable
private fun PracticePad() {
    val thresholds = remember { GestureThresholds.of(GestureConfig()) }
    val density = LocalDensity.current.density
    val haptics = LocalHapticFeedback.current
    var result by remember { mutableStateOf<GestureType?>(null) }
    var tapped by remember { mutableStateOf(false) }
    val doubleTaps = remember { DoubleTapTracker(thresholds.doubleTapMs) }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var recognised: GestureType? = null
                        var moved = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val dx = change.position.x - down.position.x
                            val dy = change.position.y - down.position.y
                            if (kotlin.math.abs(dx) > 12 * density || kotlin.math.abs(dy) > 12 * density) moved = true
                            val dir = SwipeClassifier.classify(dx, dy, thresholds.minSwipeDp * density, thresholds.dominance)
                            if (dir != null) {
                                recognised = GestureType.swipe(dir)
                                break
                            }
                            if (!change.pressed) {
                                val held = change.uptimeMillis - down.uptimeMillis
                                recognised = when {
                                    moved -> null
                                    held >= thresholds.longPressMs -> GestureType.LONG_PRESS
                                    doubleTaps.onTap("learn", change.uptimeMillis) -> GestureType.DOUBLE_TAP
                                    else -> null
                                }
                                tapped = recognised == null && !moved
                                break
                            }
                        }
                        if (recognised != null) {
                            result = recognised
                            tapped = false
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val r = result
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                if (r == null) {
                    MsIcon(UiR.drawable.ms_gesture, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        if (tapped) tr("That was a tap. Try a swipe, a hold or a double-tap.", "এটা ছিল ট্যাপ। সোয়াইপ, হোল্ড বা ডাবল-ট্যাপ করুন।")
                        else tr("Try a gesture here", "এখানে একটি জেসচার করে দেখুন"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                } else {
                    MsIcon(gestureIconFor(r), null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(gestureName(r), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        whereUsed(r),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

private fun gestureIconFor(type: GestureType): Int = when (type) {
    GestureType.SWIPE_UP -> UiR.drawable.ms_swipe_up
    GestureType.SWIPE_DOWN -> UiR.drawable.ms_swipe_down
    GestureType.SWIPE_LEFT -> UiR.drawable.ms_swipe_left
    GestureType.SWIPE_RIGHT -> UiR.drawable.ms_swipe_right
    GestureType.LONG_PRESS -> UiR.drawable.ms_touch_long
    GestureType.DOUBLE_TAP -> UiR.drawable.ms_touch_double
}

private fun gestureName(type: GestureType): String = when (type) {
    GestureType.SWIPE_UP -> tr("Swipe up ✓", "ওপরে সোয়াইপ ✓")
    GestureType.SWIPE_DOWN -> tr("Swipe down ✓", "নিচে সোয়াইপ ✓")
    GestureType.SWIPE_LEFT -> tr("Swipe left ✓", "বাঁয়ে সোয়াইপ ✓")
    GestureType.SWIPE_RIGHT -> tr("Swipe right ✓", "ডানে সোয়াইপ ✓")
    GestureType.LONG_PRESS -> tr("Hold ✓", "হোল্ড ✓")
    GestureType.DOUBLE_TAP -> tr("Double-tap ✓", "ডাবল-ট্যাপ ✓")
}

/** What this gesture does on the keyboard, in one line. */
private fun whereUsed(type: GestureType): String = when (type) {
    GestureType.SWIPE_UP -> tr("Space bar: open the clipboard.", "স্পেস বার: ক্লিপবোর্ড খোলে।")
    GestureType.SWIPE_DOWN -> tr("Space bar: open emoji. Panels: close them.", "স্পেস বার: ইমোজি খোলে। প্যানেল: বন্ধ করে।")
    GestureType.SWIPE_LEFT -> tr("Backspace: select words. Top bar: undo. Language button: previous layout.", "ব্যাকস্পেস: শব্দ সিলেক্ট। টপ বার: আনডু। ভাষার বাটন: আগের লেআউট।")
    GestureType.SWIPE_RIGHT -> tr("Space bar: move the cursor. Top bar: redo. Language button: next layout.", "স্পেস বার: কার্সর সরান। টপ বার: রিডু। ভাষার বাটন: পরের লেআউট।")
    GestureType.LONG_PRESS -> tr("Letters: extra characters. Space bar: trackpad. Language button: layout picker.", "অক্ষর: বাড়তি অক্ষর। স্পেস বার: ট্র্যাকপ্যাড। ভাষার বাটন: লেআউট বাছাই।")
    GestureType.DOUBLE_TAP -> tr("Shift: caps lock. Language button: back to the last layout.", "শিফট: ক্যাপস লক। ভাষার বাটন: আগের লেআউটে ফেরা।")
}
