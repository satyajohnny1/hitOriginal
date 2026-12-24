package com.hitandfut.producer.game

import kotlin.math.floor

/** World clock: 1 real minute = 1 game day (design §6). Day 1 starts at `epochMs`. */
class GameClock(val epochMs: Long, val dayMs: Long = GAME_DAY_MS) {
    fun dayAt(trustedNowMs: Long): Int = floor((trustedNowMs - epochMs).toDouble() / dayMs).toInt() + 1
    fun hourOfDay(trustedNowMs: Long): Double = (((trustedNowMs - epochMs) % dayMs) / dayMs.toDouble()) * 24.0

    data class Date(val year: Int, val month: Int, val dayOfMonth: Int, val dayOfYear: Int)
    fun date(day: Int): Date {
        val d0 = day - 1
        val year = d0 / 365 + 1; var doy = d0 % 365
        val dayOfYear = doy + 1
        var month = 0
        while (doy >= MONTHS[month]) { doy -= MONTHS[month]; month++ }
        return Date(year, month + 1, doy + 1, dayOfYear)
    }

    /** Festival window containing `day`, or null (design §6.2 constants from economy.json). */
    fun festival(day: Int, windows: Map<String, Pair<String, String>>): String? {
        val d = date(day); val mmdd = "%02d-%02d".format(d.month, d.dayOfMonth)
        for ((name, w) in windows) {
            val inWin = if (w.first <= w.second) mmdd >= w.first && mmdd <= w.second else mmdd >= w.first || mmdd <= w.second
            if (inWin) return name
        }
        return null
    }

    companion object {
        const val GAME_DAY_MS = 60_000L
        val MONTHS = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    }
}

/** Persisted anchor used to derive a tamper-resistant "trusted now" (design T5). */
data class ClockAnchor(val lastWallMs: Long, val lastElapsedMs: Long, val lastTrustedMs: Long)

class TrustedClock(var anchor: ClockAnchor, private val clampMs: Long = 30L * 24 * 3600 * 1000) {
    /** @param wallMs System.currentTimeMillis, @param elapsedMs SystemClock.elapsedRealtime (resets on reboot) */
    fun now(wallMs: Long, elapsedMs: Long): Long {
        val a = anchor
        val wallDelta = wallMs - a.lastWallMs
        val sameBoot = elapsedMs >= a.lastElapsedMs
        val elapsedDelta = elapsedMs - a.lastElapsedMs
        val delta = when {
            sameBoot && wallDelta < 0 -> elapsedDelta                                   // device clock set back: trust the monotonic clock
            sameBoot && wallDelta > elapsedDelta + clampMs -> elapsedDelta + clampMs   // device clock set far forward: clamp
            sameBoot -> maxOf(wallDelta, elapsedDelta)                                  // normal running
            else -> wallDelta.coerceIn(0, clampMs)                                      // after reboot only wall time is available
        }
        val trusted = a.lastTrustedMs + delta
        anchor = ClockAnchor(wallMs, elapsedMs, trusted)
        return trusted
    }
}
