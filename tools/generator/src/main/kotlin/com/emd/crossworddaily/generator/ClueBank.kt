package com.emd.crossworddaily.generator

import com.emd.crossworddaily.core.puzzle.Difficulty
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One clue for one answer, written for one difficulty.
 * [reviewed] is set to true by a person once they have checked the clue and explanation.
 * [category] marks a themed clue (e.g. "animals"): it is used only in that pack's puzzles,
 * so "Lion King villain" for SCAR never turns up in a daily puzzle.
 */
@Serializable
data class ClueBankEntry(
    val answer: String,
    val difficulty: Difficulty,
    val clue: String,
    val explanation: String,
    val reviewed: Boolean = false,
    val category: String? = null,
)

/**
 * All clues written so far, stored as JSON Lines (content/clues/bank.jsonl): one entry per
 * line, so reviews and diffs are per clue. An answer can have several entries, e.g. an
 * easy and a hard clue. Clues are reused across puzzles, so each word is written once.
 */
class ClueBank(entries: List<ClueBankEntry>) {
    private val byAnswer = entries.groupBy { it.answer.uppercase() }

    /** Every answer that has at least one clue. */
    val answers: Set<String> get() = byAnswer.keys

    /**
     * The clue to use for [answer] in a puzzle of [difficulty]: one written for that difficulty
     * if there is one, otherwise one for the nearest easier difficulty. A clue for a harder
     * difficulty is never used, since it would make an easy puzzle unfair.
     * In a themed pack ([category]), a clue written for that theme wins over a general one;
     * themed clues are never used outside their pack.
     * Unreviewed clues are only used when [allowUnreviewed] is true.
     */
    fun pick(answer: String, difficulty: Difficulty, allowUnreviewed: Boolean, category: String? = null): ClueBankEntry? {
        val usable = byAnswer[answer.uppercase()].orEmpty().filter { it.reviewed || allowUnreviewed }
        val themed = if (category == null) emptyList() else usable.filter { it.category == category }
        val general = usable.filter { it.category == null }
        return bestFor(themed, difficulty) ?: bestFor(general, difficulty)
    }

    private fun bestFor(entries: List<ClueBankEntry>, difficulty: Difficulty): ClueBankEntry? =
        Difficulty.entries
            .filter { it <= difficulty }
            .sortedDescending()
            .firstNotNullOfOrNull { level -> entries.firstOrNull { it.difficulty == level } }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(lines: Sequence<String>): ClueBank = ClueBank(
            lines.mapIndexedNotNull { index, line ->
                if (line.isBlank() || line.trimStart().startsWith("#")) return@mapIndexedNotNull null
                try {
                    json.decodeFromString<ClueBankEntry>(line)
                } catch (e: IllegalArgumentException) {
                    throw IllegalArgumentException("Clue bank line ${index + 1} is not valid: ${e.message}", e)
                }
            }.toList(),
        )

        fun load(file: File): ClueBank = if (file.exists()) file.useLines { parse(it) } else ClueBank(emptyList())
    }
}
