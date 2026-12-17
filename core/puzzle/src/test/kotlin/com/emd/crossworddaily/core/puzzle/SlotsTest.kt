package com.emd.crossworddaily.core.puzzle

import com.emd.crossworddaily.core.puzzle.Direction.ACROSS
import com.emd.crossworddaily.core.puzzle.Direction.DOWN
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SlotsTest {

    @Test
    fun `numbers slots in standard crossword order`() {
        val slots = findSlots(listOf("TRY#", "HOOF", "YOGI", "#MAX"))

        assertThat(slots.map { "${it.number}${it.direction.name.first()}" })
            .containsExactly("1A", "1D", "2D", "3D", "4A", "5D", "6A", "7A")
            .inOrder()
    }

    @Test
    fun `slots cover the right squares`() {
        val slots = findSlots(listOf("TRY#", "HOOF", "YOGI", "#MAX"))

        val fiveDown = slots.single { it.number == 5 && it.direction == DOWN }
        assertThat(fiveDown.cells).containsExactly(Position(1, 3), Position(2, 3), Position(3, 3)).inOrder()

        val sevenAcross = slots.single { it.number == 7 && it.direction == ACROSS }
        assertThat(sevenAcross.cells).containsExactly(Position(3, 1), Position(3, 2), Position(3, 3)).inOrder()
    }

    @Test
    fun `single white squares between blocks are not slots`() {
        // The middle square is boxed in across, so it only belongs to a down slot.
        val slots = findSlots(listOf("#A#", "#B#", "#C#"))

        assertThat(slots).containsExactly(
            Slot(1, DOWN, listOf(Position(0, 1), Position(1, 1), Position(2, 1))),
        )
    }
}
