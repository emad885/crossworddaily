package com.emd.crossworddaily.core.data

import com.emd.crossworddaily.core.data.db.GridCodec
import com.emd.crossworddaily.core.data.db.ProgressDao
import com.emd.crossworddaily.core.data.db.ProgressEntity
import com.emd.crossworddaily.core.data.model.SavedGame
import com.emd.crossworddaily.core.puzzle.Direction
import com.emd.crossworddaily.core.puzzle.PlayState
import com.emd.crossworddaily.core.puzzle.Position
import com.emd.crossworddaily.core.puzzle.Puzzle
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/** Saves and restores games in progress. */
interface ProgressRepository {
    /** The saved game for [puzzle], or null if never started or if the save no longer fits the puzzle. */
    suspend fun load(puzzle: Puzzle): SavedGame?

    /**
     * Saves [state]. The first save records the start time; the first save in which the
     * puzzle is solved records the completion time, which never changes afterwards.
     */
    suspend fun save(
        state: PlayState,
        elapsedMillis: Long,
        hintsUsed: Int = 0,
        revealed: Set<Position> = emptySet(),
    )

    /** Forget all progress on a puzzle, e.g. when the player restarts it. */
    suspend fun reset(puzzleId: String)
}

class LocalProgressRepository @Inject constructor(
    private val dao: ProgressDao,
    private val clock: Clock,
) : ProgressRepository {

    override suspend fun load(puzzle: Puzzle): SavedGame? {
        val row = dao.get(puzzle.id) ?: return null
        val entries = GridCodec.decodeEntries(puzzle.grid, row.entries) ?: return null
        val revealed = GridCodec.decodeMask(puzzle.grid, row.revealed) ?: return null
        return SavedGame(
            puzzleId = row.puzzleId,
            entries = entries,
            revealed = revealed,
            cursor = Position(row.cursorRow, row.cursorCol),
            direction = Direction.valueOf(row.direction),
            elapsedMillis = row.elapsedMillis,
            hintsUsed = row.hintsUsed,
            completedAt = row.completedAt?.let(Instant::ofEpochMilli),
        )
    }

    override suspend fun save(state: PlayState, elapsedMillis: Long, hintsUsed: Int, revealed: Set<Position>) {
        val puzzle = state.puzzle
        val now = clock.millis()
        val existing = dao.get(puzzle.id)
        dao.upsert(
            ProgressEntity(
                puzzleId = puzzle.id,
                entries = GridCodec.encodeEntries(puzzle.grid, state.entries),
                revealed = GridCodec.encodeMask(puzzle.grid, revealed),
                cursorRow = state.cursor.row,
                cursorCol = state.cursor.col,
                direction = state.direction.name,
                elapsedMillis = elapsedMillis,
                hintsUsed = hintsUsed,
                startedAt = existing?.startedAt ?: now,
                updatedAt = now,
                completedAt = existing?.completedAt ?: now.takeIf { state.isSolved },
            ),
        )
    }

    override suspend fun reset(puzzleId: String) = dao.delete(puzzleId)
}

/**
 * Rebuilds the in-game state from a save. If the saved cursor no longer sits on a clue
 * (the puzzle file changed), the cursor goes back to the start but the letters are kept.
 */
fun SavedGame.toPlayState(puzzle: Puzzle): PlayState {
    val start = PlayState.start(puzzle)
    return if (cursor in puzzle.grid && puzzle.clueAt(cursor, direction) != null) {
        start.copy(cursor = cursor, direction = direction, entries = entries)
    } else {
        start.copy(entries = entries)
    }
}
