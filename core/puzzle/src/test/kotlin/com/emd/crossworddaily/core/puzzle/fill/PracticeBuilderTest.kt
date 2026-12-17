package com.emd.crossworddaily.core.puzzle.fill

import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.PuzzleParser
import com.emd.crossworddaily.core.puzzle.PuzzleValidator
import com.google.common.truth.Truth.assertThat
import java.io.File
import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test

class PracticeBuilderTest {

    /** The real clue bank (general clues only, as the app bundles it). */
    private val bank: List<BankClue> by lazy {
        val json = Json { ignoreUnknownKeys = true }
        File("../../content/clues/bank.jsonl").readLines()
            .filter { it.isNotBlank() }
            .filter { json.parseToJsonElement(it).jsonObject["category"]?.jsonPrimitive?.content == null }
            .map { json.decodeFromString<BankClue>(it) }
    }

    @Test
    fun `builds valid, fully clued puzzles from the real bank`() {
        val builder = PracticeBuilder(bank)
        for (difficulty in listOf(Difficulty.EASY, Difficulty.MEDIUM)) {
            repeat(10) { n ->
                val started = System.currentTimeMillis()
                val file = builder.build(difficulty, Random(n), id = "practice-$n", title = "Practice")
                val took = System.currentTimeMillis() - started
                assertThat(file).isNotNull()
                val puzzle = PuzzleParser.parse(PracticeBuilder.json.encodeToString(file!!))
                assertThat(PuzzleValidator().validate(puzzle)).isEmpty()
                assertThat(file.clues.all { it.clue.isNotBlank() && it.explanation.isNotBlank() }).isTrue()
                println("$difficulty #$n: ${took} ms, ${file.grid.size}x${file.grid.size}")
            }
        }
    }

    @Test
    fun `uses the clue for the puzzle's difficulty, never a harder one`() {
        val clues = listOf(
            BankClue("CAT", Difficulty.EASY, "Pet that purrs", "x"),
            BankClue("CAT", Difficulty.HARD, "Tom, say", "x"),
            BankClue("ZZZ", Difficulty.HARD, "Snoring sound", "x"),
        )
        val builder = PracticeBuilder(clues)
        assertThat(builder.vocabularySize(Difficulty.EASY)).isEqualTo(1)
        assertThat(builder.vocabularySize(Difficulty.HARD)).isEqualTo(2)
    }

    @Test
    fun `blocked words are left out`() {
        val builder = PracticeBuilder(listOf(BankClue("CAT", Difficulty.EASY, "Pet", "x")), blockedWords = setOf("CAT"))
        assertThat(builder.vocabularySize(Difficulty.EASY)).isEqualTo(0)
    }
}
