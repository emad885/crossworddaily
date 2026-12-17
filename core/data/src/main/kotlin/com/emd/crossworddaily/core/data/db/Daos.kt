package com.emd.crossworddaily.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

private const val SUMMARY_SELECT = """
    SELECT p.id, p.title, p.date, p.difficulty, p.category,
           (pr.puzzleId IS NOT NULL) AS started, pr.completedAt, pr.elapsedMillis
    FROM puzzles p LEFT JOIN progress pr ON pr.puzzleId = p.id
"""

@Dao
interface PuzzleDao {
    // @Upsert updates existing rows in place. (REPLACE would delete and re-insert them.)
    @Upsert
    suspend fun upsert(puzzles: List<PuzzleEntity>)

    @Query("SELECT * FROM puzzles WHERE id = :id")
    suspend fun get(id: String): PuzzleEntity?

    @Query("$SUMMARY_SELECT ORDER BY p.date DESC, p.id")
    fun observeSummaries(): Flow<List<PuzzleSummaryRow>>

    @Query("$SUMMARY_SELECT WHERE p.date = :date ORDER BY p.id")
    fun observeSummariesForDate(date: String): Flow<List<PuzzleSummaryRow>>

    /** The most recent date that has daily puzzles, on or before [date]. */
    @Query("SELECT MAX(date) FROM puzzles WHERE date IS NOT NULL AND date <= :date")
    fun observeLatestDateOnOrBefore(date: String): Flow<String?>
}

@Dao
interface ProgressDao {
    @Upsert
    suspend fun upsert(progress: ProgressEntity)

    @Query("SELECT * FROM progress WHERE puzzleId = :puzzleId")
    suspend fun get(puzzleId: String): ProgressEntity?

    @Query("SELECT * FROM progress WHERE puzzleId = :puzzleId")
    fun observe(puzzleId: String): Flow<ProgressEntity?>

    @Query("DELETE FROM progress WHERE puzzleId = :puzzleId")
    suspend fun delete(puzzleId: String)
}
