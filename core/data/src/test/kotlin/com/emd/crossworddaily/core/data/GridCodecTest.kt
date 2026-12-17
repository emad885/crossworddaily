package com.emd.crossworddaily.core.data

import com.emd.crossworddaily.core.data.db.GridCodec
import com.emd.crossworddaily.core.puzzle.Position
import com.emd.crossworddaily.core.puzzle.TestPuzzles
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GridCodecTest {
    private val grid = TestPuzzles.sample.grid // TRY# / HOOF / YOGI / #MAX

    @Test
    fun `entries round-trip through text`() {
        val entries = mapOf(Position(0, 0) to 'T', Position(3, 3) to 'X')

        val text = GridCodec.encodeEntries(grid, entries)

        assertThat(text).isEqualTo("T..#" + "...." + "...." + "#..X")
        assertThat(GridCodec.decodeEntries(grid, text)).isEqualTo(entries)
    }

    @Test
    fun `text that does not fit the grid is rejected`() {
        assertThat(GridCodec.decodeEntries(grid, "T..#")).isNull() // wrong length
        assertThat(GridCodec.decodeEntries(grid, "T...".repeat(4))).isNull() // letter where a block is
        assertThat(GridCodec.decodeEntries(grid, "t..#" + "...." + "...." + "#..X")).isNull() // lowercase
    }

    @Test
    fun `masks round-trip through text`() {
        val revealed = setOf(Position(1, 2), Position(2, 0))

        val text = GridCodec.encodeMask(grid, revealed)

        assertThat(text).isEqualTo("0000" + "0010" + "1000" + "0000")
        assertThat(GridCodec.decodeMask(grid, text)).isEqualTo(revealed)
        assertThat(GridCodec.decodeMask(grid, "01")).isNull()
    }
}
