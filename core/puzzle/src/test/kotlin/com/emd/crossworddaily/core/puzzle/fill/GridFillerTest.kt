package com.emd.crossworddaily.core.puzzle.fill

import com.google.common.truth.Truth.assertThat
import kotlin.random.Random
import org.junit.Test

class GridFillerTest {

    // CAB/ORE/WET across with COW/ARE/BET down is the only fill of an open 3×3 from these.
    private val words = WordList.parse(
        sequenceOf("CAB;90", "ORE;90", "WET;90", "COW;90", "ARE;90", "BET;90", "ZZZ;90"),
    )

    @Test
    fun `fills an open grid`() {
        val rows = GridFiller(words, minScore = 0, random = Random(1)).fill(listOf("...", "...", "..."))

        assertThat(rows).isNotNull()
        val across = rows!!
        val down = (0..2).map { c -> across.joinToString("") { it[c].toString() } }
        assertThat((across + down).toSet()).containsExactly("CAB", "ORE", "WET", "COW", "ARE", "BET")
    }

    @Test
    fun `keeps black squares and pre-filled letters`() {
        val rows = GridFiller(words, minScore = 0, random = Random(1)).fill(listOf("C..", "...", "..."))

        assertThat(rows!!.first()).startsWith("C")
    }

    @Test
    fun `returns null when no fill exists`() {
        val tooStrict = GridFiller(words, minScore = 95, random = Random(1))

        assertThat(tooStrict.fill(listOf("...", "...", "..."))).isNull()
    }

    @Test
    fun `never uses a word twice`() {
        // A word square would reuse each word across and down; with no other words it must fail.
        val square = WordList.parse(sequenceOf("CAT;90", "ARE;90", "TEA;90"))

        assertThat(GridFiller(square, minScore = 0, random = Random(1)).fill(listOf("...", "...", "..."))).isNull()
    }
}
