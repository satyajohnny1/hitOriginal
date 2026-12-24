package com.hitandfut.producer.data

import androidx.room.withTransaction
import com.hitandfut.producer.engine.GameContent
import com.hitandfut.producer.game.*

/** Persists a [Studio] (domain, tested) into Room and back. One transaction per save; ledger rows are insert-if-absent. */
class GameRepository(private val db: GameDatabase, private val content: GameContent) {
    suspend fun save(s: Studio, anchor: ClockAnchor, rev: Int) = db.withTransaction {
        db.ledger().insertAll(s.ledger.entries.map { LedgerEntity(it.id, it.day, it.type.name, it.amount, it.movieId) })
        s.films.values.forEach { f ->
            db.films().upsert(FilmEntity(f.id, f.title, f.genre, f.state.name, f.verdict, f.budget, f.spend, f.finalRate, f.releasedDay, f.outDay, f.profit, f.theatricalCredited, f.centresFinal, Snapshot.filmJson(f)))
        }
        db.studio().upsertCrew(s.crew.map { (id, c) -> CrewStateEntity(id, c.rate, c.rating, c.films, c.plTotal, c.bookedUntilDay) })
        db.studio().upsertStudio(StudioEntity(0, s.xp, s.payout.name, s.upgrades.entries.joinToString(",") { "${it.key.name}=${it.value}" }, anchor.lastWallMs, anchor.lastElapsedMs, anchor.lastTrustedMs, rev, Snapshot.SCHEMA))
    }
    // load(): rebuild the full snapshot JSON from rows (or keep the last exported snapshot as a single-row cache) and call Snapshot.import(content, json).
}
