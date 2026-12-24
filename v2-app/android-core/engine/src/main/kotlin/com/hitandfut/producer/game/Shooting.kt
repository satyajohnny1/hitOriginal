package com.hitandfut.producer.game

import com.hitandfut.producer.engine.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class ShootMode { DIRECT, AUTO }
enum class TimingWindow { EASY, NORMAL, PRO }

data class CastSlot(val role: String, val crewId: String?)
data class ShootSession(val id: String, val filmId: String, val stage: Int, val attempt: Char, val mode: ShootMode, val scene: SceneDef, val environmentId: String, val cost: Long, val seed: Long,
                        val markWindowSec: Double, val actionWindowSec: Double, val cast: List<CastSlot>, val cameras: List<String>)
data class CameraCut(val t: Double, val camera: String)
data class MarkHit(val id: String, val dt: Double)
data class TakeInput(val cuts: List<CameraCut>, val marks: List<MarkHit>, val actionDt: Double?, val durationMs: Long = 0)
data class TakeScore(val rating: Double, val breakdown: Map<String, Double>, val hint: String)

/**
 * Direct-mode scoring (design §10.4). Unity sends *raw inputs* (when each camera was cut to, how far each mark tap was from perfect, how far the
 * ACTION tap was); every score and window is computed here, so nothing on the UI side can inflate a rating.
 */
class ShootingEngine(private val s: Studio) {
    private val c = s.content
    private val cat = c.cards ?: error("scene cards not loaded")
    private val eco = c.economy
    private val crewById = c.crew.associateBy { it.id }
    private val ratingSorted: Map<String, List<Double>> by lazy { c.crew.groupBy { it.role }.mapValues { (_, l) -> l.map { it.baseRating }.sorted() } }
    private fun d(vararg k: String) = eco.at(*k).dbl()
    private val stages = cat.beats

    // ---------------------------------------------------------------- selection helpers
    /** The storyboard card for a stage, or the best-fitting card for the film's genre when none was chosen. */
    fun cardFor(film: Film, stage: Int): String = film.stageCards[stage]
        ?: cat.cards.maxByOrNull { it.beatFit.getValue(stages[stage - 1]) * (cat.genreFit[it.id]?.get(film.genre) ?: 0.55) }!!.id

    fun sceneFor(film: Film, stage: Int): SceneDef = c.scenes.first { it.cardId == cardFor(film, stage) && it.stage == stages[stage - 1] }

    fun environmentFor(film: Film, stage: Int, scene: SceneDef): EnvDef {
        film.stageEnv[stage]?.let { id -> return c.environments.first { it.id == id } }
        val ok = c.environments.filter { it.unlockLevel <= s.level() && stages[stage - 1] in it.stageTags }
        return ok.firstOrNull { film.genre in it.genreTags } ?: ok.first()
    }

    /** HERO = primary actor, HEROINE = primary actress, VILLAIN = second actor (or director if none), EXTRA = generic crowd. */
    fun castFor(film: Film, scene: SceneDef): List<CastSlot> = scene.roles.map { r ->
        CastSlot(r, when (r) { "HERO" -> film.credits.firstOrNull { it.slotKey == "actor:aid" }?.crewId; "HEROINE" -> film.credits.firstOrNull { it.slotKey == "actress:acid" }?.crewId
            "VILLAIN" -> (film.credits.firstOrNull { it.slotKey == "actor:a2" } ?: film.credits.firstOrNull { it.slotKey == "director:did" })?.crewId; else -> null })
    }

    // ---------------------------------------------------------------- start
    fun start(film: Film, stage: Int, attempt: Char, mode: ShootMode, window: TimingWindow, counter: Int): ShootSession {
        if (film.state != FilmState.READY && film.state != FilmState.SHOOTING) throw RuleViolation("film is ${film.state}, not shooting")
        if (stage !in 1..5 || attempt !in "abc") throw RuleViolation("bad stage/attempt")
        if (stage in film.printed) throw RuleViolation("stage $stage already printed")
        if (film.takes.containsKey("$stage:$attempt")) throw RuleViolation("take $stage:$attempt already recorded")
        if (attempt != 'a' && !film.takes.containsKey("$stage:${attempt - 1}")) throw RuleViolation("take ${attempt - 1} must come first")
        val cost = film.cost(stage, attempt); if (s.balance() < cost) throw InsufficientFunds(cost, s.balance())
        val scene = sceneFor(film, stage); val env = environmentFor(film, stage, scene)
        val scale = d("scoring", "windows", "difficultyScale", window.name) * (1 + d("scoring", "windows", "soundStagePerLevel") * s.upgrades.getValue(Upgrade.SOUND_STAGE))
        return ShootSession("S:${film.id}:$stage:$attempt:$counter", film.id, stage, attempt, mode, scene, env.id, cost, film.seed * 131 + stage * 7 + attempt.code,
            d("scoring", "windows", "markSec") * scale, d("scoring", "windows", "actionSec") * scale, castFor(film, scene),
            (env.cameras + scene.beats.flatMap { it.best + it.ok }).distinct())      // extra angles are unlocked per scene (design §15.3)
    }

    // ---------------------------------------------------------------- components
    private fun pct(role: String, rating: Double): Double { val l = ratingSorted[role] ?: return 0.5; return l.count { it <= rating }.toDouble() / l.size }

    fun chemistry(film: Film): Double {
        val hero = film.credits.firstOrNull { it.slotKey == "actor:aid" }?.crewId; val heroine = film.credits.firstOrNull { it.slotKey == "actress:acid" }?.crewId
        val b = d("scoring", "crewFit", "chemistryRules", "base")
        if (hero == null || heroine == null) return b
        var v = b
        for (f in s.films.values) if (f.id != film.id && f.state == FilmState.OUT && f.credits.any { it.crewId == hero } && f.credits.any { it.crewId == heroine })
            v += d("scoring", "crewFit", "chemistryRules", when { f.verdict in setOf("HIT", "SUPER HIT", "BLOCKBUSTER", "INDUSTRY HIT") -> "perHit"; f.verdict in Formulas.FLOP_SET && f.verdict != "AVERAGE" -> "perFlop"; else -> "perOther" })
        return v.coerceIn(d("scoring", "crewFit", "chemistryRules", "min"), d("scoring", "crewFit", "chemistryRules", "max"))
    }

    fun crewFit(film: Film, stage: Int): Double {
        val roles = eco.at("scoring", "crewFit", "beatRoles").obj()[stages[stage - 1]].arr().map { it as String }
        val picks = roles.mapNotNull { r -> film.credits.firstOrNull { it.role.name == r && it.slotKey == Role.valueOf(r).slots[0] } }
        if (picks.isEmpty()) return 0.5
        val rolePct = picks.map { pct(it.role.name, s.crewRuntime(it.crewId).rating) }.average()
        val genre = picks.map { crewById[it.crewId]?.genreAffinity?.get(film.genre) ?: d("scoring", "crewFit", "defaultGenreAffinity") }.average()
        return d("scoring", "crewFit", "role") * rolePct + d("scoring", "crewFit", "genre") * genre + d("scoring", "crewFit", "chemistry") * chemistry(film)
    }

    fun storyScore(film: Film, stage: Int): Double {
        val card = cardFor(film, stage); val def = cat.cards.first { it.id == card }
        val cardFit = def.beatFit.getValue(stages[stage - 1])
        val prev = if (stage == 1) null else cardFor(film, stage - 1)
        val continuity = if (prev == null) 0.7 else if (cat.goodFlows.any { f -> f.zipWithNext().any { it.first == prev && it.second == card } }) 1.0 else 0.5
        val genreFit = cat.genreFit[card]?.get(film.genre) ?: 0.55
        return d("scoring", "performance", "cardFit") * cardFit + d("scoring", "performance", "continuity") * continuity + d("scoring", "performance", "genreFit") * genreFit
    }

    fun investment(film: Film, stage: Int, attempt: Char): Double {
        val spent = listOf('a', 'b', 'c').filter { it <= attempt }.sumOf { film.cost(stage, it) }
        return (spent / (d("scoring", "investment", "denominatorTimesCostA") * film.cost(stage, 'a'))).coerceIn(0.0, 1.0)
    }

    /** Fraction of the scene covered by a fitting camera (best = 1.0, acceptable = 0.6, other = 0.2), weighted by beat length. */
    fun cameraScore(scene: SceneDef, cuts: List<CameraCut>): Double {
        val sorted = cuts.sortedBy { it.t }; val m = d("scoring", "cameraMatch", "best") to d("scoring", "cameraMatch", "ok")
        val other = d("scoring", "cameraMatch", "other"); var total = 0.0
        scene.beats.forEachIndexed { i, b ->
            val end = scene.beats.getOrNull(i + 1)?.t ?: scene.durationSec
            // split the beat window at every cut and weigh each piece
            val edges = (listOf(b.t, end) + sorted.map { it.t }.filter { it > b.t && it < end }).sorted()
            for ((x, y) in edges.zipWithNext()) { val cam = sorted.lastOrNull { it.t <= x }?.camera
                total += (y - x) * when { cam == null -> other; cam in b.best -> m.first; cam in b.ok -> m.second; else -> other } }
        }
        return total / scene.durationSec
    }

    fun timingScore(scene: SceneDef, input: TakeInput, markWindow: Double, actionWindow: Double): Double {
        val action = input.actionDt?.let { max(0.0, 1 - abs(it) / actionWindow) } ?: 0.0
        val byId = input.marks.associateBy { it.id }
        val marks = scene.marks.sumOf { m -> (byId[m.id]?.let { max(0.0, 1 - abs(it.dt) / markWindow) } ?: 0.0) * m.weight } / scene.marks.sumOf { it.weight }
        return d("scoring", "timing", "action") * action + d("scoring", "timing", "marks") * marks
    }

    // ---------------------------------------------------------------- score
    fun validate(session: ShootSession, input: TakeInput) {
        val ids = session.scene.marks.map { it.id }.toSet()
        if (input.cuts.any { it.camera !in session.cameras || it.t < 0 || it.t > session.scene.durationSec + 2 }) throw RuleViolation("camera cut outside the scene or not available in this set")
        if (input.marks.any { it.id !in ids || abs(it.dt) > 5 } || input.marks.map { it.id }.toSet().size != input.marks.size) throw RuleViolation("invalid mark input")
        if (input.actionDt != null && abs(input.actionDt) > 5) throw RuleViolation("invalid action input")
    }

    fun score(film: Film, session: ShootSession, input: TakeInput): TakeScore {
        validate(session, input)
        val timing = timingScore(session.scene, input, session.markWindowSec, session.actionWindowSec)
        return compose(film, session.stage, session.attempt, timing, cameraScore(session.scene, input.cuts), session.seed)
    }

    /** Auto-Direct: Kotlin plays the scene with the design-constant accuracy (0.58) and a plain camera plan, plus seeded variance. */
    fun auto(film: Film, stage: Int, attempt: Char): TakeScore {
        val rng = SeededRng(film.seed * 131 + stage * 7 + attempt.code + 99)
        fun gauss(): Double { val u1 = rng.nextDouble().coerceAtLeast(1e-12); return Math.sqrt(-2 * Math.log(u1)) * Math.cos(2 * Math.PI * rng.nextDouble()) }
        val timing = (d("scoring", "autoDirectTimingAccuracy") + d("scoring", "auto", "timingSd") * gauss()).coerceIn(0.0, 1.0)
        val camera = (d("scoring", "auto", "camera") + d("scoring", "auto", "cameraSd") * gauss()).coerceIn(0.0, 1.0)
        return compose(film, stage, attempt, timing, camera, film.seed * 131 + stage * 7 + attempt.code)
    }

    private fun compose(film: Film, stage: Int, attempt: Char, timing: Double, camera: Double, seed: Long): TakeScore {
        val cast = crewFit(film, stage); val story = storyScore(film, stage); val invest = investment(film, stage, attempt); val luck = SeededRng(seed).nextDouble()
        val rating = s.f.sceneRating(timing, cast, camera, story, invest, luck)
        val parts = linkedMapOf("timing" to timing, "cast" to cast, "camera" to camera, "story" to story, "investment" to invest, "luck" to luck, "rating" to rating)
        return TakeScore(rating, parts, hint(parts))
    }

    private fun hint(p: Map<String, Double>): String {
        val (weak, v) = listOf("timing", "camera", "cast", "story").map { it to p.getValue(it) }.minByOrNull { it.second }!!
        return when { p.getValue("rating") >= 8.5 -> "Superb take — print it."
            weak == "timing" -> "Hit the marks earlier and tighten the ACTION tap — timing was the weak spot (${Math.round(v * 100)} %)."
            weak == "camera" -> "Cut to the camera that fits each beat (low angle for entries, close-up for emotion)."
            weak == "cast" -> "This scene needs stronger or better-suited cast for its beat — check the call sheet."
            else -> "The scene card does not fit this beat or genre well; try a different storyboard card." }
    }
}
