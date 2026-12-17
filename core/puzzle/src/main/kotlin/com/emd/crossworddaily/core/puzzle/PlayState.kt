package com.emd.crossworddaily.core.puzzle

/**
 * Everything about a puzzle in progress: the letters entered, where the cursor is,
 * and which direction is selected. It holds the grid's interaction rules.
 *
 * It is immutable: every action returns a new PlayState. The screen's ViewModel keeps
 * the current one and redraws whenever it changes, and each rule is easy to unit test.
 *
 * Invariant: the cursor is always on a square that has a clue in [direction].
 */
data class PlayState(
    val puzzle: Puzzle,
    val cursor: Position,
    val direction: Direction,
    /** Letters the player has entered, by square. Missing means empty. */
    val entries: Map<Position, Char> = emptyMap(),
    /** Squares filled in by a reveal hint. They are always correct and can't be changed. */
    val revealed: Set<Position> = emptySet(),
    /** Squares a check hint found wrong. A mark clears when that square is changed. */
    val markedWrong: Set<Position> = emptySet(),
) {
    init {
        require(puzzle.clueAt(cursor, direction) != null) { "No $direction clue at $cursor" }
    }

    /** The clue being solved: the answer through the cursor in the selected direction. */
    val currentClue: Clue get() = puzzle.clueAt(cursor, direction)!!

    /** True when every square has a letter, right or wrong. */
    val isFilled: Boolean get() = puzzle.grid.letterPositions.all { it in entries }

    /** True when every square has the correct letter. */
    val isSolved: Boolean get() = puzzle.grid.letterPositions.all { entries[it] == solutionAt(it) }

    /** Squares holding a wrong letter. Empty squares are not included. */
    val incorrectPositions: Set<Position>
        get() = entries.filter { (position, letter) -> letter != solutionAt(position) }.keys

    /**
     * The player tapped [position]. Tapping the selected square switches direction;
     * tapping another square moves there, keeping the direction when it has a clue that way.
     * Taps on black squares are ignored.
     */
    fun select(position: Position): PlayState {
        if (position !in puzzle.grid || puzzle.grid[position] !is Cell.Letter) return this
        if (position == cursor) return toggleDirection()
        val newDirection = if (puzzle.clueAt(position, direction) != null) direction else direction.other
        return copy(cursor = position, direction = newDirection)
    }

    /** Switch between across and down, if the cursor's square has a clue the other way. */
    fun toggleDirection(): PlayState =
        if (puzzle.clueAt(cursor, direction.other) != null) copy(direction = direction.other) else this

    /** Jump to [clue], at its first empty square (or its first square if it is full). */
    fun selectClue(clue: Clue): PlayState =
        copy(cursor = clue.cells.firstOrNull { it !in entries } ?: clue.cells.first(), direction = clue.direction)

    fun nextClue(): PlayState = selectClue(clueAfter(currentClue, step = 1))

    fun previousClue(): PlayState = selectClue(clueAfter(currentClue, step = -1))

    /**
     * Enter [letter] at the cursor and move on. Anything other than a–z/A–Z is ignored.
     *
     * Within an answer the cursor moves to the next square, or with [skipFilled] to the next
     * *empty* square (wrapping round the answer). At the end of an answer, or once it has no
     * empty squares left, it jumps to the next answer that still has an empty square.
     */
    fun type(letter: Char, skipFilled: Boolean = false): PlayState {
        val upper = letter.uppercaseChar()
        if (upper !in 'A'..'Z') return this
        // A revealed square keeps its letter; typing just moves past it.
        val typed = if (cursor in revealed) this else copy(entries = entries + (cursor to upper), markedWrong = markedWrong - cursor)
        if (typed.isFilled) return typed

        val cells = currentClue.cells
        val index = cells.indexOf(cursor)
        val next = if (skipFilled) {
            (cells.drop(index + 1) + cells.take(index)).firstOrNull { it !in typed.entries }
        } else {
            cells.getOrNull(index + 1)
        }
        return if (next != null) typed.copy(cursor = next) else typed.selectClue(typed.nextUnfinishedClue())
    }

    /**
     * Delete. If the cursor's square has a letter, clear it and stay. If it is empty, step
     * back one square (into the previous answer if at the start of this one) and clear that.
     * Revealed squares are never cleared: the cursor just moves onto them.
     */
    fun backspace(): PlayState {
        if (cursor in entries && cursor !in revealed) return clear(cursor)
        val cells = currentClue.cells
        val previousSquare = cells.getOrNull(cells.indexOf(cursor) - 1)
        if (previousSquare != null) return copy(cursor = previousSquare).clear(previousSquare)
        val previous = clueAfter(currentClue, step = -1)
        val last = previous.cells.last()
        return copy(cursor = last, direction = previous.direction).clear(last)
    }

    // --- Hints --------------------------------------------------------------------------

    /** Mark wrong letters in the cursor's square. Empty squares are never marked. */
    fun checkSquare(): PlayState = check(listOf(cursor))

    /** Mark wrong letters in the current answer. */
    fun checkWord(): PlayState = check(currentClue.cells)

    /** Mark every wrong letter in the grid. */
    fun checkPuzzle(): PlayState = check(puzzle.grid.letterPositions)

    /** Fill the cursor's square with the correct letter and lock it. */
    fun revealSquare(): PlayState = reveal(listOf(cursor))

    /** Fill the current answer with the correct letters and lock them. */
    fun revealWord(): PlayState = reveal(currentClue.cells)

    /** Squares in [positions] whose letter is wrong. */
    fun wrongAmong(positions: Collection<Position>): Set<Position> =
        positions.filter { p -> entries[p]?.let { it != solutionAt(p) } == true }.toSet()

    private fun check(positions: Collection<Position>): PlayState =
        copy(markedWrong = markedWrong + wrongAmong(positions))

    private fun reveal(positions: Collection<Position>): PlayState = copy(
        entries = entries + positions.associateWith { solutionAt(it)!! },
        revealed = revealed + positions,
        markedWrong = markedWrong - positions.toSet(),
    )

    private fun clear(position: Position): PlayState =
        if (position in revealed) this else copy(entries = entries - position, markedWrong = markedWrong - position)

    private fun solutionAt(position: Position): Char? = (puzzle.grid[position] as? Cell.Letter)?.solution

    /** The clue [step] places after [clue] in list order (across, then down), wrapping round. */
    private fun clueAfter(clue: Clue, step: Int): Clue {
        val clues = puzzle.clues
        return clues[(clues.indexOf(clue) + step).mod(clues.size)]
    }

    /** The next clue after the current one that still has an empty square. Call only when not filled. */
    private fun nextUnfinishedClue(): Clue =
        generateSequence(clueAfter(currentClue, 1)) { clueAfter(it, 1) }
            .first { clue -> clue.cells.any { it !in entries } }

    companion object {
        /** A fresh game: cursor on the first square of the first clue. */
        fun start(puzzle: Puzzle): PlayState {
            val first = puzzle.clues.first()
            return PlayState(puzzle, cursor = first.cells.first(), direction = first.direction)
        }
    }
}
