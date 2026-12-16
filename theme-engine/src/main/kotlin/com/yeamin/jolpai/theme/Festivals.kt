package com.yeamin.jolpai.theme

import java.time.LocalDate
import java.time.MonthDay
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Festival days in Bangladesh and the theme for each. With "Festival themes" on, the keyboard
 * uses that theme for the day, then returns to the user's own. Picking a theme during a festival
 * uses the picked one for the rest of that festival (see [active]).
 *
 * National days are fixed (the Bangla calendar puts them on the same Gregorian dates). Eid and
 * Ramadan follow the Hijri calendar; Java's Umm al-Qura calendar can be a day off from the moon
 * sighting in Bangladesh, so Eid gets a few days of leeway.
 */
object Festivals {
    /** [key] names this year's occurrence: the same on every day of one Ramadan or Eid. */
    data class Festival(val name: String, val theme: KeyboardTheme, val key: String)

    private val FIXED: Map<MonthDay, Pair<String, KeyboardTheme>> = mapOf(
        MonthDay.of(4, 14) to ("পহেলা বৈশাখ" to BuiltInThemes.BOISHAKH),
        MonthDay.of(2, 21) to ("একুশে ফেব্রুয়ারি" to BuiltInThemes.EKUSHEY),
        MonthDay.of(3, 26) to ("স্বাধীনতা দিবস" to BuiltInThemes.BIJOY),
        MonthDay.of(12, 16) to ("বিজয় দিবস" to BuiltInThemes.BIJOY),
    )

    /** The festival on [date], or null. A national day wins over Ramadan. */
    fun on(date: LocalDate): Festival? = allOn(date).firstOrNull()

    /** Every festival that covers [date], the one shown first: a national day can fall in Ramadan. */
    private fun allOn(date: LocalDate): List<Festival> = listOfNotNull(
        FIXED[MonthDay.from(date)]?.let { (name, theme) -> Festival(name, theme, "$name/${date.year}") },
        hijriOn(date),
    )

    private fun hijriOn(date: LocalDate): Festival? {
        val hijri = runCatching { HijrahDate.from(date) }.getOrNull() ?: return null
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val (name, theme) = when {
            month == 10 && day in 1..4 -> "ঈদুল ফিতর" to BuiltInThemes.EID
            month == 12 && day in 10..13 -> "ঈদুল আযহা" to BuiltInThemes.EID
            month == 9 -> "রমজান" to BuiltInThemes.RAMADAN
            else -> return null
        }
        return Festival(name, theme, "$name/${hijri.get(ChronoField.YEAR)}")
    }

    /**
     * The festival whose theme the keyboard shows on [date]: none when festival themes are off
     * ([enabled]) or the user picked a theme during it ([skipped] holds those keys).
     */
    fun active(date: LocalDate, enabled: Boolean, skipped: Set<String>): Festival? =
        if (enabled) on(date)?.takeIf { it.key !in skipped } else null

    /** What to remember as skipped when the user picks a theme on [date]. */
    fun keysOn(date: LocalDate): Set<String> = allOn(date).mapTo(mutableSetOf()) { it.key }
}
