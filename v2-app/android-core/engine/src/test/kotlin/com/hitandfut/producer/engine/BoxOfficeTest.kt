package com.hitandfut.producer.engine

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class BoxOfficeTest {
    private val c = TestSupport.content

    /** Expected values are hand-computed from the PHP source of the HIT tier (shootout.php) with rand() replaced by the range midpoint. */
    @Test fun hitTierGoldenWithMidpointRandom() {
        val m = BoxOffice(c).build(3.8, 200, MidRng())
        assertEquals("HIT", m.tier)
        val exp = mapOf("wk1" to 143, "wk2" to 110, "d25" to 59, "d50" to 28, "d75" to 6, "d100" to 3, "d125" to 0, "d150" to 0, "d600" to 0)
        exp.forEach { (k, v) -> assertEquals(v, m.centres[k], k) }                         // note d100: round(2.5) = 3 (PHP half away from zero)
        assertEquals(60_000_000.0, m.collections.getValue("wk1"))                        // wk1_coll term is 0, only rel * 60000 * 5 remains
        assertEquals(26_950_000.0, m.collections.getValue("wk2"))
        assertEquals(39_087_500.0, m.collections.getValue("d25"))
        assertEquals(7_000_000.0, m.collections.getValue("d50"))
        assertEquals(975_000.0, m.collections.getValue("d75"))
        assertEquals(618_750.0, m.collections.getValue("d100"))
        assertEquals(134_631_250.0, m.totalColl)
        assertEquals(112, m.maxDays)                                                       // first zero bucket is d125 -> rand(101,124)
    }

    @Test fun disasterQuirksAndFixToggle() {
        val legacy = BoxOffice(c, ParityConfig.LEGACY).build(1.0, 100, MidRng())
        assertEquals("DISASTER", legacy.tier)
        assertEquals(0.0, legacy.collections.getValue("wk1"))                              // week-1 collection is 0 in the DISASTER tier
        assertEquals(0, legacy.centres.getValue("d50"))                                    // d50 is forced to 0
        val fixed = BoxOffice(c, ParityConfig.FIXED).build(1.0, 100, MidRng())
        assertTrue(fixed.collections.getValue("wk1") > 0.0)
    }

    @Test fun everyRateAvgMapsToATierAndProducesSaneModel() {
        val rng = SeededRng(11)
        for (x in 0..500) {
            val ra = x / 100.0
            val m = BoxOffice(c).build(ra, rng.nextInt(40, 4000), rng)
            assertTrue(m.totalColl >= 0.0 && m.maxDays >= 0, "rate $ra")
            assertEquals(18, m.centres.size)
        }
    }

    @Test fun higherVerdictEarnsMoreOnAverage() {
        fun mean(ra: Double): Double { val r = SeededRng(21); return (1..400).sumOf { BoxOffice(c).build(ra, 250, r).totalColl } / 400 }
        val means = listOf(1.0, 2.0, 3.1, 3.4, 3.8, 4.1, 4.3, 4.6).map(::mean)
        for (i in 1 until means.size) assertTrue(means[i] > means[i - 1], "tier ${i} should beat tier ${i - 1}: $means")
    }

    @Test fun legacyPlaybackMatchesRunningAjaxAnchors() {
        val bo = BoxOffice(c); val m = bo.build(3.8, 200, MidRng())
        val w1 = m.collections.getValue("wk1"); val w2 = m.collections.getValue("wk2")
        assertEquals(0L, bo.runState(m, 0).collection); assertEquals(200, bo.runState(m, 0).centres)
        assertEquals(Math.round(w1 / 7 * 3), bo.runState(m, 3).collection)
        assertEquals(Math.round(w1), bo.runState(m, 7).collection); assertEquals(m.centres["wk1"], bo.runState(m, 7).centres)
        assertEquals(Math.round(w1 + w2), bo.runState(m, 14).collection)
        assertEquals(Math.round(w1 + w2 + m.collections.getValue("d25")), bo.runState(m, 25).collection)
        val end = bo.runState(m, m.maxDays); assertTrue(end.ended); assertEquals(Math.round(m.totalColl), end.collection)
    }

    /** FIXED mode must never decrease. LEGACY reproduces the web game, whose d25 bucket is divided by 11 but indexed by (day-14), so the
     *  curve overshoots and dips back around days 21–28 (design §2.9 quirk 10); everywhere else it must be monotonic. */
    @Test fun playbackMonotonicity() {
        for (p in listOf(ParityConfig.LEGACY, ParityConfig.FIXED)) {
            val bo = BoxOffice(c, p); val rng = SeededRng(5)
            var dips = 0
            repeat(60) {
                val m = bo.build(rng.nextInt(180, 480) / 100.0, rng.nextInt(60, 1500), rng)
                var last = -1L
                for (d in 0 until minOf(m.maxDays, 174)) {
                    val s = bo.runState(m, d)
                    if (s.collection < last) { dips++; if (p == ParityConfig.LEGACY) assertTrue(d in 21..29, "unexpected legacy dip on day $d") else fail<Unit>("FIXED must not dip (day $d, ${m.tier})") }
                    last = s.collection; assertTrue(s.centres >= 0)
                }
            }
            if (p == ParityConfig.FIXED) assertEquals(0, dips)
        }
    }

    @Test fun fixedPlaybackReachesTotalWithoutJump() {
        val bo = BoxOffice(c, ParityConfig.FIXED); val m = bo.build(4.5, 900, SeededRng(2))
        val before = bo.runState(m, minOf(m.maxDays - 1, 599)).collection
        assertTrue(before <= Math.round(m.totalColl))
        assertEquals(Math.round(m.totalColl), bo.runState(m, m.maxDays).collection)
    }

    @Test fun theatreAllocationNestedAndDeterministic() {
        val m = BoxOffice(c).build(3.8, 400, SeededRng(1))
        val a = TheatreAllocator().allocate(c.theatres, m.centres, SeededRng(77))
        val b = TheatreAllocator().allocate(c.theatres, m.centres, SeededRng(77))
        assertEquals(a.lists, b.lists)
        val order = listOf("d25", "d50", "d75", "d100", "d150", "d175", "d200", "d250", "d300")
        for ((x, y) in order.zip(order.drop(1))) assertTrue(a.lists.getValue(x).containsAll(a.lists.getValue(y)), "$y not subset of $x")
        val byCity = c.theatres.groupBy { it.city }
        val pool = byCity.values.sumOf { if (it.size > 10) Math.ceil(it.size / 6.0).toInt() + 1 else it.size }
        assertTrue(a.lists.getValue("d25").size <= pool); assertEquals(minOf(m.centres.getValue("d25"), pool), a.lists.getValue("d25").size)
        assertEquals(a.lists.getValue("d25").size, a.lists.getValue("d25").toSet().size)
    }
}
