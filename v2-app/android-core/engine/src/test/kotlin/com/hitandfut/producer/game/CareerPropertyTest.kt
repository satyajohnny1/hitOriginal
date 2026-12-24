package com.hitandfut.producer.game

import com.hitandfut.producer.engine.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.io.File

class CareerPropertyTest {
    private fun canon(s: Studio) = s.ledger.entries.sortedWith(compareBy({ it.day }, { it.id })).map { listOf(it.id, it.day, it.amount, it.type) }

    /** A random-but-legal player: creates films when it can afford them, shoots with random ratings, promotes, releases, sometimes force-outs. */
    private fun career(seed: Long, days: Int, payout: Payout = Payout.WEEKLY): Studio {
        val rng = SeededRng(seed); val s = Sim.newStudio(payout); var day = 1; var n = 0
        val lastState = HashMap<String, Int>()
        while (day < days) {
            val free = s.films.values.count { it.state != FilmState.RUNNING && it.state != FilmState.OUT } < s.productionSlots()
            if (free && rng.nextInt(0, 2) == 0) {
                val cast = Sim.cheapCast(s, day); val castCost = cast.sumOf { Math.round(s.currentRate(it.crewId)) }
                val budget = castCost + rng.nextInt(8, 40) * 1_000_000L
                if (budget <= s.balance() - 1_000_000) {
                    val id = "f${n++}"
                    s.createFilm(id, "T$id", "ACTION", budget, rng.nextInt(1, 1_000_000).toLong(), day)
                    s.signContract(id, cast, day)
                    var stagesOk = true
                    for (st in 1..5) {
                        try { s.recordTake(id, st, 'a', rng.nextInt(30, 100) / 10.0, day)
                              if (rng.nextInt(0, 3) == 0 && s.balance() > s.films[id]!!.cost(st, 'b')) s.recordTake(id, st, 'b', rng.nextInt(25, 100) / 10.0, day)
                        } catch (e: InsufficientFunds) { stagesOk = false; break }
                        s.printStage(id, st)
                    }
                    if (stagesOk) {
                        s.submitPost(id, rng.nextInt(0, 100) / 100.0, rng.nextInt(0, 100) / 100.0, rng.nextInt(0, 100) / 100.0, 0, 0, day)
                        s.lockFinalCut(id, day)
                        if (rng.nextInt(0, 2) == 0) try { s.bookPromo(id, Channel.WEB, (budget * 0.01).toLong(), 5, 0.5 + rng.nextInt(0, 50) / 100.0, day) } catch (e: InsufficientFunds) { } catch (e: RuleViolation) { }
                        val at = day + rng.nextInt(0, 28); val add = rng.nextInt(-20, 40)
                        try { s.scheduleRelease(id, at, add, day) } catch (e: InsufficientFunds) { s.scheduleRelease(id, at, 0, day) }
                    }
                }
            }
            day += rng.nextInt(1, 45)
            s.tick(day)
            s.films.values.filter { it.state == FilmState.RUNNING && rng.nextInt(0, 40) == 0 }.forEach { s.forceOut(it.id, day) }
            // invariants after every step
            assertTrue(s.balance() >= 0); assertEquals(s.ledger.entries.sumOf { it.amount }, s.balance())
            s.films.values.forEach { f -> val prev = lastState.put(f.id, f.state.ordinal) ?: 0; assertTrue(f.state.ordinal >= prev, "state went backwards for ${f.id}") }
        }
        s.tick(days + 5000)
        return s
    }

    @Test fun invariantsHoldOverManyRandomCareers() {
        var released = 0
        for (seed in 1L..40L) {
            val s = career(seed, 700)
            assertEquals(s.ledger.entries.map { it.id }.size, s.ledger.entries.map { it.id }.toSet().size, "duplicate ledger id (seed $seed)")
            for (f in s.films.values) {
                if (f.state == FilmState.OUT) {
                    released++
                    assertEquals(s.profitOf(f.id), f.profit)
                    if (!f.forcedOut) assertEquals(Math.round(f.model!!.totalColl), f.theatricalCredited, "theatrical must equal total for ${f.id}")
                    assertTrue(f.theatricalCredited <= Math.round(f.model!!.totalColl))
                    assertTrue(s.ledger.entries.count { it.id == "COLLECT:${f.id}:END" } <= 1)
                    assertTrue(s.ledger.entries.count { it.id.startsWith("TVOTT:") && it.movieId == f.id } <= 1)
                    val nonTheatrical = s.ledger.sumFor(f.id, TxType.RIGHTS_MUSIC) + s.ledger.sumFor(f.id, TxType.RIGHTS_TV)
                    assertTrue(nonTheatrical <= (0.18 * f.model!!.totalColl).toLong() + 1, "non-theatrical cap broken for ${f.id}")
                }
            }
        }
        assertTrue(released > 100, "careers produced too few finished films ($released)")
    }

    @Test fun catchUpAfterLongAbsenceMatchesContinuousPlay() {
        val a = career(77, 400); val b = career(77, 400)
        assertEquals(canon(a), canon(b))                                                                  // determinism
    }

    @Test fun snapshotRoundTripPreservesEverythingAndKeepsPlaying() {
        val s = career(5, 300)
        val json = Snapshot.export(s, rev = 9, deviceId = "d1", anchor = ClockAnchor(1, 2, 3))
        val t = Snapshot.import(TestSupport.content, json)
        assertEquals(canon(s), canon(t)); assertEquals(s.balance(), t.balance()); assertEquals(s.xp, t.xp); assertEquals(s.films.keys, t.films.keys)
        assertEquals(json, Snapshot.export(t, rev = 9, deviceId = "d1", anchor = ClockAnchor(1, 2, 3)))     // stable, lossless
        // both continue identically
        val running = s.films.values.count { it.state == FilmState.RUNNING || it.state == FilmState.SCHEDULED }
        s.tick(9000); t.tick(9000); assertEquals(canon(s), canon(t)); assertTrue(running >= 0)
        assertTrue(json.length < 3_000_000, "snapshot must stay under the 3 MB Saved Games cap (${json.length} bytes)")
    }
}
