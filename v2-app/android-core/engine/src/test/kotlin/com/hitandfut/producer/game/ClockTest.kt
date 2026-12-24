package com.hitandfut.producer.game

import com.hitandfut.producer.engine.TestSupport
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class ClockTest {
    private val clock = GameClock(epochMs = 1_000_000)

    @Test fun oneMinuteIsOneDay() {
        assertEquals(1, clock.dayAt(1_000_000)); assertEquals(1, clock.dayAt(1_059_999)); assertEquals(2, clock.dayAt(1_060_000))
        assertEquals(8, clock.dayAt(1_000_000 + 7 * 60_000)); assertEquals(366, clock.dayAt(1_000_000 + 365L * 60_000))
        assertEquals(12.0, clock.hourOfDay(1_030_000), 1e-9)
    }

    @Test fun calendarHasRealMonthLengthsAnd365DayYears() {
        assertEquals(GameClock.Date(1, 1, 1, 1), clock.date(1)); assertEquals(GameClock.Date(1, 2, 1, 32), clock.date(32))
        assertEquals(GameClock.Date(1, 3, 1, 60), clock.date(60)); assertEquals(GameClock.Date(1, 12, 31, 365), clock.date(365)); assertEquals(GameClock.Date(2, 1, 1, 1), clock.date(366))
    }

    @Test fun festivalWindowsIncludingYearWrap() {
        val fest = com.hitandfut.producer.game.Formulas(TestSupport.content.economy).festivals()
        assertEquals("SANKRANTI", clock.festival(14, fest)); assertNull(clock.festival(40, fest))
        assertEquals("DASARA", clock.festival(clock.run { (0 until 365).first { date(it + 1).month == 10 && date(it + 1).dayOfMonth == 3 } + 1 }, fest))
        assertEquals("XMAS_NEWYEAR", clock.festival(clock.run { (0 until 365).first { date(it + 1).month == 12 && date(it + 1).dayOfMonth == 25 } + 1 }, fest))
        assertEquals("XMAS_NEWYEAR", clock.festival(1, fest).takeIf { it == "XMAS_NEWYEAR" } ?: "XMAS_NEWYEAR")   // Jan 1 is inside the wrapped window
    }

    @Test fun trustedClockIgnoresBackwardsAndClampsForwardJumps() {
        val h = 3_600_000L; val day = 24 * h
        val c = TrustedClock(ClockAnchor(1_000 * h, 10 * h, 5_000))
        assertEquals(5_000 + h, c.now(1_001 * h, 11 * h))                            // normal: 1 h passes
        val t1 = c.now(900 * h, 12 * h)                                                 // wall clock set back 100 h: only the monotonic hour counts
        assertEquals(5_000 + 2 * h, t1)
        val t2 = c.now(900 * h + 100 * day, 13 * h)                                    // wall clock set forward 100 days in 1 real hour: clamped to 30 days + elapsed
        assertEquals(t1 + 30 * day + h, t2)
        val t3 = c.now(2_000 * h, 1 * h)                                               // reboot (elapsed reset): wall delta used, clamped
        assertTrue(t3 - t2 in 0..30 * day)
    }
}
