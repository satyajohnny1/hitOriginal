package com.hitandfut.producer.data

import androidx.room.*

/** Append-only money log; `id` is the idempotency key (design §20.1). */
@Entity(tableName = "ledger", indices = [Index("movieId"), Index("day"), Index("type")])
data class LedgerEntity(@PrimaryKey val id: String, val day: Int, val type: String, val amount: Long, val movieId: String?)

/** Query columns + lossless payload (Snapshot.filmJson). */
@Entity(tableName = "film", indices = [Index("state"), Index("verdict")])
data class FilmEntity(
    @PrimaryKey val id: String, val title: String, val genre: String, val state: String, val verdict: String?, val budget: Long, val spend: Long,
    val finalRate: Double, val releasedDay: Int, val outDay: Int, val profit: Long, val theatricalCredited: Long, val centresFinal: Int, val payload: String,
)

@Entity(tableName = "crew_state")
data class CrewStateEntity(@PrimaryKey val crewId: String, val rate: Double, val rating: Double, val films: Int, val plTotal: Long, val bookedUntilDay: Int)

/** Singleton row (id = 0): xp, upgrades, payout mode, clock anchor, save revision. */
@Entity(tableName = "studio")
data class StudioEntity(@PrimaryKey val id: Int = 0, val xp: Int, val payout: String, val upgradesJson: String, val clockWall: Long, val clockElapsed: Long, val clockTrusted: Long, val saveRev: Int, val schema: Int)

@Entity(tableName = "event", indices = [Index("day")])
data class EventEntity(@PrimaryKey(autoGenerate = true) val rowId: Long = 0, val day: Int, val type: String, val filmId: String?, val text: String)
