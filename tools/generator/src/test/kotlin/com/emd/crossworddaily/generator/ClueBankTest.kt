package com.emd.crossworddaily.generator

import com.emd.crossworddaily.core.puzzle.Difficulty.EASY
import com.emd.crossworddaily.core.puzzle.Difficulty.HARD
import com.emd.crossworddaily.core.puzzle.Difficulty.MEDIUM
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class ClueBankTest {

    private val bank = ClueBank.parse(
        sequenceOf(
            """{"answer":"HOOF","difficulty":"EASY","clue":"Horse's foot","explanation":"e","reviewed":true}""",
            """{"answer":"HOOF","difficulty":"HARD","clue":"Walk, informally","explanation":"e","reviewed":true}""",
            """{"answer":"YOGI","difficulty":"MEDIUM","clue":"Meditation master","explanation":"e","reviewed":false}""",
            """{"answer":"SCAR","difficulty":"EASY","clue":"Mark from a healed wound","explanation":"e","reviewed":true}""",
            """{"answer":"SCAR","difficulty":"EASY","clue":"Lion King villain","explanation":"e","reviewed":true,"category":"animals"}""",
            "",
            "# comment lines are allowed",
        ),
    )

    @Test
    fun `prefers a clue written for the puzzle's difficulty`() {
        assertThat(bank.pick("HOOF", HARD, allowUnreviewed = false)!!.clue).isEqualTo("Walk, informally")
        assertThat(bank.pick("hoof", EASY, allowUnreviewed = false)!!.clue).isEqualTo("Horse's foot")
    }

    @Test
    fun `falls back to an easier clue but never a harder one`() {
        assertThat(bank.pick("HOOF", MEDIUM, allowUnreviewed = false)!!.clue).isEqualTo("Horse's foot")
        assertThat(bank.pick("YOGI", EASY, allowUnreviewed = true)).isNull()
    }

    @Test
    fun `themed clues are used in their own pack only`() {
        assertThat(bank.pick("SCAR", EASY, allowUnreviewed = false, category = "animals")!!.clue).isEqualTo("Lion King villain")
        assertThat(bank.pick("SCAR", EASY, allowUnreviewed = false)!!.clue).isEqualTo("Mark from a healed wound")
        assertThat(bank.pick("SCAR", EASY, allowUnreviewed = false, category = "food")!!.clue).isEqualTo("Mark from a healed wound")
        // A pack without a themed clue for a word falls back to the general one.
        assertThat(bank.pick("HOOF", EASY, allowUnreviewed = false, category = "animals")!!.clue).isEqualTo("Horse's foot")
    }

    @Test
    fun `unreviewed clues are used only when allowed`() {
        assertThat(bank.pick("YOGI", MEDIUM, allowUnreviewed = false)).isNull()
        assertThat(bank.pick("YOGI", MEDIUM, allowUnreviewed = true)).isNotNull()
    }

    @Test
    fun `reports the line number of a bad entry`() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            ClueBank.parse(sequenceOf("", """{"answer":"X"}"""))
        }
        assertThat(error).hasMessageThat().contains("line 2")
    }
}
