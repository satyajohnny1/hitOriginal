package com.hitandfut.producer.engine

import kotlin.math.ceil
import kotlin.math.floor

data class SceneCost(val a: Long, val b: Long, val c: Long)
data class CrewState(val rate: Double, val rating: Double)
data class RepriceResult(val rate: Double, val rating: Double)
data class ReviewRatings(val r1: Double, val r2: Double, val r3: Double)

/** Pure economy formulas ported from the legacy PHP (see docs/parity/extraction-report.md). */
class Economy(private val c: GameContent, private val parity: ParityConfig = ParityConfig.LEGACY) {

    /** makemovieAjax.php: 9 scene rows (only 5 are charged); a = unit ± jitter, b = 2x, c = 3.5x. */
    fun sceneCosts(budget: Long, castCost: Long, rng: GameRng): List<SceneCost> {
        val s = c.scene
        val unit = (budget - castCost).toDouble() / s.unitDivisor
        fun jit(base: Double) = rng.phpRand(base * s.jitterLoPct / 100, base * s.jitterHiPct / 100) - rng.phpRand(base * s.jitterLoPct / 100, base * s.jitterHiPct / 100)
        val a = List(9) { phpRound(unit + jit(unit)).toLong() }
        return List(9) { i ->
            val aBase = if (parity.jitterUsesScene1) a[0] else a[i]
            val b = phpRound(s.bMultiplier * a[i] + jit(s.bMultiplier * aBase)).toLong()
            val cc = phpRound(s.cMultiplier * a[i] + jit(s.cMultiplier * aBase)).toLong()
            SceneCost(a[i], b, cc)
        }
    }

    /** ratingAjax.php: a = 1.0–10.0, b = 2.5–10.0, c = 4.0–10.0 in 0.1 steps. */
    fun rollClassic(attempt: Char, rng: GameRng): Double {
        val r = when (attempt) { 'a' -> c.scene.rollA; 'b' -> c.scene.rollB; 'c' -> c.scene.rollC; else -> error("attempt $attempt") }
        return rng.nextInt(r.first, r.last) / c.scene.rollDivisor.toDouble()
    }

    /** shootout.php: number_format((sum / 5) / 2, 2). */
    fun rateAvg(bestOfFive: List<Double>): Double {
        require(bestOfFive.size == 5)
        return phpRound((bestOfFive.sum() / 5) / 2 * 100) / 100
    }

    fun verdict(rateAvg: Double): VerdictBand = c.verdicts.first { it.contains(rateAvg) }
    fun verdictIndex(rateAvg: Double): Int = c.verdicts.indexOfFirst { it.contains(rateAvg) }

    /** Crew point; the legacy table has a gap at [3.0, 3.25) which yields 0 and a negative point at [3.25, 3.5). */
    fun crewPoint(rateAvg: Double): Double = c.crewPoints.firstOrNull { it.contains(rateAvg) }?.point ?: 0.0

    /** shootout.php re-pricing of one credited person. */
    fun reprice(state: CrewState, point: Double, slot: RepriceSlot): RepriceResult {
        var rem = ((state.rate * (point / slot.divisor) * 10) / 100) + state.rate
        if (rem < 100000) rem = slot.floor.toDouble()
        var ratt = state.rating
        if (ratt > c.ratingCapIfAbove) ratt = c.ratingCapTo
        ratt += point
        if (ratt < 0) ratt = 0.0
        return RepriceResult(rem, ratt)
    }

    /** Opening centres from the *actual spend* (rupees), first matching bracket wins. */
    fun openingCentres(spend: Long, rng: GameRng): Int {
        for (b in c.brackets) {
            val hit = when {
                b.fallback -> true
                b.spendGte != null && b.spendLt != null -> spend >= b.spendGte && spend < b.spendLt
                b.spendLt != null -> spend < b.spendLt
                b.spendGt != null -> spend > b.spendGt
                else -> false
            }
            if (hit) return rng.phpRand(b.min, b.max)
        }
        error("no bracket")
    }

    /** Review stars shown on the report (quarter-star roundings). */
    fun reviewRatings(rateAvg: Double): ReviewRatings {
        val fl = floor(rateAvg)
        val r1 = fl + ceil((rateAvg - fl) / 0.25) * 0.25 - 0.25
        val r3 = fl + floor((rateAvg - fl) / 0.25) * 0.25 - 0.25
        return ReviewRatings(r1, rateAvg, r3)
    }

    data class Credit(val slotKey: String, val state: CrewState)
    data class ShootOutcome(val rateAvg: Double, val verdict: VerdictBand, val point: Double, val repriced: Map<String, RepriceResult>, val relCentres: Int, val model: BoxOfficeModel)

    /** Everything the legacy shoot-out did, as one pure function (the use-case wrapper adds idempotency in P3). */
    fun finalizeShoot(bestOfFive: List<Double>, spend: Long, credits: List<Credit>, rng: GameRng): ShootOutcome =
        finalizeRated(rateAvg(bestOfFive), spend, credits, rng)

    /** Same, from an already computed 0–5 rating (v2: stage average + post-production polish). */
    fun finalizeRated(rateAvg: Double, spend: Long, credits: List<Credit>, rng: GameRng): ShootOutcome {
        val point = crewPoint(rateAvg)
        val repriced = credits.associate { it.slotKey to reprice(it.state, point, c.slot(it.slotKey)) }
        val rel = openingCentres(spend, rng)
        return ShootOutcome(rateAvg, verdict(rateAvg), point, repriced, rel, BoxOffice(c, parity).build(rateAvg, rel, rng))
    }
}
