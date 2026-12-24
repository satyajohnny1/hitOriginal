package com.hitandfut.producer.game

import com.hitandfut.producer.engine.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

object Sim {
    val content get() = TestSupport.content

    /** cheapest currently available person per role */
    fun cheapCast(s: Studio, day: Int): List<CastCredit> = Role.values().map { role ->
        val m = s.content.crew.filter { it.role == role.name && s.crewRuntime(it.id).bookedUntilDay <= day }.minByOrNull { s.currentRate(it.id) }!!
        CastCredit(role, m.id, true)
    }

    fun newStudio(payout: Payout = Payout.WEEKLY, parity: ParityConfig = ParityConfig.LEGACY) = Studio(content, parity, payout).also { it.start(1) }

    /** Plays one film end to end; returns it right after scheduling (state SCHEDULED). */
    fun produce(s: Studio, id: String, day: Int, budget: Long = 40_000_000, seed: Long = 7, ratings: List<Double> = listOf(8.0, 7.5, 8.5, 7.0, 8.0),
                releaseIn: Int = 10, promo: Boolean = false, add: Int = 0): Film {
        s.createFilm(id, "Film $id", "ACTION", budget, seed, day)
        s.signContract(id, cheapCast(s, day), day)
        for (st in 1..5) { s.recordTake(id, st, 'a', ratings[st - 1], day); s.printStage(id, st) }
        s.submitPost(id, 0.7, 0.6, 0.5, 100_000, 200_000, day)
        s.lockFinalCut(id, day)
        if (promo) s.bookPromo(id, Channel.WEB, (budget * 0.01).toLong(), 5, 0.9, day)
        return s.scheduleRelease(id, day + releaseIn, add, day)
    }
}

class StudioTest {
    @Test fun startingFundIsFiveCrore() { assertEquals(50_000_000, Sim.newStudio().balance()) }

    @Test fun fullFilmLifecycleConservesMoneyAndEndsOut() {
        val s = Sim.newStudio(); val f = Sim.produce(s, "m1", 1)
        assertEquals(FilmState.SCHEDULED, f.state)
        s.tick(11); assertEquals(FilmState.RUNNING, f.state)
        s.tick(11 + 10_000)
        assertEquals(FilmState.OUT, f.state)
        assertEquals(s.ledger.entries.sumOf { it.amount }, s.balance())
        assertEquals(s.profitOf("m1"), f.profit)
        assertTrue(s.ledger.entries.map { it.id }.let { it.size == it.toSet().size })
        val credited = s.ledger.sumFor("m1", TxType.COLLECT)
        assertEquals(Math.round(f.model!!.totalColl), credited)                         // legacy total credited exactly once, in pieces
        assertTrue(s.xp > 0)
    }

    @Test fun idempotentUseCasesNeverDoubleCharge() {
        val s = Sim.newStudio(); s.createFilm("a", "T", "DRAMA", 40_000_000, 1, 1)
        val cast = Sim.cheapCast(s, 1)
        s.signContract("a", cast, 1); val bal = s.balance(); s.signContract("a", cast, 1); assertEquals(bal, s.balance())
        s.recordTake("a", 1, 'a', 8.0, 1); val b2 = s.balance(); s.recordTake("a", 1, 'a', 3.0, 1); assertEquals(b2, s.balance()); assertEquals(8.0, s.films["a"]!!.best(1))   // duplicate keeps first result
        for (st in 1..5) { if (st > 1) s.recordTake("a", st, 'a', 7.0, 1); s.printStage("a", st) }
        s.submitPost("a", .5, .5, .5, 0, 0, 1)
        val l1 = s.lockFinalCut("a", 1); val rateAfter = s.crewRuntime(l1.credits[0].crewId).rate; val v = l1.verdict
        val l2 = s.lockFinalCut("a", 2)
        assertSame(l1, l2); assertEquals(rateAfter, s.crewRuntime(l1.credits[0].crewId).rate); assertEquals(v, l2.verdict)           // crew re-priced once
        s.scheduleRelease("a", 5, 0, 1); val e = s.ledger.entries.size; s.scheduleRelease("a", 9, 0, 2); assertEquals(e, s.ledger.entries.size); assertEquals(5, s.films["a"]!!.releaseDay)
    }

    @Test fun guardsRejectInvalidTransitions() {
        val s = Sim.newStudio(); s.createFilm("a", "T", "DRAMA", 40_000_000, 1, 1)
        assertThrows<RuleViolation> { s.recordTake("a", 1, 'a', 5.0, 1) }                       // not signed yet
        s.signContract("a", Sim.cheapCast(s, 1), 1)
        assertThrows<RuleViolation> { s.lockFinalCut("a", 1) }                                   // stages not printed
        assertThrows<RuleViolation> { s.recordTake("a", 1, 'b', 5.0, 1) }                        // b before a
        assertThrows<RuleViolation> { s.forceOut("a", 1) }                                       // not running
        assertThrows<RuleViolation> { s.bookPromo("a", Channel.WEB, 400_000, 5, 0.9, 1) }        // before verdict
        assertThrows<RuleViolation> { s.createFilm("b", "T2", "DRAMA", 1_000_000, 2, 1) }        // level 1 = one production slot
        assertThrows<RuleViolation> { Sim.newStudio().let { st -> st.createFilm("z", "T", "X", 60_000_000, 1, 1) } }   // budget above wallet
    }

    @Test fun castLimitsAndAvailabilityAreEnforced() {
        val s = Sim.newStudio(); s.createFilm("a", "T", "DRAMA", 40_000_000, 1, 1)
        val cast = Sim.cheapCast(s, 1)
        assertThrows<RuleViolation> { s.signContract("a", cast.filter { it.role != Role.EDITOR }, 1) }             // role missing
        val four = s.content.crew.filter { it.role == "ACTOR" }.take(4).map { CastCredit(Role.ACTOR, it.id) }
        assertThrows<RuleViolation> { s.signContract("a", cast.filter { it.role != Role.ACTOR } + four, 1) }       // max 3 actors
        assertThrows<RuleViolation> { s.signContract("a", cast.filter { it.role != Role.DIRECTOR } + s.content.crew.filter { it.role == "DIRECTOR" }.maxByOrNull { it.baseRate }!!.let { CastCredit(Role.DIRECTOR, it.id) }, 1) }   // over budget
    }

    @Test fun offlineCatchUpEqualsDayByDayPlay() {
        fun play(step: Boolean): Studio {
            val s = Sim.newStudio(); Sim.produce(s, "m1", 1, promo = true)
            if (step) for (d in 1..900) s.tick(d) else s.tick(900)
            return s
        }
        val a = play(true); val b = play(false)
        fun canon(x: Studio) = x.ledger.entries.sortedWith(compareBy({ it.day }, { it.id })).map { listOf(it.id, it.day, it.amount, it.type) }   // posting order may differ; the set of entries may not
        assertEquals(canon(a), canon(b))
        assertEquals(a.balance(), b.balance()); assertEquals(a.xp, b.xp); assertEquals(FilmState.OUT, b.films["m1"]!!.state)
    }

    @Test fun weeklyAndAtEndPayoutsCreditTheSameTheatricalTotal() {
        val w = Sim.newStudio(Payout.WEEKLY); Sim.produce(w, "m", 1); w.tick(5000)
        val e = Sim.newStudio(Payout.AT_END); Sim.produce(e, "m", 1); e.tick(5000)
        assertEquals(e.ledger.sumFor("m", TxType.COLLECT), w.ledger.sumFor("m", TxType.COLLECT))
        assertTrue(w.ledger.entries.count { it.type == TxType.COLLECT } >= e.ledger.entries.count { it.type == TxType.COLLECT })
        assertEquals(1, e.ledger.entries.count { it.type == TxType.COLLECT })
    }

    @Test fun weeklySettlementsHappenEverySevenDays() {
        val s = Sim.newStudio(); val f = Sim.produce(s, "m", 1, ratings = listOf(9.5, 9.5, 9.5, 9.5, 9.5))
        s.tick(11); val m = f.model!!
        s.tick(11 + 7 - 1); assertEquals(0, s.ledger.entries.count { it.type == TxType.COLLECT })
        s.tick(11 + 7); assertEquals(1, s.ledger.entries.count { it.type == TxType.COLLECT })
        s.tick(11 + 21); assertEquals(3, s.ledger.entries.count { it.type == TxType.COLLECT && !it.id.endsWith("END") })
        assertTrue(m.maxDays > 21)
    }

    @Test fun musicRightsPaidOnceAfterTwoWeeks() {
        val s = Sim.newStudio(); Sim.produce(s, "m", 1, ratings = listOf(9.0, 9.0, 9.0, 9.0, 9.0)); s.tick(11 + 13)
        assertEquals(0, s.ledger.entries.count { it.type == TxType.RIGHTS_MUSIC }); s.tick(11 + 14); s.tick(11 + 15)
        assertEquals(1, s.ledger.entries.count { it.type == TxType.RIGHTS_MUSIC })
    }

    @Test fun forceOutIsGuardedAndSettlesOnlyThroughToday() {
        val s = Sim.newStudio(); val f = Sim.produce(s, "m", 1, ratings = listOf(9.5, 9.5, 9.5, 9.5, 9.5)); s.tick(11)
        val total = Math.round(f.model!!.totalColl)
        s.forceOut("m", 11 + 30)
        assertEquals(FilmState.OUT, f.state); assertTrue(s.ledger.sumFor("m", TxType.COLLECT) in 1 until total)
        val bal = s.balance(); s.forceOut("m", 11 + 31); s.tick(9999); assertEquals(bal, s.balance())                  // repeated calls never credit again
    }

    @Test fun promotionRaisesCentresAndRespectsRules() {
        val a = Sim.newStudio(); val fa = Sim.produce(a, "m", 1, seed = 3, promo = false); a.tick(11)
        val b = Sim.newStudio(); val fb = Sim.produce(b, "m", 1, seed = 3, promo = true); b.tick(11)
        assertEquals(fa.finalRate, fb.finalRate); assertTrue(fb.buzzAtRelease > 0.0); assertTrue(fb.centresFinal > fa.centresFinal)
        assertThrows<RuleViolation> { Sim.newStudio().let { s -> s.createFilm("q", "T", "D", 40_000_000, 1, 1); s.signContract("q", Sim.cheapCast(s, 1), 1) ; for (st in 1..5) { s.recordTake("q", st, 'a', 7.0, 1); s.printStage("q", st) }; s.submitPost("q", .5, .5, .5, 0, 0, 1); s.lockFinalCut("q", 1); s.bookPromo("q", Channel.TV, 1_000_000, 5, 0.9, 1) } }  // TV needs level 3
        assertThrows<RuleViolation> { Sim.newStudio().let { s -> s.createFilm("q", "T", "D", 40_000_000, 1, 1); s.signContract("q", Sim.cheapCast(s, 1), 1); for (st in 1..5) { s.recordTake("q", st, 'a', 7.0, 1); s.printStage("q", st) }; s.submitPost("q", .5, .5, .5, 0, 0, 1); s.lockFinalCut("q", 1); s.bookPromo("q", Channel.WEB, 5_000_000, 5, 0.9, 1) } }  // too expensive (> 2 %)
    }

    @Test fun postProductionPolishChangesTheFinalRating() {
        fun rate(cut: Double, snd: Double, vfx: Double): Double {
            val s = Sim.newStudio(); s.createFilm("a", "T", "D", 40_000_000, 1, 1); s.signContract("a", Sim.cheapCast(s, 1), 1)
            for (st in 1..5) { s.recordTake("a", st, 'a', 7.0, 1); s.printStage("a", st) }
            s.submitPost("a", cut, snd, vfx, 0, 0, 1); return s.lockFinalCut("a", 1).finalRate
        }
        val lo = rate(0.0, 0.0, 0.0); val hi = rate(1.0, 1.0, 1.0)
        assertEquals(hi - lo, 0.30, 0.011)                                                    // P = −0.10 + 0.30·E spans 0.30 (efficient-shoot bonus applies to both)
    }

    @Test fun levelsUnlockSlotsAndXpAccrues() {
        val s = Sim.newStudio(); assertEquals(1, s.level()); assertEquals(1, s.productionSlots())
        s.xp = 300; assertEquals(3, s.level()); assertEquals(2, s.productionSlots()); s.xp = 1500; assertEquals(6, s.level()); assertEquals(3, s.productionSlots())
        s.xp = 6500; assertEquals(10, s.level()); assertEquals(4, s.productionSlots())
    }

    @Test fun upgradesCostMoreEachLevelAndRespectLevelGate() {
        val s = Sim.newStudio(); assertThrows<RuleViolation> { s.buyUpgrade(Upgrade.SCRIPT_ROOM, 1) }
        s.xp = 600; val b0 = s.balance(); s.buyUpgrade(Upgrade.SCRIPT_ROOM, 1); val c1 = b0 - s.balance(); val b1 = s.balance(); s.buyUpgrade(Upgrade.SCRIPT_ROOM, 1); val c2 = b1 - s.balance()
        assertEquals(600_000, c1); assertEquals(1_080_000, c2)
    }

    @Test fun dailyRewardStreakAndTicketsAreIdempotent() {
        val s = Sim.newStudio(); val b0 = s.balance()
        assertEquals(500_000, s.claimDaily(1)); assertEquals(0, s.claimDaily(700)); assertEquals(b0 + 500_000, s.balance())          // same real day
        assertEquals(1_000_000, s.claimDaily(1441)); assertEquals(1_500_000, s.claimDaily(2881)); assertEquals(3, s.streak); assertEquals(3, s.tickets)
        assertEquals(500_000, s.claimDaily(2881 + 3 * 1440)); assertEquals(1, s.streak)                                              // missed days reset the streak
        assertEquals(3, s.tickets)                                                                                                  // capped
        assertEquals(1, s.ledger.entries.count { it.id == "REWARD:daily:0" })
    }

    @Test fun shareBonusHasACooldown() {
        val s = Sim.newStudio(); assertEquals(1_000_000, s.claimShare(10)); assertThrows<RuleViolation> { s.claimShare(11) }; assertEquals(1_000_000, s.claimShare(13))
    }

    @Test fun rewardsAndProfileSurviveSnapshot() {
        val s = Sim.newStudio(); s.claimDaily(1); s.claimShare(5); s.profile = StudioProfile("Sri Krishna", "Sri Vigneswara Arts", 2, 1, 3)
        val t = Snapshot.import(content = TestSupport.content, json = Snapshot.export(s))
        assertEquals(s.profile, t.profile); assertEquals(s.streak, t.streak); assertEquals(s.tickets, t.tickets); assertEquals(s.lastShareDay, t.lastShareDay); assertEquals(s.balance(), t.balance())
        assertEquals(Snapshot.export(s), Snapshot.export(t))
    }
}
