package com.emd.crossworddaily.generator

import com.emd.crossworddaily.core.puzzle.fill.WordList
import com.emd.crossworddaily.core.puzzle.fill.GridFiller
import com.emd.crossworddaily.core.puzzle.fill.TemplateGenerator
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
    MEDIUM(size = 9, targetBlocks = 16, maxWordLength = 9, minScore = 55),
    HARD(size = 13, targetBlocks = 32, maxWordLength = 11, minScore = 45),
    ;

    companion object {
        fun of(difficulty: Difficulty) = valueOf(difficulty.name)
    }
}

/** Generates filled grids: new random pattern, try to fill it, repeat until one works. */
class PuzzleGenerator(private val words: WordList) {

    /**
     * @param bonus extra score per word (see [GridFiller]).
     * @param accept extra condition on a finished grid, e.g. "has at least 3 theme words";
     *   grids that fail it are thrown away and the search goes on.
     */
    fun generateGrid(
        difficulty: Difficulty,
        seed: Long,
        maxAttempts: Int = 200,
        bonus: (String) -> Int = { 0 },
        accept: (List<String>) -> Boolean = { true },
    ): List<String>? {
        val spec = GridSpec.of(difficulty)
        val random = Random(seed)
        repeat(maxAttempts) {
            val template = TemplateGenerator(random)
                .generate(spec.size, spec.size, spec.targetBlocks, spec.maxWordLength) ?: return@repeat
            GridFiller(words, spec.minScore, random, bonus = bonus).fill(template)?.takeIf(accept)?.let { return it }
        }
        return null
    }

    /** Wraps a filled grid as a draft puzzle file: answers set, clue and explanation left blank. */
    fun draft(
        id: String,
        title: String,
        date: String?,
        difficulty: Difficulty,
        rows: List<String>,
        category: String? = null,
    ) = PuzzleFile(
        schemaVersion = 1,
        id = id,
        title = title,
        date = date,
        difficulty = difficulty,
        category = category,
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
