package com.hitandfut.producer.engine

import java.io.File

data class VerdictBand(val name: String, val lo: Double?, val hi: Double?) {
    fun contains(x: Double) = (lo == null || x >= lo) && (hi == null || x < hi)
}
data class PointRow(val lo: Double?, val hi: Double?, val point: Double) {
    fun contains(x: Double) = (lo == null || x >= lo) && (hi == null || x < hi)
}
data class Bracket(val spendGte: Long?, val spendLt: Long?, val spendGt: Long?, val fallback: Boolean, val min: Int, val max: Int)
data class RepriceSlot(val table: String, val idVar: String, val divisor: Int, val multiplier: Double, val floor: Long) { val key get() = "$table:$idVar" }

data class Term(val factor: String, val lo: Int, val hi: Int, val days: Int)
sealed interface Stmt
data class Decay(val target: String, val base: String, val divisors: List<Double>, val avgOver: Int, val plus: Int, val minus: Int) : Stmt
data class Override(val target: String, val cmp: String, val value: Int, val randLo: Int?, val randHi: Int?, val const: Int?) : Stmt
data class Collection(val target: String, val terms: List<Term>) : Stmt
data class SumColl(val of: List<String>) : Stmt
data class Tier(val name: String, val lo: Double?, val hi: Double?, val statements: List<Stmt>)
data class MaxDayRule(val whenZero: String, val lo: Int, val hi: Int)
data class BoxOfficeConfig(val milestones: List<String>, val tiers: List<Tier>, val maxDayRules: List<MaxDayRule>, val maxDaysDefault: Int)

data class PlaybackSegment(val dayLt: Int, val dayOffset: Int, val centVar: String, val prefixColl: List<String>, val unit: String?,
                           val centSwitchAfterDay: Int?, val centSwitchVar: String?, val minCentVar: String?)
data class Playback(val segments: List<PlaybackSegment>, val unitDivisors: Map<String, Int>)

data class SceneRules(val unitDivisor: Int, val bMultiplier: Double, val cMultiplier: Double, val jitterLoPct: Int, val jitterHiPct: Int,
                      val rollA: IntRange, val rollB: IntRange, val rollC: IntRange, val rollDivisor: Int)

data class CrewMember(val id: String, val role: String, val name: String, val grade: String, val baseRate: Long, val baseRating: Double, val genreAffinity: Map<String, Double> = emptyMap())
data class Theatre(val id: Int, val city: String, val capacity: Int, val name: String = "", val code: String = "")

data class MarkDef(val id: String, val t: Double, val weight: Double)
data class BeatDef(val t: Double, val best: Set<String>, val ok: Set<String>)
data class TrackKey(val t: Double, val waypoint: String, val clip: String)
data class SceneDef(val id: String, val title: String, val cardId: String, val stage: String, val roles: List<String>, val difficulty: Double, val durationSec: Double,
                    val marks: List<MarkDef>, val beats: List<BeatDef>, val tracks: Map<String, List<TrackKey>>)
data class CardDef(val id: String, val name: String, val risk: String, val beatFit: Map<String, Double>)
data class CardCatalog(val beats: List<String>, val cards: List<CardDef>, val riskCostMod: Map<String, Double>, val goodFlows: List<List<String>>, val genreFit: Map<String, Map<String, Double>>)
data class EnvDef(val id: String, val name: String, val genreTags: List<String>, val stageTags: List<String>, val cameras: List<String>, val unlockLevel: Int)

class GameContent(
    val verdicts: List<VerdictBand>, val crewPoints: List<PointRow>, val ratingCapIfAbove: Double, val ratingCapTo: Double,
    val brackets: List<Bracket>, val repricing: List<RepriceSlot>, val box: BoxOfficeConfig, val playback: Playback, val scene: SceneRules,
    val crew: List<CrewMember>, val theatres: List<Theatre>, val economy: Map<String, Any?>,
    val scenes: List<SceneDef> = emptyList(), val cards: CardCatalog? = null, val environments: List<EnvDef> = emptyList(),
) {
    fun slot(key: String) = repricing.first { it.key == key }

    companion object {
        fun load(dir: File): GameContent = load { File(dir, it).readText() }

        /** @param read returns the text of a content file by name (files on desktop, APK assets on Android) */
        fun load(read: (String) -> String): GameContent {
            fun j(n: String) = Json.parse(read(n)).obj()
            val v = j("verdicts.json")
            val verdicts = v["verdicts"].arr().map { it.obj().let { m -> VerdictBand(m["name"] as String, m["lo"].dblOrNull(), m["hi"].dblOrNull()) } }
            val points = v["crewPoint"].arr().map { it.obj().let { m -> PointRow(m["lo"].dblOrNull(), m["hi"].dblOrNull(), m["point"].dbl()) } }
            val rp = j("repricing.json")
            val slots = rp["slots"].arr().map { it.obj().let { m -> RepriceSlot(m["table"] as String, m["idVar"] as String, m["divisor"].int(), m["multiplier"].dbl(), m["floor"].lng()) } }
            val cap = rp["ratingCap"].obj()
            val br = j("opening_centres.json")["brackets"].arr().map {
                it.obj().let { m -> Bracket((m["spendGte"] as Number?)?.toLong(), (m["spendLt"] as Number?)?.toLong(), (m["spendGt"] as Number?)?.toLong(), m["fallback"] == true, m["min"].int(), m["max"].int()) }
            }
            val bo = j("box_office_tiers.json")
            val tiers = bo["tiers"].arr().map { t ->
                val m = t.obj()
                val stmts = m["statements"].arr().map { sObj ->
                    val s = sObj.obj()
                    when (s["op"]) {
                        "decay" -> Decay(s["target"] as String, s["base"] as String, s["divisors"].arr().map { it.dbl() }, s["avgOver"].int(), (s["plus"] as Number?)?.toInt() ?: 0, (s["minus"] as Number?)?.toInt() ?: 0)
                        "override" -> {
                            val set = s["set"].obj()
                            val r = set["rand"]?.arr()
                            Override(s["target"] as String, s["cmp"] as String, s["value"].int(), r?.get(0)?.int(), r?.get(1)?.int(), (set["const"] as Number?)?.toInt())
                        }
                        "collection" -> Collection(s["target"] as String, s["terms"].arr().map { tt -> tt.obj().let { x -> Term(x["factor"] as String, x["rand"].arr()[0].int(), x["rand"].arr()[1].int(), x["days"].int()) } })
                        "sum" -> SumColl(s["of"].arr().map { it as String })
                        else -> error("unknown op ${s["op"]}")
                    }
                }
                Tier(m["name"] as String, m["lo"].dblOrNull(), m["hi"].dblOrNull(), stmts)
            }
            val md = bo["maxDays"].obj()
            val box = BoxOfficeConfig(bo["milestones"].arr().map { it as String }, tiers,
                md["chain"].arr().map { it.obj().let { m -> MaxDayRule(m["whenZero"] as String, m["rand"].arr()[0].int(), m["rand"].arr()[1].int()) } }, md["default"].int())
            val pb = j("run_playback.json")
            val playback = Playback(pb["segments"].arr().map {
                it.obj().let { m -> PlaybackSegment(m["dayLt"].int(), m["dayOffset"].int(), m["centVar"] as String, m["prefixColl"].arr().map { x -> x as String }, m["unit"] as String?,
                    (m["centSwitchAfterDay"] as Number?)?.toInt(), m["centSwitchVar"] as String?, m["minCentVar"] as String?) }
            }, pb["unitDivisors"].obj().mapValues { it.value.int() })
            val sr = j("scene_rules.json")
            val rolls = sr["rolls"].obj()
            fun rng(k: String) = rolls[k].arr().let { it[0].int()..it[1].int() }
            val scene = SceneRules(sr["unitDivisor"].int(), sr["bMultiplier"].dbl(), sr["cMultiplier"].dbl(), sr["jitterPct"].arr()[0].int(), sr["jitterPct"].arr()[1].int(),
                rng("a"), rng("b"), rng("c"), rolls["divisor"].int())
            val crew = j("crew.json")["crew"].arr().map { it.obj().let { m -> CrewMember(m["id"] as String, m["role"] as String, m["name"] as String, m["grade"] as String, m["baseRate"].lng(), m["baseRating"].dbl(), (m["genreAffinity"] as Map<*, *>?)?.entries?.associate { e -> e.key as String to e.value.dbl() } ?: emptyMap()) } }
            val th = j("theatres.json")["theatres"].arr().map { it.obj().let { m -> Theatre(m["id"].int(), m["city"] as String, m["capacity"].int(), m["name"] as? String ?: "", m["code"] as? String ?: "") } }
            val sj = j("scenes.json")
            val scenes = sj["scenes"].arr().map { x -> val m = x.obj(); val ch = m["choreography"].obj()
                SceneDef(m["sceneId"] as String, m["title"] as String, m["cardId"] as String, m["stage"] as String, m["roles"].arr().map { it as String }, m["difficulty"].dbl(), ch["durationSec"].dbl(),
                    ch["marks"].arr().map { mk -> mk.obj().let { MarkDef(it["id"] as String, it["t"].dbl(), it["w"].dbl()) } },
                    ch["beats"].arr().map { b -> b.obj().let { BeatDef(it["t"].dbl(), it["best"].arr().map { c -> c as String }.toSet(), it["ok"].arr().map { c -> c as String }.toSet()) } },
                    ch["tracks"].obj().mapValues { (_, v) -> v.arr().map { k -> k.obj().let { TrackKey(it["t"].dbl(), it["wp"] as String, it["clip"] as String) } } }) }
            val cj = j("sceneCards.json")
            val cards = CardCatalog(cj["beats"].arr().map { it as String }, cj["cards"].arr().map { c -> c.obj().let { CardDef(it["id"] as String, it["name"] as String, it["risk"] as String, it["beatFit"].obj().mapValues { v -> v.value.dbl() }) } },
                cj["riskProfiles"].obj().mapValues { it.value.obj()["costMod"].dbl() }, cj["goodFlows"].arr().map { f -> f.arr().map { it as String } }, cj["genreFit"].obj().mapValues { (_, v) -> v.obj().mapValues { g -> g.value.dbl() } })
            val envs = j("environments.json")["environments"].arr().map { e -> e.obj().let { EnvDef(it["environmentId"] as String, it["displayName"] as String, it["genreTags"].arr().map { g -> g as String }, it["stageTags"].arr().map { g -> g as String }, it["cameraPresetIds"].arr().map { g -> g as String }, it["unlockLevel"].int()) } }
            return GameContent(verdicts, points, cap["ifAbove"].dbl(), cap["setTo"].dbl(), br, slots, box, playback, scene, crew, th, j("economy.json"), scenes, cards, envs)
        }
    }
}

/** Switches for reproducing (true) or fixing (false) legacy defects. Defaults reproduce the web game. */
data class ParityConfig(
    /** b/c re-shoot jitter is derived from scene 1's cost for every scene (legacy). */
    val jitterUsesScene1: Boolean = true,
    /** Week-1 formula multiplies `wk1_coll` which is always 0 (legacy). Fixed form uses `wk1_cent`. */
    val week1ZeroTerm: Boolean = true,
    /** Run playback exactly as runningAjax.php (incl. d25 ÷ 11 and the jump at day 175). Fixed form interpolates all 18 milestones. */
    val legacyPlayback: Boolean = true,
) {
    companion object { val LEGACY = ParityConfig(); val FIXED = ParityConfig(false, false, false) }
}
