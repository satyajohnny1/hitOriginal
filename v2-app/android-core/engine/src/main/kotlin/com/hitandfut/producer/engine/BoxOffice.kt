package com.hitandfut.producer.engine

import kotlin.math.ceil

class BoxOfficeModel(
    val tier: String, val rateAvg: Double, val relCentres: Int,
    /** centres per milestone key (wk1, wk2, d25, … d600) */ val centres: Map<String, Int>,
    /** gross per milestone bucket (rupees) */ val collections: Map<String, Double>,
    val maxDays: Int, val totalColl: Double,
)

data class RunState(val day: Int, val collection: Long, val centres: Int, val ended: Boolean)

/** Interprets the extracted tier statements (box_office_tiers.json) — no tier constants live in code. */
class BoxOffice(private val c: GameContent, private val parity: ParityConfig = ParityConfig.LEGACY) {

    fun build(rateAvg: Double, relCent: Int, rng: GameRng): BoxOfficeModel {
        val tier = c.box.tiers.first { (it.lo == null || rateAvg >= it.lo) && (it.hi == null || rateAvg < it.hi) }
        val ms = c.box.milestones
        val v = HashMap<String, Double>()
        ms.forEach { v["${it}_cent"] = 0.0; v["${it}_coll"] = 0.0 }
        v["rel_cent"] = relCent.toDouble()
        var total = 0.0
        for (s in tier.statements) when (s) {
            is Decay -> {
                val base = v.getValue(s.base)
                val avg = phpRound(s.divisors.sumOf { base / it } / s.avgOver)
                v["${s.target}_cent"] = s.plus + avg - s.minus
            }
            is Override -> {
                val key = "${s.target}_cent"
                val cur = v.getValue(key)
                val hit = when (s.cmp) { ">=" -> cur >= s.value; ">" -> cur > s.value; "<" -> cur < s.value; "<=" -> cur <= s.value; else -> error(s.cmp) }
                if (hit) v[key] = if (s.randLo != null) rng.phpRand(s.randLo, s.randHi!!).toDouble() else s.const!!.toDouble()
            }
            is Collection -> {
                var sum = 0.0
                for (t in s.terms) {
                    val factor = if (t.factor == "wk1_coll" && !parity.week1ZeroTerm) v.getValue("wk1_cent") else v.getValue(t.factor)
                    sum += factor * rng.phpRand(t.lo, t.hi) * t.days
                }
                v["${s.target}_coll"] = sum
            }
            is SumColl -> total = s.of.sumOf { v.getValue("${it}_coll") }
        }
        var maxDays = c.box.maxDaysDefault
        for (r in c.box.maxDayRules) if (v.getValue("${r.whenZero}_cent") < 1) { maxDays = rng.phpRand(r.lo, r.hi); break }
        return BoxOfficeModel(tier.name, rateAvg, relCent, ms.associateWith { v.getValue("${it}_cent").toInt() }, ms.associateWith { v.getValue("${it}_coll") }, maxDays, total)
    }

    // ---------------------------------------------------------------- run playback
    fun runState(m: BoxOfficeModel, day: Int): RunState {
        if (day >= m.maxDays) return RunState(day, phpRound(m.totalColl).toLong(), 0, true)
        return if (parity.legacyPlayback) legacy(m, day) else interpolated(m, day)
    }

    private fun centOf(m: BoxOfficeModel, v: String): Int = if (v == "rel") m.relCentres else m.centres.getValue(v)

    /** runningAjax.php, driven by run_playback.json. */
    private fun legacy(m: BoxOfficeModel, day: Int): RunState {
        val pb = c.playback
        fun unit(k: String) = m.collections.getValue(k) / pb.unitDivisors.getValue(k)
        for ((idx, s) in pb.segments.withIndex()) {
            if (day >= s.dayLt) continue
            val d = day - s.dayOffset
            var cent = centOf(m, s.centVar)
            val unitKey = s.unit ?: if (idx == 0) "wk1" else null
            val coll = s.prefixColl.sumOf { m.collections.getValue(it) } + (unitKey?.let { unit(it) * d } ?: 0.0)
            if (s.centSwitchAfterDay != null && day > s.centSwitchAfterDay) cent = centOf(m, s.centSwitchVar!!)
            if (s.minCentVar != null && centOf(m, s.minCentVar) < 1) cent = 1
            return RunState(day, phpRound(coll).toLong(), cent, false)
        }
        return RunState(day, phpRound(m.totalColl).toLong(), 0, false)   // legacy: jump to total for day >= 175
    }

    /** Fixed playback: linear within each of the 18 milestone buckets, centres step down at bucket starts. */
    private fun interpolated(m: BoxOfficeModel, day: Int): RunState {
        val ms = c.box.milestones
        val bounds = listOf(0, 7, 14, 25, 50, 75, 100, 125, 150, 175, 200, 250, 300, 350, 365, 400, 450, 500, 600)
        var cum = 0.0
        for (i in ms.indices) {
            val lo = bounds[i]; val hi = bounds[i + 1]
            val g = m.collections.getValue(ms[i])
            if (day < hi) {
                val frac = (day - lo).toDouble() / (hi - lo)
                val cent = if (i == 0) m.relCentres else m.centres.getValue(ms[i - 1])
                return RunState(day, phpRound(cum + g * frac).toLong(), cent.coerceAtLeast(1), false)
            }
            cum += g
        }
        return RunState(day, phpRound(m.totalColl).toLong(), 1, false)
    }

    /** Collection credited by weekly settlement k (1-based): coll(7k) − coll(7(k−1)); the last week is capped at the final total. */
    fun cumulative(m: BoxOfficeModel, day: Int): Long = runState(m, day).collection
}

/** theatre lists per milestone: nested random subsets (legacy shootout.php allocation). */
class TheatreAllocator {
    data class Allocation(val lists: Map<String, List<Int>>, val maxTheatre: Int)

    fun allocate(theatres: List<Theatre>, centres: Map<String, Int>, rng: GameRng): Allocation {
        val byCity = theatres.groupBy { it.city }
        val pool = ArrayList<Int>()
        for ((_, list) in byCity) {
            val ids = list.map { it.id }.toMutableList()
            if (list.size > 10) {
                rng.shuffle(ids); rng.shuffle(ids)
                pool += ids.take(ceil(list.size / 6.0).toInt() + 1)
            } else pool += ids
        }
        rng.shuffle(pool); rng.shuffle(pool)
        val order = listOf("d25", "d50", "d75", "d100", "d150", "d175", "d200", "d250", "d300")
        val lists = LinkedHashMap<String, List<Int>>()
        var prev: MutableList<Int> = pool
        for ((i, k) in order.withIndex()) {
            val n = centres.getValue(k)
            if (i > 0) rng.shuffle(prev)
            val cur = prev.take(n.coerceAtMost(prev.size)).toMutableList()
            lists[k] = cur; prev = cur
        }
        val maxT = order.reversed().firstNotNullOfOrNull { lists[it]?.firstOrNull() } ?: pool.first()
        return Allocation(lists, maxT)
    }
}
