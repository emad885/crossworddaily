package com.emd.crossworddaily.core.puzzle

import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertThrows
import org.junit.Test

class PuzzleParserTest {

    private val sample: String =
        checkNotNull(javaClass.getResource("/sample-mini.json")).readText()

    @Test
    fun `parses the sample puzzle`() {
        val puzzle = PuzzleParser.parse(sample)

        assertThat(puzzle.id).isEqualTo("sample-mini")
        assertThat(puzzle.date).isEqualTo(LocalDate.of(2026, 12, 17))
        assertThat(puzzle.difficulty).isEqualTo(Difficulty.EASY)
        assertThat(puzzle.category).isNull()
        assertThat(puzzle.grid.width).isEqualTo(4)
        assertThat(puzzle.grid.height).isEqualTo(4)
        assertThat(puzzle.acrossClues.map { it.answer }).containsExactly("TRY", "HOOF", "YOGI", "MAX").inOrder()
        assertThat(puzzle.downClues.map { it.answer }).containsExactly("THY", "ROOM", "YOGA", "FIX").inOrder()
    }

    @Test
    fun `grid squares carry solutions and clue numbers`() {
        val grid = PuzzleParser.parse(sample).grid

        assertThat(grid[Position(0, 0)]).isEqualTo(Cell.Letter('T', number = 1))
        assertThat(grid[Position(0, 3)]).isEqualTo(Cell.Block)
        assertThat(grid[Position(1, 3)]).isEqualTo(Cell.Letter('F', number = 5))
        assertThat(grid[Position(2, 2)]).isEqualTo(Cell.Letter('G', number = null))
    }

    @Test
    fun `clue knows its squares and label`() {
        val twoDown = PuzzleParser.parse(sample).downClues.single { it.number == 2 }

        assertThat(twoDown.label).isEqualTo("2 Down")
        assertThat(twoDown.text).isEqualTo("Kitchen or bedroom, for example")
        assertThat(twoDown.cells).containsExactly(
            Position(0, 1), Position(1, 1), Position(2, 1), Position(3, 1),
        ).inOrder()
    }

    @Test
    fun `ignores unknown fields from newer files`() {
        val withExtra = sample.replace("\"title\":", "\"futureField\": 42, \"title\":")

        assertThat(PuzzleParser.parse(withExtra).title).isEqualTo("Sample Mini")
    }

    @Test
    fun `rejects a newer schema version`() {
        assertRejected(sample.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"), "schema version 2")
    }

    @Test
    fun `rejects malformed json`() {
        assertRejected(sample.dropLast(5), "Not a valid puzzle file")
    }

    @Test
    fun `rejects a ragged grid`() {
        assertRejected(sample.replace("\"HOOF\",", "\"HOO\","), "row 1 has 3 squares")
    }

    @Test
    fun `rejects characters other than letters and blocks`() {
        assertRejected(sample.replace("\"YOGI\",", "\"YO.I\","), "contains '.'")
    }

    @Test
    fun `rejects an answer that does not match the grid`() {
        assertRejected(sample.replace("\"answer\": \"ROOM\"", "\"answer\": \"ROAM\""), "grid spells 'ROOM'")
    }

    @Test
    fun `rejects a missing clue`() {
        val withoutFiveDown = sample.lines().filterNot { "\"FIX\"" in it }.joinToString("\n")
            .replace(Regex(""",\s*]"""), "\n  ]") // drop the trailing comma left behind

        assertRejected(withoutFiveDown, "missing a clue for 5 DOWN")
    }

    @Test
    fun `rejects a clue with no matching slot`() {
        val withExtraClue = sample.replace(
            "\"clues\": [",
            "\"clues\": [ { \"number\": 9, \"direction\": \"ACROSS\", \"answer\": \"X\", \"clue\": \"c\", \"explanation\": \"e\" },",
        )

        assertRejected(withExtraClue, "clue for 9 ACROSS, but no answer starts there")
    }

    @Test
    fun `rejects a blank explanation`() {
        assertRejected(sample.replace("To fix something broken is to repair it.", " "), "5 DOWN has no explanation")
    }

    @Test
    fun `rejects an invalid date`() {
        assertRejected(sample.replace("2026-12-17", "2026-13-40"), "invalid date")
    }

    @Test
    fun `rejects a white square that is not part of any answer`() {
        // The A on the bottom row is surrounded by black squares and the grid edge.
        assertRejected(
            Json.encodeToString(TestPuzzles.fileFor("CAT", "###", "#A#")),
            "row 2, column 1 is not part of any answer",
        )
    }

    private fun assertRejected(json: String, expectedMessagePart: String) {
        val error = assertThrows(PuzzleFormatException::class.java) { PuzzleParser.parse(json) }
        assertThat(error).hasMessageThat().contains(expectedMessagePart)
    }
}
