package com.emd.crossworddaily.generator

import com.emd.crossworddaily.core.puzzle.fill.WordList
import com.emd.crossworddaily.core.puzzle.fill.tooSimilar
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.PuzzleValidator
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test

/**
 * End to end with the real word list: generate a grid, give every answer a placeholder
 * clue, and check the result is a publishable puzzle.
 */
class GeneratorIntegrationTest {

    private val data = File("data") // tests run from tools/generator/
    private val blocked = WordList.readWordSet(File(data, "blocked.txt"), File(data, "blocked-extra.txt"))
    private val words = WordList.load(File(data, "words.txt"), blocked)
    private val generator = PuzzleGenerator(words)

    private fun generateAndAssemble(difficulty: Difficulty, seed: Long) {
        val spec = GridSpec.of(difficulty)
        val rows = generator.generateGrid(difficulty, seed)
        assertThat(rows).isNotNull()
        assertThat(rows!!).hasSize(spec.size)

        val draft = generator.draft("test", "Test", null, difficulty, rows)
        val bank = ClueBank(draft.clues.map { ClueBankEntry(it.answer, difficulty, "Clue", "Explanation", reviewed = true) })
        val result = Assembler(bank, PuzzleValidator(blockedWords = blocked)).assemble(draft)

        assertThat(result).isInstanceOf(Assembler.Result.Ready::class.java)
        val answers = (result as Assembler.Result.Ready).puzzle.clues.map { it.answer }
        for (i in answers.indices) for (j in i + 1 until answers.size) {
            assertThat(tooSimilar(answers[i], answers[j])).isFalse()
        }
        answers.forEach { assertThat(words.contains(it)).isTrue() }
    }

    @Test
    fun `generates publishable easy puzzles`() {
        for (seed in 1L..5L) generateAndAssemble(Difficulty.EASY, seed)
    }

    @Test
    fun `generates publishable medium puzzles`() {
        for (seed in 1L..2L) generateAndAssemble(Difficulty.MEDIUM, seed)
    }

    @Test
    fun `generates a publishable hard puzzle`() {
        generateAndAssemble(Difficulty.HARD, 1L)
    }

    @Test
    fun `missing clues are reported, not invented`() {
        val rows = generator.generateGrid(Difficulty.EASY, 1L)!!
        val draft = generator.draft("test", "Test", null, Difficulty.EASY, rows)

        val result = Assembler(ClueBank(emptyList()), PuzzleValidator()).assemble(draft)

        assertThat((result as Assembler.Result.MissingClues).answers).hasSize(draft.clues.size)
    }
}
