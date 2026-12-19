package com.emd.crossworddaily.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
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

    @Query("$SUMMARY_SELECT WHERE p.source != 'practice' ORDER BY p.date DESC, p.id")
    fun observeSummaries(): Flow<List<PuzzleSummaryRow>>

    @Query("$SUMMARY_SELECT WHERE p.date = :date ORDER BY p.id")
    fun observeSummariesForDate(date: String): Flow<List<PuzzleSummaryRow>>

    /** Daily puzzles dated on or before [date] (never future ones), newest first. */
    @Query("$SUMMARY_SELECT WHERE p.date IS NOT NULL AND p.date <= :date ORDER BY p.date DESC, p.id")
    fun observeDailyUpTo(date: String): Flow<List<PuzzleSummaryRow>>

    @Query("$SUMMARY_SELECT WHERE p.category = :category ORDER BY p.id")
    fun observeCategory(category: String): Flow<List<PuzzleSummaryRow>>

    /** Each category with how many puzzles it has and how many are solved. */
    @Query(
        """
        SELECT p.category AS category, COUNT(*) AS total,
               SUM(CASE WHEN pr.completedAt IS NOT NULL THEN 1 ELSE 0 END) AS solved
        FROM puzzles p LEFT JOIN progress pr ON pr.puzzleId = p.id
        WHERE p.category IS NOT NULL
        GROUP BY p.category ORDER BY p.category
        """,
    )
    fun observeCategoryCounts(): Flow<List<CategoryCountRow>>

    /** Every solved puzzle, for statistics. Practice puzzles don't count (see observePractice). */
    @Query(
        """
        SELECT p.id, p.date, p.difficulty, p.category, pr.completedAt, pr.elapsedMillis, pr.hintsUsed
        FROM progress pr JOIN puzzles p ON p.id = pr.puzzleId
        WHERE pr.completedAt IS NOT NULL AND p.source != 'practice'
        """,
    )
    fun observeSolves(): Flow<List<SolveRow>>

    /** Practice puzzles (built on the phone), newest first. */
    @Query("$SUMMARY_SELECT WHERE p.source = 'practice' ORDER BY p.id DESC")
    fun observePractice(): Flow<List<PuzzleSummaryRow>>

    /** Removes unfinished practice puzzles of [difficulty] and their progress (solved ones are kept). */
    @Transaction
    suspend fun deleteUnfinishedPractice(difficulty: String) {
        deleteUnfinishedPracticeProgress(difficulty)
        deleteUnfinishedPracticePuzzles(difficulty)
    }

    @Query(
        """
        DELETE FROM progress WHERE completedAt IS NULL AND puzzleId IN
            (SELECT id FROM puzzles WHERE source = 'practice' AND difficulty = :difficulty)
        """,
    )
    suspend fun deleteUnfinishedPracticeProgress(difficulty: String)

    @Query(
        """
        DELETE FROM puzzles WHERE source = 'practice' AND difficulty = :difficulty
            AND id NOT IN (SELECT puzzleId FROM progress WHERE completedAt IS NOT NULL)
        """,
    )
    suspend fun deleteUnfinishedPracticePuzzles(difficulty: String)

    /** Removes every puzzle in [category] and its progress: used for packs the app has dropped. */
    @Transaction
    suspend fun deleteCategory(category: String) {
        deleteCategoryProgress(category)
        deleteCategoryPuzzles(category)
    }

    @Query("DELETE FROM progress WHERE puzzleId IN (SELECT id FROM puzzles WHERE category = :category)")
    suspend fun deleteCategoryProgress(category: String)

    @Query("DELETE FROM puzzles WHERE category = :category")
    suspend fun deleteCategoryPuzzles(category: String)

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
