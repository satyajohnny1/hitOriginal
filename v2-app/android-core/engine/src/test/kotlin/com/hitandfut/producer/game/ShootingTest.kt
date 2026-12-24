package com.hitandfut.producer.game

import com.hitandfut.producer.engine.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ShootingTest {
    private val content get() = TestSupport.content
    private fun ready(s: Studio = Sim.newStudio(), id: String = "m1", genre: String = "ACTION", seed: Long = 7, budget: Long = 40_000_000, cast: List<CastCredit>? = null): Film {
        s.createFilm(id, "T", genre, budget, seed, 1); s.signContract(id, cast ?: Sim.cheapCast(s, 1), 1); return s.films.getValue(id)
    }
    private fun best(scene: SceneDef) = TakeInput(scene.beats.map { CameraCut(it.t, it.best.first()) }, scene.marks.map { MarkHit(it.id, 0.0) }, 0.0)
    private fun poor(scene: SceneDef) = TakeInput(emptyList(), emptyList(), null)                                      // no cuts, no marks, no ACTION

    @Test fun everyCardAndStageHasAScene() {
        val s = Sim.newStudio(); val f = ready(s); val e = ShootingEngine(s)
        for (st in 1..5) { val sc = e.sceneFor(f, st); assertEquals(content.cards!!.beats[st - 1], sc.stage); assertTrue(e.environmentFor(f, st, sc).stageTags.contains(sc.stage)) }
        assertEquals(50, content.scenes.size)
        f.stageCards[3] = "TWIST"; assertEquals("twist_interval_01", e.sceneFor(f, 3).id)                                          // storyboard choice wins
        f.stageCards.remove(3); assertTrue(e.cardFor(f, 3).isNotEmpty())                                                           // sensible default otherwise
    }

    @Test fun perfectPlayBeatsSloppyPlayBeatsNoPlay() {
        val s = Sim.newStudio(); val f = ready(s); val e = ShootingEngine(s)
        val sess = e.start(f, 3, 'a', ShootMode.DIRECT, TimingWindow.NORMAL, 1)
        val perfect = e.score(f, sess, best(sess.scene)); val sloppy = e.score(f, sess, TakeInput(sess.scene.beats.map { CameraCut(it.t, "WIDE") }, sess.scene.marks.map { MarkHit(it.id, 0.2) }, 0.25))
        val none = e.score(f, sess, poor(sess.scene))
        assertTrue(perfect.rating > sloppy.rating && sloppy.rating > none.rating, "${perfect.rating} > ${sloppy.rating} > ${none.rating}")
        assertEquals(1.0, perfect.breakdown.getValue("timing"), 1e-9); assertEquals(1.0, perfect.breakdown.getValue("camera"), 1e-9)
        assertTrue(none.rating in 1.0..10.0 && perfect.rating in 1.0..10.0); assertTrue(perfect.hint.isNotBlank())
    }

    @Test fun cameraScoreWeighsTimeSpentOnFittingCameras() {
        val s = Sim.newStudio(); val e = ShootingEngine(s); val sc = content.scenes.first { it.cardId == "ACTION" && it.stage == "INTERVAL" }
        assertEquals(1.0, e.cameraScore(sc, sc.beats.map { CameraCut(it.t, it.best.first()) }), 1e-9)
        assertEquals(0.2, e.cameraScore(sc, listOf(CameraCut(0.0, "HIGH_ANGLE"))), 1e-9)                                            // never a fitting camera
        assertEquals(0.2, e.cameraScore(sc, emptyList()), 1e-9)                                                                    // no cuts at all = the unplanned shot
        val half = e.cameraScore(sc, listOf(CameraCut(0.0, sc.beats[0].best.first()), CameraCut(sc.beats[1].t, "HIGH_ANGLE")))
        assertTrue(half > 0.2 && half < 1.0)
        assertEquals(e.cameraScore(sc, listOf(CameraCut(5.0, "WIDE"), CameraCut(0.0, "MEDIUM"))), e.cameraScore(sc, listOf(CameraCut(0.0, "MEDIUM"), CameraCut(5.0, "WIDE"))), 1e-9)   // order of cuts is irrelevant
    }

    @Test fun timingUsesWindowsAndMissedMarksCountAsZero() {
        val s = Sim.newStudio(); val e = ShootingEngine(s); val sc = content.scenes.first { it.cardId == "ACTION" && it.stage == "INTERVAL" }
        val mw = 0.25; val aw = 0.30
        assertEquals(1.0, e.timingScore(sc, best(sc), mw, aw), 1e-9)
        assertEquals(0.5, e.timingScore(sc, TakeInput(emptyList(), sc.marks.map { MarkHit(it.id, 0.0) }, null), mw, aw), 1e-9)       // marks perfect, action missed
        assertEquals(0.5, e.timingScore(sc, TakeInput(emptyList(), emptyList(), 0.0), mw, aw), 1e-9)                                  // action perfect, all marks missed
        assertEquals(0.0, e.timingScore(sc, TakeInput(emptyList(), sc.marks.map { MarkHit(it.id, 0.6) }, 0.9), mw, aw), 1e-9)         // outside the windows
        val late = e.timingScore(sc, TakeInput(emptyList(), sc.marks.map { MarkHit(it.id, 0.125) }, 0.15), mw, aw); assertEquals(0.5, late, 1e-9)   // exactly half a window off
    }

    @Test fun windowsScaleWithDifficultyAndSoundStage() {
        val s = Sim.newStudio(); val f = ready(s); val e = ShootingEngine(s)
        val easy = e.start(f, 1, 'a', ShootMode.DIRECT, TimingWindow.EASY, 1); val normal = e.start(f, 1, 'a', ShootMode.DIRECT, TimingWindow.NORMAL, 2); val pro = e.start(f, 1, 'a', ShootMode.DIRECT, TimingWindow.PRO, 3)
        assertTrue(easy.markWindowSec > normal.markWindowSec && normal.markWindowSec > pro.markWindowSec); assertEquals(0.25, normal.markWindowSec, 1e-9); assertEquals(0.30, normal.actionWindowSec, 1e-9)
        s.xp = 600; s.buyUpgrade(Upgrade.SOUND_STAGE, 1); assertEquals(0.25 * 1.012, e.start(f, 1, 'a', ShootMode.DIRECT, TimingWindow.NORMAL, 4).markWindowSec, 1e-9)
    }

    @Test fun invalidInputIsRejected() {
        val s = Sim.newStudio(); val f = ready(s); val e = ShootingEngine(s); val sess = e.start(f, 1, 'a', ShootMode.DIRECT, TimingWindow.NORMAL, 1)
        assertThrows<RuleViolation> { e.score(f, sess, TakeInput(listOf(CameraCut(0.0, "DRONE")), emptyList(), 0.0)) }
        assertThrows<RuleViolation> { e.score(f, sess, TakeInput(listOf(CameraCut(-1.0, "WIDE")), emptyList(), 0.0)) }
        assertThrows<RuleViolation> { e.score(f, sess, TakeInput(emptyList(), listOf(MarkHit("zz", 0.0)), 0.0)) }
        assertThrows<RuleViolation> { e.score(f, sess, TakeInput(emptyList(), listOf(MarkHit("m1", 0.0), MarkHit("m1", 0.1)), 0.0)) }
        assertThrows<RuleViolation> { e.score(f, sess, TakeInput(emptyList(), emptyList(), 99.0)) }
        assertThrows<RuleViolation> { e.start(f, 1, 'b', ShootMode.DIRECT, TimingWindow.NORMAL, 9) }                                   // b before a
        assertThrows<RuleViolation> { e.start(f, 6, 'a', ShootMode.DIRECT, TimingWindow.NORMAL, 9) }
    }

    @Test fun deterministicPerSessionAndLuckDiffersPerAttempt() {
        val s = Sim.newStudio(); val f = ready(s); val e = ShootingEngine(s)
        val a = e.start(f, 2, 'a', ShootMode.DIRECT, TimingWindow.NORMAL, 1); val again = e.start(f, 2, 'a', ShootMode.DIRECT, TimingWindow.NORMAL, 2)
        assertEquals(e.score(f, a, best(a.scene)), e.score(f, again, best(again.scene)))                                               // same inputs, same result
        s.recordScoredTake("m1", 2, 'a', 6.0, emptyMap(), 1); val b = e.start(f, 2, 'b', ShootMode.DIRECT, TimingWindow.NORMAL, 3)
        assertNotEquals(e.score(f, a, best(a.scene)).breakdown.getValue("luck"), e.score(f, b, best(b.scene)).breakdown.getValue("luck"))   // a reshoot is a fresh roll
        assertTrue(b.cost > a.cost)
    }

    @Test fun autoDirectAveragesBetweenClassicFirstTakesAndReshootsAfterPolish() {
        val rates = ArrayList<Double>()
        for (seed in 1L..300L) { val s = Sim.newStudio(); val f = ready(s, seed = seed); val e = ShootingEngine(s)
            val bests = (1..5).map { st -> e.auto(f, st, 'a').rating }; rates += s.economy.rateAvg(bests) }
        val mean = rates.average()                                                                                                       // + ~0.05 polish ≈ the documented 3.15
        assertTrue(mean in 2.8..3.3, "auto-direct mean rateavg $mean")
    }

    @Test fun betterCastAndProvenChemistryRaiseCrewFit() {
        val s = Sim.newStudio(); s.xp = 1500; val cheap = ready(s, "cheap"); val e = ShootingEngine(s)
        val stars = Role.values().map { r -> CastCredit(r, content.crew.filter { it.role == r.name }.maxByOrNull { it.baseRating * 1e9 + it.baseRate }!!.id, true) }
        s.ledger.post(LedgerEntry("grant", 1, TxType.REWARD, 9_000_000_000)); s.createFilm("stars", "T", "ACTION", 5_000_000_000, 3, 1); s.signContract("stars", stars, 1)
        for (st in 1..5) assertTrue(e.crewFit(s.films.getValue("stars"), st) >= e.crewFit(cheap, st) - 0.05, "stage $st")                // rarely worse, usually better
        assertTrue((1..5).sumOf { e.crewFit(s.films.getValue("stars"), it) } > (1..5).sumOf { e.crewFit(cheap, it) })
        // chemistry: a hit together raises the lead pair's chemistry for the next film
        val before = e.chemistry(cheap)
        val s2 = Sim.newStudio(); s2.xp = 1500; val first = Sim.produce(s2, "hit", 1, ratings = listOf(9.5, 9.5, 9.5, 9.5, 9.5)); s2.tick(5000)
        assertEquals("OUT", s2.films.getValue("hit").state.name); assertTrue(first.verdict in setOf("HIT", "SUPER HIT", "BLOCKBUSTER", "INDUSTRY HIT"), first.verdict)
        s2.createFilm("next", "T", "ACTION", 40_000_000L + first.castCost, 8, 6000); s2.signContract("next", first.credits.map { CastCredit(it.role, it.crewId, true) }, 6000)   // after the 30-day cool-down
        val next = s2.films.getValue("next")
        assertTrue(ShootingEngine(s2).chemistry(next) > before, "chemistry ${ShootingEngine(s2).chemistry(next)} vs $before")
    }

    @Test fun storyScoreUsesCardFitContinuityAndGenre() {
        val s = Sim.newStudio(); val f = ready(s); val e = ShootingEngine(s)
        f.stageCards.putAll(mapOf(1 to "EMOTION", 2 to "ROMANCE", 3 to "TWIST", 4 to "REVENGE", 5 to "SACRIFICE"))                       // a documented good flow
        val good = (1..5).sumOf { e.storyScore(f, it) }
        f.stageCards.putAll(mapOf(1 to "VICTORY", 2 to "SACRIFICE", 3 to "COMEDY", 4 to "ROMANCE", 5 to "COMEDY"))                       // poor beat fit and no continuity
        assertTrue(good > (1..5).sumOf { e.storyScore(f, it) } + 0.5)
    }

    @Test fun storyboardRulesAndSnapshot() {
        val s = Sim.newStudio(); ready(s)
        assertThrows<RuleViolation> { s.setStoryboard("m1", listOf("ACTION"), emptyMap(), 1) }                                         // needs five
        assertThrows<RuleViolation> { s.setStoryboard("m1", List(5) { "NOPE" }, emptyMap(), 1) }
        assertThrows<RuleViolation> { s.setStoryboard("m1", List(5) { "ACTION" }, mapOf(1 to "action_unknown"), 1) }
        val locked = content.environments.first { it.unlockLevel > 1 }
        assertThrows<RuleViolation> { s.setStoryboard("m1", List(5) { "ACTION" }, mapOf(1 to locked.id), 1) }                          // level gate
        val ok = content.environments.first { it.unlockLevel == 1 }
        s.setStoryboard("m1", listOf("EMOTION", "ROMANCE", "TWIST", "REVENGE", "SACRIFICE"), mapOf(2 to ok.id), 1)
        s.recordScoredTake("m1", 1, 'a', 7.5, mapOf("timing" to 0.8), 1)
        assertThrows<RuleViolation> { s.setStoryboard("m1", List(5) { "ACTION" }, emptyMap(), 1) }                                    // locked once shooting started
        val t = Snapshot.import(content, Snapshot.export(s)); val f = t.films.getValue("m1")
        assertEquals(mapOf(1 to "EMOTION", 2 to "ROMANCE", 3 to "TWIST", 4 to "REVENGE", 5 to "SACRIFICE"), f.stageCards); assertEquals(mapOf(2 to ok.id), f.stageEnv)
        assertEquals(mapOf("timing" to 0.8), f.takeBreakdown["1:a"]); assertEquals(Snapshot.export(s), Snapshot.export(t))
    }
}
