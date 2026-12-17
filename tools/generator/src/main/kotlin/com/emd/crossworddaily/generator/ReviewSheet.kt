package com.emd.crossworddaily.generator

import com.emd.crossworddaily.core.puzzle.Cell
import com.emd.crossworddaily.core.puzzle.Position
import com.emd.crossworddaily.core.puzzle.Puzzle

/** A Markdown page showing a finished puzzle's grid and clues, for human review. */
object ReviewSheet {
    fun render(puzzle: Puzzle): String = buildString {
        appendLine("# ${puzzle.title}")
        appendLine()
        appendLine("`${puzzle.id}` · ${puzzle.difficulty} · ${puzzle.grid.width}×${puzzle.grid.height}")
        appendLine()
        appendLine("```")
        for (r in 0 until puzzle.grid.height) {
            appendLine(
                (0 until puzzle.grid.width).joinToString(" ") { c ->
                    when (val cell = puzzle.grid[Position(r, c)]) {
                        Cell.Block -> "█"
                        is Cell.Letter -> cell.solution.toString()
                    }
                },
            )
        }
        appendLine("```")
        for ((heading, clues) in listOf("Across" to puzzle.acrossClues, "Down" to puzzle.downClues)) {
            appendLine()
            appendLine("## $heading")
            appendLine()
            appendLine("| # | Answer | Clue | Explanation |")
            appendLine("|---|---|---|---|")
            clues.forEach {
                appendLine("| ${it.number} | ${it.answer} | ${it.text.md()} | ${it.explanation.md()} |")
            }
        }
    }

    private fun String.md() = replace("|", "\\|")
}
