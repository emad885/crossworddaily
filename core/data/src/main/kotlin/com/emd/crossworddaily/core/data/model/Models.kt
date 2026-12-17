package com.emd.crossworddaily.core.data.model

import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.Direction
import com.emd.crossworddaily.core.puzzle.Position
import java.time.Instant
import java.time.LocalDate

enum class PuzzleStatus { NOT_STARTED, IN_PROGRESS, SOLVED }

/** What a puzzle list needs to show, without loading the whole puzzle. */
data class PuzzleSummary(
    val id: String,
    val title: String,
    val date: LocalDate?,
    val difficulty: Difficulty,
    val category: String?,
    val status: PuzzleStatus,
    val elapsedMillis: Long,
)

/** A puzzle in progress as stored on the device. */
data class SavedGame(
    val puzzleId: String,
    val entries: Map<Position, Char>,
    val revealed: Set<Position>,
    val cursor: Position,
    val direction: Direction,
    val elapsedMillis: Long,
    val hintsUsed: Int,
    val completedAt: Instant?,
)

/** A themed puzzle pack, e.g. Science. */
data class CategorySummary(val category: Category, val total: Int, val solved: Int)

/** A solved puzzle, as statistics need it. */
data class Solve(
    val puzzleId: String,
    /** The puzzle's daily date, or null for category puzzles. */
    val date: LocalDate?,
    val difficulty: Difficulty,
    val completedAt: Instant,
    val elapsedMillis: Long,
    val hintsUsed: Int,
)
