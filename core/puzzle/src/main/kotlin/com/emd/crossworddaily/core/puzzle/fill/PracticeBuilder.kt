package com.emd.crossworddaily.core.puzzle.fill

import com.emd.crossworddaily.core.puzzle.ClueEntry
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.PuzzleFile
import com.emd.crossworddaily.core.puzzle.PuzzleParser
import com.emd.crossworddaily.core.puzzle.PuzzleValidator
import com.emd.crossworddaily.core.puzzle.findSlots
import kotlin.random.Random
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One clue from the clue bank, as practice mode needs it. */
@Serializable
data class BankClue(
    val answer: String,
    val difficulty: Difficulty,
    val clue: String,
    val explanation: String,
    val reviewed: Boolean = false,
)

/**
 * Builds brand-new puzzles on the phone for endless practice, using only words that
 * already have a clue, so every puzzle is fully clued without any new writing.
 *
 * Each word gets the clue written for the puzzle's difficulty, or else the nearest easier
 * one (never a harder one), the same rule the offline generator uses. Reviewed clues
 * score higher, so they're preferred when the bank has both.
 *
 * Grids come from the same pattern maker and filler as the daily puzzles, and every
 * result is checked by the same parser and quality rules before it's returned.
 */
class PracticeBuilder(clues: List<BankClue>, blockedWords: Set<String> = emptySet()) {

    /** For each difficulty: answer -> the clue to use at that difficulty. */
    private val cluesByLevel: Map<Difficulty, Map<String, BankClue>> = Difficulty.entries.associateWith { level ->
        clues
            .filter { it.difficulty <= level && it.answer.uppercase() !in blockedWords }
            .groupBy { it.answer.uppercase() }
            .mapValues { (_, options) ->
                // Closest difficulty first, then reviewed before unreviewed.
                options.sortedWith(compareByDescending<BankClue> { it.difficulty }.thenByDescending { it.reviewed }).first()
            }
    }

    private val wordLists: Map<Difficulty, WordList> = cluesByLevel.mapValues { (_, byAnswer) ->
        WordList(byAnswer.mapValues { (_, clue) -> if (clue.reviewed) REVIEWED_SCORE else UNREVIEWED_SCORE }.filterKeys { WORD.matches(it) })
    }

    private val validator = PuzzleValidator(blockedWords = blockedWords)

    /** How many words practice can use at [difficulty]. */
    fun vocabularySize(difficulty: Difficulty): Int = wordLists.getValue(difficulty).size

    /**
     * A new puzzle, or null if no grid could be filled within [attempts] patterns
     * (the clue bank is still too small for this size). Runs in well under a second for
     * Easy and usually
     * under a second for Medium; call it off the main thread.
     */
    fun build(
        difficulty: Difficulty,
        random: Random,
        id: String,
        title: String,
        attempts: Int = 200,
        maxSteps: Int = 3_000,
    ): PuzzleFile? {
        val spec = requireNotNull(SPECS[difficulty]) { "Practice doesn't offer $difficulty" }
        val words = wordLists.getValue(difficulty)
        val clues = cluesByLevel.getValue(difficulty)
        repeat(attempts) {
            val template = TemplateGenerator(random).generate(spec.size, spec.size, spec.blocks, spec.maxWordLength) ?: return@repeat
            // A small step budget: a pattern that's hard to fill is dropped quickly for a new one.
            val rows = GridFiller(words, minScore = 0, random = random, maxSteps = maxSteps).fill(template) ?: return@repeat
            val file = PuzzleFile(
                schemaVersion = 1,
                id = id,
                title = title,
                difficulty = difficulty,
                author = "Crossword Daily",
                grid = rows,
                clues = findSlots(rows).map { slot ->
                    val answer = slot.cells.joinToString("") { rows[it.row][it.col].toString() }
                    val clue = clues.getValue(answer)
                    ClueEntry(slot.number, slot.direction, answer, clue.clue, clue.explanation)
                },
            )
            val puzzle = try {
                PuzzleParser.parse(json.encodeToString(file))
            } catch (_: Exception) {
                return@repeat
            }
            if (validator.validate(puzzle).isEmpty()) return file
        }
        return null
    }

    private class Spec(val size: Int, val blocks: Int, val maxWordLength: Int)

    companion object {
        private const val REVIEWED_SCORE = 60
        private const val UNREVIEWED_SCORE = 50
        private val WORD = Regex("[A-Z]{3,15}")

        /**
         * Practice grid settings. Both are 5×5 for now; Medium uses Medium-level clues.
         * Bigger practice grids need many more clued 6–9 letter words than the bank has yet
         * (7×7 with long answers never filled in testing); revisit as the bank grows.
         */
        private val SPECS = mapOf(
            Difficulty.EASY to Spec(size = 5, blocks = 4, maxWordLength = 5),
            Difficulty.MEDIUM to Spec(size = 5, blocks = 4, maxWordLength = 5),
        )

        /** Difficulties practice mode offers. */
        val difficulties: List<Difficulty> = SPECS.keys.toList()

        val json = Json { encodeDefaults = false }

        /** Grid size of practice puzzles at [difficulty], for labels such as "7×7". */
        fun sizeOf(difficulty: Difficulty): Int = SPECS.getValue(difficulty).size
    }
}
