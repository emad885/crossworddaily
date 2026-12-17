package com.emd.crossworddaily.core.puzzle

/** One problem found by [PuzzleValidator]. */
data class ValidationIssue(val rule: Rule, val message: String) {
    enum class Rule {
        /** An answer is shorter than the minimum length. */
        MIN_LENGTH,

        /** A square belongs to only one answer, so the player can't cross-check it. */
        UNCHECKED_SQUARE,

        /** Black squares don't mirror when the grid is rotated 180°. */
        SYMMETRY,

        /** The white squares form more than one separate region. */
        CONNECTIVITY,

        /** The same answer appears twice. */
        DUPLICATE_ANSWER,

        /** An answer is on the blocked-word list. */
        BLOCKED_WORD,
    }
}

/**
 * Checks the *quality* rules a published puzzle must meet. The parser has already
 * guaranteed the puzzle is structurally sound; this decides whether it is good enough
 * to ship. The generator runs it before publishing, and a test runs it on every
 * bundled puzzle.
 *
 * It returns every issue instead of stopping at the first, so one run shows the
 * whole list of fixes needed.
 *
 * Checking answers against the word list is added with the generator (Day 3).
 */
class PuzzleValidator(
    private val minAnswerLength: Int = 3,
    blockedWords: Set<String> = emptySet(),
) {
    private val blockedWords = blockedWords.map { it.uppercase() }.toSet()

    fun validate(puzzle: Puzzle): List<ValidationIssue> = buildList {
        addAll(checkLengths(puzzle))
        addAll(checkUncheckedSquares(puzzle))
        addAll(checkSymmetry(puzzle))
        addAll(checkConnectivity(puzzle))
        addAll(checkDuplicates(puzzle))
        addAll(checkBlockedWords(puzzle))
    }

    private fun checkLengths(puzzle: Puzzle) = puzzle.clues
        .filter { it.answer.length < minAnswerLength }
        .map {
            ValidationIssue(
                ValidationIssue.Rule.MIN_LENGTH,
                "${it.label} (${it.answer}) is shorter than $minAnswerLength letters",
            )
        }

    private fun checkUncheckedSquares(puzzle: Puzzle) = puzzle.grid.letterPositions
        .filter { puzzle.clueAt(it, Direction.ACROSS) == null || puzzle.clueAt(it, Direction.DOWN) == null }
        .map {
            ValidationIssue(
                ValidationIssue.Rule.UNCHECKED_SQUARE,
                "The square at row ${it.row}, column ${it.col} is only in one answer",
            )
        }

    private fun checkSymmetry(puzzle: Puzzle): List<ValidationIssue> {
        val grid = puzzle.grid
        val asymmetric = grid.positions.firstOrNull { position ->
            val mirror = Position(grid.height - 1 - position.row, grid.width - 1 - position.col)
            (grid[position] is Cell.Block) != (grid[mirror] is Cell.Block)
        } ?: return emptyList()
        return listOf(
            ValidationIssue(
                ValidationIssue.Rule.SYMMETRY,
                "Black squares are not symmetric under 180° rotation (first mismatch at row ${asymmetric.row}, column ${asymmetric.col})",
            ),
        )
    }

    private fun checkConnectivity(puzzle: Puzzle): List<ValidationIssue> {
        val letters = puzzle.grid.letterPositions.toSet()
        // Flood fill from the first white square; every white square should be reached.
        val reached = mutableSetOf(letters.first())
        val queue = ArrayDeque(reached)
        while (queue.isNotEmpty()) {
            val (row, col) = queue.removeFirst()
            listOf(Position(row - 1, col), Position(row + 1, col), Position(row, col - 1), Position(row, col + 1))
                .filter { it in letters && reached.add(it) }
                .forEach(queue::addLast)
        }
        if (reached.size == letters.size) return emptyList()
        return listOf(
            ValidationIssue(
                ValidationIssue.Rule.CONNECTIVITY,
                "${letters.size - reached.size} white squares are cut off from the rest of the grid",
            ),
        )
    }

    private fun checkDuplicates(puzzle: Puzzle) = puzzle.clues
        .groupBy { it.answer }
        .filterValues { it.size > 1 }
        .map { (answer, clues) ->
            ValidationIssue(
                ValidationIssue.Rule.DUPLICATE_ANSWER,
                "$answer appears ${clues.size} times (${clues.joinToString { it.label }})",
            )
        }

    private fun checkBlockedWords(puzzle: Puzzle) = puzzle.clues
        .filter { it.answer in blockedWords }
        .map { ValidationIssue(ValidationIssue.Rule.BLOCKED_WORD, "${it.label} (${it.answer}) is a blocked word") }
}
