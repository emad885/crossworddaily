package com.emd.crossworddaily.generator

import com.emd.crossworddaily.core.puzzle.ClueEntry
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.PuzzleFile
import com.emd.crossworddaily.core.puzzle.findSlots
import kotlin.random.Random

/**
 * Grid settings per difficulty. Difficulty comes from grid size, from how obscure the
 * words may be ([minScore]), and later from the clue wording.
 */
enum class GridSpec(
    val size: Int,
    val targetBlocks: Int,
    val maxWordLength: Int,
    val minScore: Int,
) {
    EASY(size = 5, targetBlocks = 4, maxWordLength = 5, minScore = 65),
    MEDIUM(size = 9, targetBlocks = 16, maxWordLength = 9, minScore = 50),
    HARD(size = 13, targetBlocks = 32, maxWordLength = 11, minScore = 35),
    ;

    companion object {
        fun of(difficulty: Difficulty) = valueOf(difficulty.name)
    }
}

/** Generates filled grids: new random pattern, try to fill it, repeat until one works. */
class PuzzleGenerator(private val words: WordList) {

    fun generateGrid(difficulty: Difficulty, seed: Long, maxAttempts: Int = 200): List<String>? {
        val spec = GridSpec.of(difficulty)
        val random = Random(seed)
        repeat(maxAttempts) {
            val template = TemplateGenerator(random)
                .generate(spec.size, spec.size, spec.targetBlocks, spec.maxWordLength) ?: return@repeat
            GridFiller(words, spec.minScore, random).fill(template)?.let { return it }
        }
        return null
    }

    /** Wraps a filled grid as a draft puzzle file: answers set, clue and explanation left blank. */
    fun draft(id: String, title: String, date: String?, difficulty: Difficulty, rows: List<String>) = PuzzleFile(
        schemaVersion = 1,
        id = id,
        title = title,
        date = date,
        difficulty = difficulty,
        author = "Crossword Daily",
        grid = rows,
        clues = findSlots(rows).map { slot ->
            ClueEntry(
                number = slot.number,
                direction = slot.direction,
                answer = slot.cells.joinToString("") { rows[it.row][it.col].toString() },
                clue = "",
                explanation = "",
            )
        },
    )
}
