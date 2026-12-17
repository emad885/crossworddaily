package com.emd.crossworddaily.core.puzzle

import kotlinx.serialization.json.Json

/** Shared puzzles for tests. */
object TestPuzzles {
    /** The 4×4 sample mini: TRY/HOOF/YOGI/MAX across, THY/ROOM/YOGA/FIX down. */
    val sample: Puzzle by lazy {
        PuzzleParser.parse(checkNotNull(javaClass.getResource("/sample-mini.json")).readText())
    }

    /** Builds a puzzle from grid rows alone, with placeholder clue text. */
    fun fromRows(vararg rows: String): Puzzle = PuzzleParser.parse(Json.encodeToString(fileFor(*rows)))

    /** The puzzle file [fromRows] would parse; useful for testing parser errors. */
    internal fun fileFor(vararg rows: String) = PuzzleFile(
            schemaVersion = 1,
            id = "test",
            title = "Test",
            difficulty = Difficulty.EASY,
            author = "Test",
            grid = rows.toList(),
            clues = findSlots(rows.toList()).map { slot ->
                ClueEntry(
                    number = slot.number,
                    direction = slot.direction,
                    answer = slot.cells.joinToString("") { rows[it.row][it.col].toString() },
                    clue = "Clue",
                    explanation = "Explanation",
                )
            },
        )
}
