package com.hitandfut.producer.engine

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class EconomyTest {
    private val c = TestSupport.content
    private val e = Economy(c)

    @Test fun jsonParsesNumbersAndNesting() {
        val m = Json.parse("""{"a":[1,2.5,-3],"b":{"c":"x\"y","d":null,"e":true}}""").obj()
        assertEquals(listOf(1L, 2.5, -3L), m["a"].arr())
        assertEquals("x\"y", m["b"].obj()["c"]); assertNull(m["b"].obj()["d"]); assertEquals(true, m["b"].obj()["e"])
    }

    @Test fun phpRoundIsHalfAwayFromZero() { assertEquals(3.0, phpRound(2.5)); assertEquals(-3.0, phpRound(-2.5)); assertEquals(2.0, phpRound(2.49)) }

    @Test fun rateAvgMatchesLegacyFormula() {
        assertEquals(4.0, e.rateAvg(listOf(8.0, 8.0, 8.0, 8.0, 8.0)))
        assertEquals(3.1, e.rateAvg(listOf(7.1, 6.3, 9.9, 2.2, 5.5)))          // (31.0 / 5) / 2
        assertEquals(3.76, e.rateAvg(listOf(7.8, 6.9, 8.2, 7.1, 7.6)))
    }

    @Test fun verdictBoundaries() {
        fun v(x: Double) = e.verdict(x).name
        assertEquals("DISASTER", v(1.49)); assertEquals("UTTER FLOP", v(1.5)); assertEquals("FLOP", v(1.75)); assertEquals("BELOW AVERAGE", v(2.75))
        assertEquals("AVERAGE", v(3.0)); assertEquals("ABOVE AVERAGE", v(3.25)); assertEquals("ABOVE AVERAGE", v(3.64)); assertEquals("HIT", v(3.65))
        assertEquals("SUPER HIT", v(4.0)); assertEquals("BLOCKBUSTER", v(4.2)); assertEquals("INDUSTRY HIT", v(4.4)); assertEquals("INDUSTRY HIT", v(5.0))
    }

    @Test fun crewPointTableIncludingLegacyGapAndNegativeBand() {
        val exp = mapOf(1.0 to -5.0, 1.25 to -4.0, 2.0 to -3.0, 2.5 to -2.5, 2.84 to -2.5, 2.85 to -2.0, 3.0 to 0.0, 3.1 to 0.0, 3.25 to -1.0, 3.49 to -1.0,
            3.5 to 1.0, 3.75 to 2.5, 4.0 to 3.5, 4.49 to 3.5, 4.5 to 5.0, 5.0 to 5.0)
        exp.forEach { (x, p) -> assertEquals(p, e.crewPoint(x), "rateavg $x") }
    }

    @Test fun repricingMatchesPhpFormulaAndQuirks() {
        val actor = c.slot("actor:aid")
        val r = e.reprice(CrewState(10_000_000.0, 5.0), 5.0, actor)
        assertEquals(15_000_000.0, r.rate, 1e-6); assertEquals(10.0, r.rating)
        assertEquals(21.0, e.reprice(CrewState(1e7, 15.95), 5.0, actor).rating)            // legacy: cap applied *before* adding the point
        assertEquals(100_000.0, e.reprice(CrewState(100_000.0, 0.0), -5.0, actor).rate)    // floor 1 lakh
        assertEquals(0.0, e.reprice(CrewState(1e6, 2.0), -5.0, actor).rating)              // clamped at 0
        val w2 = c.slot("writer:w2")                                                      // secondary writer floor is 70,000
        assertEquals(70_000.0, e.reprice(CrewState(100_000.0, 0.0), -5.0, w2).rate)
        assertEquals(0.01, c.slot("actress:acid").multiplier, 1e-9)                       // actress x0.01 vs actor x0.10 (legacy)
    }

    @Test fun openingCentreBrackets() {
        val mid = MidRng()
        assertEquals(80, e.openingCentres(5_000_000, mid))            // < 1 Cr: 40..120
        assertEquals(202, e.openingCentres(33_800_000, mid))          // 3..5 Cr: 125..280
        assertEquals(3900, e.openingCentres(1_500_000_001, mid))      // > 150 Cr: 3800..4000
        assertEquals(1350, e.openingCentres(1_500_000_000, mid))      // exactly 150 Cr falls to fallback 200..2500 (legacy quirk)
        val rng = SeededRng(1)
        repeat(2000) { val x = e.openingCentres(33_800_000, rng); assertTrue(x in 125..280) }
    }

    @Test fun sceneCostsFollowUnitFormula() {
        val costs = e.sceneCosts(40_000_000, 26_000_000, MidRng())       // unit = 14,000,000 / 9
        assertEquals(9, costs.size)
        assertEquals(1_555_556L, costs[0].a); assertEquals(3_111_112L, costs[0].b); assertEquals(5_444_446L, costs[0].c)
        val real = e.sceneCosts(40_000_000, 26_000_000, SeededRng(5))
        real.forEach { assertTrue(it.a in 1_200_000..1_900_000); assertTrue(it.b > it.a && it.c > it.b) }
    }

    @Test fun classicRollsStayInLegacyRanges() {
        val rng = SeededRng(9)
        repeat(50_000) {
            val a = e.rollClassic('a', rng); val b = e.rollClassic('b', rng); val cc = e.rollClassic('c', rng)
            assertTrue(a in 1.0..10.0); assertTrue(b in 2.5..10.0); assertTrue(cc in 4.0..10.0)
            assertEquals(0.0, Math.abs(a * 10 - Math.round(a * 10)), 1e-9)
        }
    }

    @Test fun reviewRatingsQuarterStars() {
        val r = e.reviewRatings(3.82); assertEquals(3.75, r.r1, 1e-9); assertEquals(3.82, r.r2); assertEquals(3.5, r.r3, 1e-9)
    }

    @Test fun finalizeShootIsConsistent() {
        val credits = listOf(Economy.Credit("actor:aid", CrewState(1e7, 4.0)), Economy.Credit("director:did", CrewState(2e7, 10.0)))
        val out = e.finalizeShoot(listOf(7.8, 6.9, 8.2, 7.1, 7.6), 33_800_000, credits, SeededRng(3))
        assertEquals(3.76, out.rateAvg); assertEquals("HIT", out.verdict.name); assertEquals(2.5, out.point)
        assertEquals(1e7 * 1.25, out.repriced.getValue("actor:aid").rate, 1e-6)
        assertTrue(out.relCentres in 125..280); assertEquals("HIT", out.model.tier)
    }
}
