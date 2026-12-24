package com.hitandfut.producer.hubmodel

import com.hitandfut.producer.engine.GameContent
import com.hitandfut.producer.game.*

/** A realistic mid-game studio used by tests and by the standalone Data Hub demo app (films in every state, history, rewards). */
object DemoStudio {
    data class Demo(val studio: Studio, val day: Int, val awaySinceDay: Int)

    private fun cheapCast(s: Studio, day: Int) = Role.values().map { role ->
        val m = s.content.crew.filter { it.role == role.name && s.crewRuntime(it.id).bookedUntilDay <= day }.minByOrNull { s.currentRate(it.id) }!!
        CastCredit(role, m.id, true)
    }

    private fun make(s: Studio, id: String, title: String, genre: String, day: Int, ratings: List<Double>, upTo: FilmState, budget: Long = 40_000_000, release: Int = 0, promo: Boolean = false, seed: Long = 7): Film {
        s.createFilm(id, title, genre, budget, seed, day); s.signContract(id, cheapCast(s, day), day)
        val stages = when (upTo) { FilmState.READY -> 0; FilmState.SHOOTING -> 3; else -> 5 }
        for (st in 1..stages) { s.recordTake(id, st, 'a', ratings[st - 1], day); if (!(upTo == FilmState.SHOOTING && st == 3)) s.printStage(id, st) }
        if (upTo.ordinal >= FilmState.POST.ordinal && stages == 5) { s.submitPost(id, 0.7, 0.6, 0.5, 100_000, 200_000, day)
            if (upTo.ordinal >= FilmState.LOCKED.ordinal) s.lockFinalCut(id, day) }
        if (promo && upTo.ordinal >= FilmState.LOCKED.ordinal) s.bookPromo(id, Channel.WEB, (budget * 0.01).toLong(), 5, 0.9, day)
        if (upTo.ordinal >= FilmState.SCHEDULED.ordinal) s.scheduleRelease(id, day + release, 0, day)
        return s.films.getValue(id)
    }

    fun build(content: GameContent): Demo {
        val s = Studio(content).also { it.start(1) }
        s.ledger.post(LedgerEntry("DEMO:grant", 1, TxType.REWARD, 400_000_000))                 // demo wallet so several films can run in parallel
        s.xp = 1000; s.profile = StudioProfile("Sri Krishna", "Sri Vigneswara Arts", 1, 0, 1)
        make(s, "raja-nila", "Raja Nila", "DRAMA", 1, listOf(9.5, 9.0, 9.5, 9.0, 9.5), FilmState.SCHEDULED, 60_000_000, release = 8, promo = true, seed = 11)
        make(s, "prema-katha", "Prema Katha", "ROMANCE", 1, listOf(3.0, 4.0, 3.5, 4.5, 3.0), FilmState.SCHEDULED, 30_000_000, release = 10, seed = 12)
        s.tick(12)                                                                                  // both released, slots free again
        make(s, "pallavi", "Pallavi", "FAMILY", 12, listOf(6.5, 6.0, 6.5, 6.0, 6.5), FilmState.SCHEDULED, 30_000_000, release = 8, seed = 13)
        make(s, "veera-simha", "Veera Simha", "ACTION", 12, listOf(8.5, 8.0, 8.5, 8.0, 8.5), FilmState.SCHEDULED, 40_000_000, release = 10, promo = true, seed = 14)
        s.tick(150)                                                                                 // long absence: settlements, run ends, XP
        s.claimDaily(150); s.claimShare(150)
        val d = 150
        s.xp = maxOf(s.xp, 1500)                                                                    // level 6 = three production slots
        make(s, "nela-raju", "Nela Raju", "ACTION", d, listOf(7.8, 6.9, 8.2, 7.1, 7.6), FilmState.SCHEDULED, 40_000_000, release = 20, promo = true, seed = 15)
        make(s, "maha-yodha", "Maha Yodha", "HISTORICAL", d, listOf(7.0, 7.5, 6.5), FilmState.SHOOTING, 40_000_000, seed = 16)
        make(s, "kotha-bangaru", "Kotha Bangaru", "COMEDY", d, listOf(7.0, 7.0, 7.0, 7.0, 7.0), FilmState.POST, 40_000_000, seed = 17)
        s.tick(d + 2)
        return Demo(s, d + 2, 120)
    }
}
