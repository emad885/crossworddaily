package com.emd.crossworddaily.core.puzzle

import com.emd.crossworddaily.core.puzzle.ValidationIssue.Rule
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PuzzleValidatorTest {

    private val validator = PuzzleValidator()

    private fun rulesBroken(puzzle: Puzzle, validator: PuzzleValidator = this.validator) =
        validator.validate(puzzle).map { it.rule }.toSet()

    @Test
    fun `sample puzzle passes every rule`() {
        assertThat(validator.validate(TestPuzzles.sample)).isEmpty()
    }

    @Test
    fun `flags answers shorter than three letters`() {
        val issues = validator.validate(TestPuzzles.fromRows("AB", "CD"))

        assertThat(issues.filter { it.rule == Rule.MIN_LENGTH }).hasSize(4)
        assertThat(issues.first().message).isEqualTo("1 Across (AB) is shorter than 3 letters")
    }

    @Test
    fun `flags squares that belong to only one answer`() {
        assertThat(rulesBroken(TestPuzzles.fromRows("CAT"))).contains(Rule.UNCHECKED_SQUARE)
    }

    @Test
    fun `flags a grid that is not rotationally symmetric`() {
        assertThat(rulesBroken(TestPuzzles.fromRows("ABC", "DEF", "GH#"))).contains(Rule.SYMMETRY)
    }

    @Test
    fun `flags white squares cut off from the rest`() {
        val issues = validator.validate(TestPuzzles.fromRows("CAT#DOG"))

        assertThat(issues.single { it.rule == Rule.CONNECTIVITY }.message)
            .isEqualTo("3 white squares are cut off from the rest of the grid")
    }

    @Test
    fun `flags repeated answers`() {
        // A word square: every answer appears both across and down.
        val issues = validator.validate(TestPuzzles.fromRows("CAT", "ARE", "TEA"))

        assertThat(issues.filter { it.rule == Rule.DUPLICATE_ANSWER }.map { it.message }).containsExactly(
            "CAT appears 2 times (1 Across, 1 Down)",
            "ARE appears 2 times (4 Across, 2 Down)",
            "TEA appears 2 times (5 Across, 3 Down)",
        )
    }

    @Test
    fun `flags blocked words, ignoring case`() {
        val strict = PuzzleValidator(blockedWords = setOf("max"))

        assertThat(strict.validate(TestPuzzles.sample).map { it.message })
            .containsExactly("7 Across (MAX) is a blocked word")
    }
}
