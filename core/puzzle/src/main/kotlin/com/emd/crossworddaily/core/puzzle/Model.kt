package com.emd.crossworddaily.core.puzzle

import java.time.LocalDate

/*
 * The in-memory puzzle model used by the whole app.
 *
 * These types are immutable and have no Android or JSON code in them. The file format
 * lives in PuzzleFile.kt and is converted to this model by PuzzleParser, so the
 * format can evolve without touching the game logic or the UI.
 */

enum class Difficulty { EASY, MEDIUM, HARD }

enum class Direction {
    ACROSS,
    DOWN,
    ;

    val other: Direction get() = if (this == ACROSS) DOWN else ACROSS
}

/** A cell coordinate. Row 0 is the top row, column 0 the leftmost column. */
data class Position(val row: Int, val col: Int)

sealed interface Cell {
    /** A black square. */
    data object Block : Cell

    /**
     * A square the player fills in.
     * @property solution the correct letter, always an uppercase A–Z.
     * @property number the small clue number printed in the corner, or null if none.
     */
    data class Letter(val solution: Char, val number: Int?) : Cell
}

/** The crossword grid: [height] rows of [width] cells, stored row by row. */
class Grid internal constructor(
    val width: Int,
    val height: Int,
    private val cells: List<Cell>,
) {
    init {
        require(cells.size == width * height) { "Expected ${width * height} cells, got ${cells.size}" }
    }

    operator fun get(position: Position): Cell {
        require(position in this) { "$position is outside the ${width}x$height grid" }
        return cells[position.row * width + position.col]
    }

    operator fun contains(position: Position): Boolean =
        position.row in 0 until height && position.col in 0 until width

    /** Every position, row by row: (0,0), (0,1) … (height-1, width-1). */
    val positions: List<Position> by lazy {
        List(width * height) { Position(it / width, it % width) }
    }

    /** Every square the player fills in, row by row. */
    val letterPositions: List<Position> by lazy { positions.filter { get(it) is Cell.Letter } }
}

/**
 * One clue and where its answer goes.
 * @property cells the grid squares the answer occupies, in reading order.
 * @property explanation why the answer fits the clue, shown after solving or revealing.
 */
data class Clue(
    val number: Int,
    val direction: Direction,
    val text: String,
    val answer: String,
    val explanation: String,
    val cells: List<Position>,
) {
    /** A human-readable label such as "1 Across". */
    val label: String
        get() = "$number ${direction.name.lowercase().replaceFirstChar { it.uppercase() }}"

    /** Number of letters in the answer, shown with the clue the way printed crosswords do. */
    val length: Int
        get() = cells.size
}

data class Puzzle(
    val id: String,
    val title: String,
    /** The day this is the daily puzzle for, or null for puzzles that only appear in categories. */
    val date: LocalDate?,
    val difficulty: Difficulty,
    /** Theme category id such as "science", or null for general-knowledge puzzles. */
    val category: String?,
    val author: String,
    val grid: Grid,
    /** All clues: across clues in number order, then down clues in number order. */
    val clues: List<Clue>,
) {
    val acrossClues: List<Clue> get() = clues.filter { it.direction == Direction.ACROSS }
    val downClues: List<Clue> get() = clues.filter { it.direction == Direction.DOWN }

    private val clueIndex: Map<Pair<Position, Direction>, Clue> by lazy {
        clues.flatMap { clue -> clue.cells.map { (it to clue.direction) to clue } }.toMap()
    }

    /** The clue whose answer runs through [position] in [direction], or null if there is none. */
    fun clueAt(position: Position, direction: Direction): Clue? = clueIndex[position to direction]
}
