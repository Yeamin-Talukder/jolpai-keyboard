package com.yeamin.jolpai.ui

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import com.yeamin.jolpai.core.model.KeyStyle
import com.yeamin.jolpai.core.settings.HapticLevel
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.core.settings.SoundPack

/**
 * Vibration and click sounds for key presses, following the user's settings and the phone's:
 * - "Phone default" vibration uses the system keyboard haptic, which obeys the system
 *   touch-feedback setting; custom strengths (Light, Medium, Strong) vibrate whatever that setting says.
 * - Sounds play only in normal ringer mode and when Do Not Disturb isn't silencing things.
 * - Space, Enter and Backspace sound (and feel) slightly different from letters.
 */
class KeyFeedback(context: Context, private val settings: () -> KeyboardSettings) {

    private val appContext = context.applicationContext
    private val audio = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }

    fun keyDown(view: View, style: KeyStyle) {
        val extra = if (style == KeyStyle.CHARACTER) 0L else 3L
        haptic(view, HapticFeedbackConstants.KEYBOARD_TAP, extra)
        sound(style)
    }

    /**
     * One cursor or selection step: trackpad, space-bar and backspace swipes, Enter slide.
     * Uses Android's text-cursor haptic, a crisp light tick (CLOCK_TICK is barely felt on Pixels).
     */
    fun tick(view: View) = haptic(
        view,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) HapticFeedbackConstants.TEXT_HANDLE_MOVE else HapticFeedbackConstants.CLOCK_TICK,
        -2,
    )

    fun longPress(view: View) = haptic(view, HapticFeedbackConstants.LONG_PRESS, 10)

    /**
     * Holding Enter opened the emoji panel: a "pop" you can feel and hear, unlike a key press.
     * Vibration: a light tick, then a firmer click 35 ms later (Android 11+ phones that support
     * these effects; others get a heavy click or a short pulse). Sound: a short rising tone,
     * whatever the sound pack. Both follow the user's vibration and sound settings.
     */
    fun panelOpen(view: View) {
        popHaptic(view)
        popSound()
    }

    private fun popHaptic(view: View) {
        val level = settings().haptics
        if (level == HapticLevel.OFF) return
        if (level == HapticLevel.SYSTEM && !systemTouchFeedbackOn()) return
        val v = vibrator?.takeIf { it.hasVibrator() }
        val strength = when (level) {
            HapticLevel.LIGHT -> 0.45f
            HapticLevel.MEDIUM -> 0.7f
            HapticLevel.STRONG -> 1f
            else -> 0.75f
        }
        if (v != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK)
        ) {
            val effect = VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.5f * strength)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, strength, 35)
                .compose()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                v.vibrate(effect, android.os.VibrationAttributes.createForUsage(android.os.VibrationAttributes.USAGE_TOUCH))
            } else {
                v.vibrate(effect)
            }
            return
        }
        if (v != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            return
        }
        haptic(view, HapticFeedbackConstants.LONG_PRESS, 14)
    }

    private fun popSound() {
        val s = settings()
        if (!s.keySound || s.soundVolume <= 0f) return
        val a = audio ?: return
        if (a.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (notifications != null && notifications.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL) return
        packs.playPop(s.soundVolume)
    }

    private fun haptic(view: View, systemConstant: Int, extraMillis: Long) {
        val level = settings().haptics
        when (level) {
            HapticLevel.OFF -> Unit
            HapticLevel.SYSTEM -> {
                // Some phones (Xiaomi / HyperOS, for one) don't act on the keyboard haptic types even
                // with touch feedback on; then a short motor pulse stands in for it.
                if (!view.performHapticFeedback(systemConstant) && systemTouchFeedbackOn()) pulse(HapticLevel.MEDIUM, extraMillis, asTouch = true)
            }
            // Light, Medium, Strong: the user picked a strength in Jolpai, so it vibrates even when the
            // phone's own touch-feedback switch is off or missing (some phones hide it).
            else -> pulse(level, extraMillis, asTouch = false)
        }
    }

    /** A short pulse from the vibration motor. */
    private fun pulse(level: HapticLevel, extraMillis: Long, asTouch: Boolean) {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        val ms = (level.millis + extraMillis).coerceAtLeast(4)
        val amplitude = if (v.hasAmplitudeControl()) level.amplitude else VibrationEffect.DEFAULT_AMPLITUDE
        val effect = VibrationEffect.createOneShot(ms, amplitude)
        // Labelled as touch feedback only when following the phone's setting; a strength picked in
        // Jolpai goes out unlabelled, which the phone's touch-feedback switch doesn't filter.
        if (asTouch && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            v.vibrate(effect, android.os.VibrationAttributes.createForUsage(android.os.VibrationAttributes.USAGE_TOUCH))
        } else {
            v.vibrate(effect)
        }
    }

    private fun systemTouchFeedbackOn(): Boolean =
        Settings.System.getInt(appContext.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1

    private fun sound(style: KeyStyle) {
        val s = settings()
        if (!s.keySound || s.soundVolume <= 0f) return
        val a = audio ?: return
        if (a.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (notifications != null && notifications.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL) return
        if (s.soundPack != SoundPack.SYSTEM) {
            val kind = when (style) {
                KeyStyle.DELETE -> SoundPackPlayer.Kind.DELETE
                KeyStyle.SPACE -> SoundPackPlayer.Kind.SPACE
                KeyStyle.ENTER, KeyStyle.ENTER_ACTION -> SoundPackPlayer.Kind.ENTER
                else -> SoundPackPlayer.Kind.STANDARD
            }
            packs.play(s.soundPack, kind, s.soundVolume)
            return
        }
        val effect = when (style) {
            KeyStyle.DELETE -> AudioManager.FX_KEYPRESS_DELETE
            KeyStyle.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
            KeyStyle.ENTER, KeyStyle.ENTER_ACTION -> AudioManager.FX_KEYPRESS_RETURN
            else -> AudioManager.FX_KEYPRESS_STANDARD
        }
        a.playSoundEffect(effect, s.soundVolume)
    }

    /** Jolpai's own sound packs (made on first use). */
    private val packs by lazy { SoundPackPlayer(appContext) }

    /** Gets the chosen pack ready, so the first key press already sounds. */
    fun prepareSounds() {
        val s = settings()
        if (s.keySound && s.soundPack != SoundPack.SYSTEM) packs.prepare(s.soundPack)
        if (s.keySound && s.enterHoldEmoji) packs.preparePop()
    }
}
