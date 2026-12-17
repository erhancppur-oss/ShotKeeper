package com.maximasoft.shotkeeper.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ShotDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(shots: List<ShotEntity>)

    @Query("SELECT * FROM shots WHERE media_id = :id")
    suspend fun get(id: Long): ShotEntity?

    @Query("SELECT * FROM shots WHERE media_id IN (:ids)")
    suspend fun getMany(ids: List<Long>): List<ShotEntity>

    @Query("SELECT media_id FROM shots")
    suspend fun allIds(): List<Long>

    @Query("DELETE FROM shots WHERE media_id IN (:ids)")
    suspend fun deleteIds(ids: List<Long>)

    // ---- Library ----

    @Query("SELECT * FROM shots WHERE status != 'DELETE' ORDER BY date_taken DESC")
    fun observeAll(): Flow<List<ShotEntity>>

    @Query("SELECT * FROM shots WHERE status != 'DELETE' AND category = :category ORDER BY date_taken DESC")
    fun observeCategory(category: String): Flow<List<ShotEntity>>

    /** [match] is an FTS4 MATCH expression built by TextNorm.ftsQuery, e.g. "kargo* takip*". */
    @Query(
        """SELECT shots.* FROM shots JOIN shots_fts ON shots.media_id = shots_fts.rowid
           WHERE shots_fts MATCH :match AND shots.status != 'DELETE'
           ORDER BY shots.date_taken DESC LIMIT 500""",
    )
    fun search(match: String): Flow<List<ShotEntity>>

    @Query("SELECT category, COUNT(*) AS count FROM shots WHERE status != 'DELETE' GROUP BY category")
    fun categoryCounts(): Flow<List<CategoryCount>>

    // ---- Swipe cleanup: oldest undecided first ----

    @Query("SELECT * FROM shots WHERE status = 'NEW' ORDER BY date_taken ASC LIMIT 30")
    fun cleanupQueue(): Flow<List<ShotEntity>>

    @Query("SELECT COUNT(*) FROM shots WHERE status = 'NEW'")
    fun cleanupCount(): Flow<Int>

    // ---- Delete basket = marked + expired ----

    @Query(
        """SELECT * FROM shots WHERE status = 'DELETE' OR (status = 'TIMED' AND expire_at <= :now)
           ORDER BY date_taken ASC""",
    )
    fun bin(now: Long): Flow<List<ShotEntity>>

    @Query("SELECT COUNT(*) FROM shots WHERE status = 'DELETE' OR (status = 'TIMED' AND expire_at <= :now)")
    fun binCount(now: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM shots WHERE status = 'DELETE' OR (status = 'TIMED' AND expire_at <= :now)")
    suspend fun binCountNow(now: Long): Int

    @Query("SELECT COUNT(*) FROM shots WHERE status = 'TIMED' AND expire_at > :from AND expire_at <= :to")
    suspend fun countExpiredBetween(from: Long, to: Long): Int

    // ---- OCR ----

    @Query("SELECT * FROM shots WHERE ocr_state = 0 ORDER BY date_taken DESC LIMIT :limit")
    suspend fun pendingOcr(limit: Int): List<ShotEntity>

    @Query("SELECT COUNT(*) FROM shots WHERE ocr_state = 0")
    fun pendingOcrCount(): Flow<Int>

    @Query(
        """UPDATE shots SET ocr_text = :text, search_text = :search, category = :category,
           ocr_state = :state, ocr_attempts = :attempts, updated_at = :now WHERE media_id = :id""",
    )
    suspend fun updateOcr(id: Long, text: String?, search: String, category: String, state: Int, attempts: Int, now: Long)

    @Query("UPDATE shots SET ocr_state = 0, ocr_attempts = 0 WHERE ocr_state = 2")
    suspend fun resetFailedOcr()

    // ---- Decisions ----

    @Query("UPDATE shots SET status = :status, expire_at = :expireAt, updated_at = :now WHERE media_id IN (:ids)")
    suspend fun setStatus(ids: List<Long>, status: String, expireAt: Long?, now: Long)
}
