package com.emd.crossworddaily.generator

import com.emd.crossworddaily.core.puzzle.Puzzle
import com.emd.crossworddaily.core.puzzle.PuzzleFile
import com.emd.crossworddaily.core.puzzle.PuzzleParser
import com.emd.crossworddaily.core.puzzle.PuzzleValidator
import com.emd.crossworddaily.core.puzzle.ValidationIssue
import kotlinx.serialization.json.Json

/** Turns a draft (answers only) into a finished puzzle by adding clues from the [ClueBank]. */
class Assembler(private val bank: ClueBank, private val validator: PuzzleValidator) {

    sealed interface Result {
        /** Ready to publish: it parses and passes every quality rule. */
        data class Ready(val file: PuzzleFile, val puzzle: Puzzle) : Result

        /** Some answers have no usable clue yet. */
        data class MissingClues(val answers: List<String>) : Result

        /** Has every clue but breaks quality rules or fails to parse. */
        data class Invalid(val problems: List<String>) : Result
    }

    fun assemble(draft: PuzzleFile, allowUnreviewed: Boolean = false): Result {
        val picks = draft.clues.associateWith { bank.pick(it.answer, draft.difficulty, allowUnreviewed, draft.category) }
        val missing = picks.filterValues { it == null }.keys.map { it.answer }
        if (missing.isNotEmpty()) return Result.MissingClues(missing.distinct())

        val file = draft.copy(
            clues = draft.clues.map { entry ->
                val pick = picks.getValue(entry)!!
                entry.copy(clue = pick.clue, explanation = pick.explanation)
            },
        )
        val puzzle = try {
            PuzzleParser.parse(json.encodeToString(file))
        } catch (e: Exception) {
            return Result.Invalid(listOf(e.message ?: e.toString()))
        }
        val issues = validator.validate(puzzle)
        return if (issues.isEmpty()) Result.Ready(file, puzzle) else Result.Invalid(issues.map(ValidationIssue::message))
    }

    companion object {
        val json = Json {
            prettyPrint = true
            prettyPrintIndent = "  "
        }
    }
}
