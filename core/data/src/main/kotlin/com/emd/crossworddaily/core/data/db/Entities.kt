package com.emd.crossworddaily.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A puzzle available on this device. The full puzzle is kept as its original JSON
 * ([json]) and parsed when opened; the other columns exist so lists can be queried
 * without parsing every puzzle.
 */
@Entity(
    tableName = "puzzles",
    indices = [Index("date"), Index("category")],
)
data class PuzzleEntity(
    @PrimaryKey val id: String,
    val title: String,
    /** ISO date "YYYY-MM-DD" for daily puzzles (sorts correctly as text), else null. */
    val date: String?,
    /** Difficulty enum name, e.g. "EASY". */
    val difficulty: String,
    val category: String?,
    val json: String,
    /**
     * Where it came from: "bundled" (shipped in the app), "remote" (the feed) or "practice"
     * (built on the phone; kept out of stats and lists).
     */
    val source: String,
)

/**
 * The player's saved state for one puzzle. One row per puzzle started.
 *
 * There is deliberately no foreign key to [PuzzleEntity]: puzzles are re-imported when the
 * app's bundled content changes, and progress must never be lost because of that.
 *
 * Grids are stored as text with one character per square, row by row (see GridCodec).
 */
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val puzzleId: String,
    /** Letters entered: 'A'–'Z', '.' for empty, '#' for black squares. */
    val entries: String,
    /** Squares revealed by hints: '1' revealed, '0' not. */
    val revealed: String,
    val cursorRow: Int,
    val cursorCol: Int,
    /** "ACROSS" or "DOWN". */
    val direction: String,
    val elapsedMillis: Long,
    val hintsUsed: Int,
    val startedAt: Long,
    val updatedAt: Long,
    /** When the puzzle was first solved (epoch millis), or null if not yet solved. */
    val completedAt: Long?,
)

/** One row of the puzzle list: a puzzle joined with its progress, if any. */
data class PuzzleSummaryRow(
    val id: String,
    val title: String,
    val date: String?,
    val difficulty: String,
    val category: String?,
    @ColumnInfo(name = "started") val started: Boolean,
    val completedAt: Long?,
    val elapsedMillis: Long?,
)

data class CategoryCountRow(val category: String, val total: Int, val solved: Int)

data class SolveRow(
    val id: String,
    val date: String?,
    val difficulty: String,
    val category: String?,
    val completedAt: Long,
    val elapsedMillis: Long,
    val hintsUsed: Int,
)
