package com.hitandfut.producer.game

import com.hitandfut.producer.engine.*
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

fun Map<String, Any?>.at(vararg keys: String): Any? { var cur: Any? = this; for (k in keys) cur = (cur as Map<*, *>)[k]; return cur }

enum class Channel { WEB, POSTER, TV }
enum class Upgrade { SCRIPT_ROOM, SOUND_STAGE, VFX_UNIT, MARKETING_DEPT, SCREENING_ROOM, CASTING_AGENCY }

/** New (v2) formulas from economy.json — all constants are data, tunable in P4. */
class Formulas(private val eco: Map<String, Any?>) {
    private fun d(vararg k: String) = eco.at(*k).dbl()

    // -------- scene score (Direct mode)
    fun sceneRating(timing: Double, crewFit: Double, camera: Double, performance: Double, investment: Double, luck: Double): Double {
        val raw = d("scoring", "weights", "timing") * timing + d("scoring", "weights", "crewFit") * crewFit + d("scoring", "weights", "camera") * camera +
            d("scoring", "weights", "performance") * performance + d("scoring", "weights", "investment") * investment + d("scoring", "weights", "luck") * luck
        return phpRound((1.0 + 9.0 * raw).coerceIn(1.0, 10.0) * 10) / 10
    }
    val efficientShootBonus get() = d("scoring", "efficientShootBonusRateavg")

    // -------- post-production
    fun polishE(cut: Double, sound: Double, vfx: Double) = d("post", "E", "cut") * cut + d("post", "E", "sound") * sound + d("post", "E", "vfx") * vfx
    fun polishP(e: Double) = d("post", "P", "base") + d("post", "P", "slope") * e

    // -------- promotions
    fun channelCap(c: Channel) = d("promo", "channels", c.name, "cap")
    fun channelUnlock(c: Channel) = eco.at("promo", "channels", c.name, "unlock").int()
    fun channelCostPct(c: Channel): Pair<Double, Double> = eco.at("promo", "channels", c.name, "costPct").arr().let { it[0].dbl() to it[1].dbl() }
    fun channelDays(c: Channel): Pair<Int, Int> = eco.at("promo", "channels", c.name, "days").arr().let { it[0].int() to it[1].int() }
    fun synergy(channels: Int) = if (channels <= 0) 1.0 else d("promo", "synergy", min(channels, 3).toString())
    val centresPerBuzz get() = d("promo", "centresPerBuzz")
    val week1RatePerBuzz get() = d("promo", "week1RatePerBuzz")
    val hypeGapPenalty get() = d("promo", "hypeGapWeek2Penalty")
    val hypeGapScale get() = d("promo", "hypeGapRatingScale")
    val repeatDiminish get() = d("promo", "repeatDiminish")
    val campaignSlotsBase get() = eco.at("promo", "campaignSlotsBase").int()

    // -------- revenue
    val festivalFactor get() = d("time", "festivalCollectionFactor")
    fun festivals(): Map<String, Pair<String, String>> = eco.at("time", "festivals").obj().mapValues { it.value.arr().let { a -> (a[0] as String) to (a[1] as String) } }
    fun musicRights(budget: Long, soundScore: Double): Long = phpRound(budget * d("revenue", "musicRights", "budgetPct") * (d("revenue", "musicRights", "base") + soundScore)).toLong()
    val musicDelayDays get() = eco.at("revenue", "musicRights", "delayDays").int()
    fun tvOttRate(verdict: String) = eco.at("revenue", "tvOttRights", verdict).dbl()
    val forceOutRightsFactor get() = d("revenue", "forceOutRightsFactor")
    val nonTheatricalCap get() = d("revenue", "nonTheatricalCap")
    val pullOutRefundMax get() = d("revenue", "pullOutRefundMax")
    val centreCost get() = eco.at("legacy", "centreCostRupees").lng()
    val maxCentres get() = eco.at("legacy", "maxCentres").int()
    val startingBalance get() = eco.at("legacy", "startingBalance").lng()

    // -------- progression
    fun level(xp: Int): Int { val t = eco.at("progression", "levelThresholds").arr().map { it.int() }; return t.indexOfLast { xp >= it } + 1 }
    fun productionSlots(level: Int): Int = eco.at("progression", "productionSlots").obj().entries.filter { it.key.toInt() <= level }.maxOf { it.value.int() }
    fun verdictXp(v: String) = eco.at("progression", "verdictXp", v).int()
    fun profitXp(profitRupees: Long): Int = if (profitRupees <= 0) 0 else phpRound(10 * log10(profitRupees / 1e7 + 1)).toInt()
    fun jubileeXp(day: Int): Int? = (eco.at("progression", "jubileeXp") as Map<*, *>)[day.toString()]?.int()
    fun upgradeCost(level: Int): Long { val r = eco.at("upgrades", "baseCostRange").arr(); return phpRound(r[0].lng() * Math.pow(d("upgrades", "costGrowth"), level.toDouble())).toLong() }
    fun upgradeMax(u: Upgrade) = eco.at("upgrades", u.name, "maxLevel").int()

    companion object {
        val FLOP_SET = setOf("DISASTER", "UTTER FLOP", "FLOP", "BELOW AVERAGE", "AVERAGE")   // v2 fix: legacy omitted DISASTER and UTTER FLOP
    }
}
