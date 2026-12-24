package com.hitandfut.producer.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class VerdictCount(val verdict: String, val n: Int)
data class DayAmount(val day: Int, val amount: Long)
data class TypeAmount(val type: String, val amount: Long)

@Dao interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(rows: List<LedgerEntity>)         // IGNORE = idempotent by id
    @Query("SELECT COALESCE(SUM(amount),0) FROM ledger") fun balance(): Flow<Long>
    @Query("SELECT * FROM ledger ORDER BY day DESC, id LIMIT :limit OFFSET :offset") suspend fun page(limit: Int, offset: Int): List<LedgerEntity>
    @Query("SELECT day, SUM(amount) AS amount FROM ledger GROUP BY day ORDER BY day") suspend fun dailyNet(): List<DayAmount>            // N09 balance chart (cumulative done in code)
    @Query("SELECT type, SUM(amount) AS amount FROM ledger WHERE movieId = :movieId GROUP BY type") suspend fun byType(movieId: String): List<TypeAmount>   // N04 cost breakdown
    @Query("SELECT type, SUM(amount) AS amount FROM ledger WHERE amount > 0 GROUP BY type") suspend fun incomeByStream(): List<TypeAmount>             // N09 income streams
}

@Dao interface FilmDao {
    @Upsert suspend fun upsert(f: FilmEntity)
    @Query("SELECT * FROM film WHERE id = :id") suspend fun get(id: String): FilmEntity?
    @Query("SELECT * FROM film WHERE state = :state") fun byState(state: String): Flow<List<FilmEntity>>
    @Query("SELECT verdict, COUNT(*) AS n FROM film WHERE state = 'OUT' GROUP BY verdict") suspend fun verdictDistribution(): List<VerdictCount>      // N08
    @Query("SELECT COUNT(*) * 1.0 / NULLIF((SELECT COUNT(*) FROM film WHERE state = 'OUT'),0) FROM film WHERE state = 'OUT' AND finalRate > 3") suspend fun hitRatio(): Double?
    @Query("SELECT * FROM film WHERE state = 'OUT' ORDER BY outDay") suspend fun finished(): List<FilmEntity>                                          // N08 profit per film
}

@Dao interface StudioDao {
    @Upsert suspend fun upsertStudio(s: StudioEntity)
    @Query("SELECT * FROM studio WHERE id = 0") suspend fun studio(): StudioEntity?
    @Upsert suspend fun upsertCrew(rows: List<CrewStateEntity>)
    @Query("SELECT * FROM crew_state") suspend fun crew(): List<CrewStateEntity>
    @Insert suspend fun addEvents(rows: List<EventEntity>)
    @Query("SELECT * FROM event ORDER BY day DESC, rowId DESC LIMIT :limit") suspend fun events(limit: Int): List<EventEntity>
}

@Database(entities = [LedgerEntity::class, FilmEntity::class, CrewStateEntity::class, StudioEntity::class, EventEntity::class], version = 1, exportSchema = true)
abstract class GameDatabase : RoomDatabase() { abstract fun ledger(): LedgerDao; abstract fun films(): FilmDao; abstract fun studio(): StudioDao }
