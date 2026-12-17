package com.emd.crossworddaily.core.puzzle

import com.emd.crossworddaily.core.puzzle.Direction.ACROSS
import com.emd.crossworddaily.core.puzzle.Direction.DOWN
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/*
 * All tests use the sample grid:
 *
 *        col 0 1 2 3
 *   row 0    T R Y #      1 Across TRY    1 Down THY
 *   row 1    H O O F      4 Across HOOF   2 Down ROOM
 *   row 2    Y O G I      6 Across YOGI   3 Down YOGA
 *   row 3    # M A X      7 Across MAX    5 Down FIX
 */
class PlayStateTest {

    private val puzzle = TestPuzzles.sample
    private val start = PlayState.start(puzzle)

    private fun PlayState.typeAll(text: String, skipFilled: Boolean = false) =
        text.fold(this) { state, ch -> state.type(ch, skipFilled) }

    private fun clue(number: Int, direction: Direction) =
        puzzle.clues.single { it.number == number && it.direction == direction }

    private val allSolutions =
        puzzle.grid.letterPositions.associateWith { (puzzle.grid[it] as Cell.Letter).solution }

    // --- Starting and selecting -------------------------------------------------------

    @Test
    fun `starts at 1 Across`() {
        assertThat(start.cursor).isEqualTo(Position(0, 0))
        assertThat(start.currentClue.label).isEqualTo("1 Across")
    }

    @Test
    fun `tapping another square moves there and keeps the direction`() {
        val state = start.select(Position(2, 2))

        assertThat(state.cursor).isEqualTo(Position(2, 2))
        assertThat(state.currentClue.label).isEqualTo("6 Across")
    }

    @Test
    fun `tapping the selected square switches direction`() {
        val state = start.select(Position(0, 0))

        assertThat(state.direction).isEqualTo(DOWN)
        assertThat(state.currentClue.label).isEqualTo("1 Down")
    }

    @Test
    fun `tapping a black square does nothing`() {
        assertThat(start.select(Position(0, 3))).isEqualTo(start)
        assertThat(start.select(Position(9, 9))).isEqualTo(start)
    }

    @Test
    fun `selecting a clue goes to its first empty square`() {
        val state = start.copy(entries = mapOf(Position(0, 1) to 'R')).selectClue(clue(2, DOWN))

        assertThat(state.cursor).isEqualTo(Position(1, 1))
        assertThat(state.direction).isEqualTo(DOWN)
    }

    @Test
    fun `next and previous clue wrap from across to down and back`() {
        val lastAcross = start.selectClue(clue(7, ACROSS))
        assertThat(lastAcross.nextClue().currentClue.label).isEqualTo("1 Down")

        val lastDown = start.selectClue(clue(5, DOWN))
        assertThat(lastDown.nextClue().currentClue.label).isEqualTo("1 Across")
        assertThat(start.previousClue().currentClue.label).isEqualTo("5 Down")
    }

    // --- Typing -----------------------------------------------------------------------

    @Test
    fun `typing enters an uppercase letter and moves to the next square`() {
        val state = start.type('t')

        assertThat(state.entries).containsExactly(Position(0, 0), 'T')
        assertThat(state.cursor).isEqualTo(Position(0, 1))
    }

    @Test
    fun `non-letters are ignored`() {
        assertThat(start.type('3')).isEqualTo(start)
        assertThat(start.type(' ')).isEqualTo(start)
    }

    @Test
    fun `finishing an answer jumps to the next unfinished answer`() {
        val state = start.typeAll("TRY")

        assertThat(state.currentClue.label).isEqualTo("4 Across")
        assertThat(state.cursor).isEqualTo(Position(1, 0))
    }

    @Test
    fun `the jump skips answers that are already full`() {
        val hoofFilled = start.copy(entries = mapOf(Position(1, 0) to 'H', Position(1, 1) to 'O', Position(1, 2) to 'O', Position(1, 3) to 'F'))

        assertThat(hoofFilled.typeAll("TRY").currentClue.label).isEqualTo("6 Across")
    }

    @Test
    fun `without skipFilled, typing moves into filled squares`() {
        val state = start.copy(entries = mapOf(Position(0, 1) to 'R')).type('T')

        assertThat(state.cursor).isEqualTo(Position(0, 1))
    }

    @Test
    fun `with skipFilled, typing jumps over filled squares`() {
        val state = start.copy(entries = mapOf(Position(0, 1) to 'R')).type('T', skipFilled = true)

        assertThat(state.cursor).isEqualTo(Position(0, 2))
    }

    @Test
    fun `with skipFilled, typing wraps back to an earlier empty square in the answer`() {
        // Cursor on the middle of TRY with only the last square filled: next empty is the first.
        val state = start.copy(cursor = Position(0, 1), entries = mapOf(Position(0, 2) to 'Y'))
            .type('R', skipFilled = true)

        assertThat(state.cursor).isEqualTo(Position(0, 0))
    }

    // --- Deleting ---------------------------------------------------------------------

    @Test
    fun `backspace on a letter clears it and stays`() {
        val state = start.copy(entries = mapOf(Position(0, 0) to 'T')).backspace()

        assertThat(state.entries).isEmpty()
        assertThat(state.cursor).isEqualTo(Position(0, 0))
    }

    @Test
    fun `backspace on an empty square clears the previous square`() {
        val state = start.typeAll("TR").backspace()

        assertThat(state.cursor).isEqualTo(Position(0, 1))
        assertThat(state.entries).containsExactly(Position(0, 0), 'T')
    }

    @Test
    fun `backspace at the start of an answer goes back into the previous answer`() {
        val state = start.typeAll("TRY").backspace()

        assertThat(state.currentClue.label).isEqualTo("1 Across")
        assertThat(state.cursor).isEqualTo(Position(0, 2))
        assertThat(state.entries).doesNotContainKey(Position(0, 2))
    }

    // --- Checking ---------------------------------------------------------------------

    @Test
    fun `a correctly filled grid is solved`() {
        val state = start.copy(entries = allSolutions)

        assertThat(state.isFilled).isTrue()
        assertThat(state.isSolved).isTrue()
        assertThat(state.incorrectPositions).isEmpty()
    }

    @Test
    fun `a full grid with a wrong letter is filled but not solved`() {
        val state = start.copy(entries = allSolutions + (Position(2, 2) to 'X'))

        assertThat(state.isFilled).isTrue()
        assertThat(state.isSolved).isFalse()
        assertThat(state.incorrectPositions).containsExactly(Position(2, 2))
    }

    @Test
    fun `typing the final letter leaves the cursor in place`() {
        val almost = start.copy(entries = allSolutions - Position(3, 3), cursor = Position(3, 3))

        val done = almost.type('X')
        assertThat(done.isSolved).isTrue()
        assertThat(done.cursor).isEqualTo(Position(3, 3))
    }
}
