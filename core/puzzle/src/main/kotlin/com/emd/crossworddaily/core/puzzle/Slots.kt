package com.emd.crossworddaily.core.puzzle

/** The character that marks a black square in the puzzle file's grid rows. */
const val BLOCK_CHAR = '#'

/** A run of two or more white squares in one direction: the place an answer goes. */
data class Slot(val number: Int, val direction: Direction, val cells: List<Position>)

/**
 * Finds every answer slot and numbers it the standard crossword way.
 *
 * Scan the grid row by row, left to right. A white square gets the next number if
 * it starts an across word (no white square to its left, one to its right) or a down
 * word (no white square above, one below). A square can start both, and then the
 * across and down clues share its number.
 *
 * Public so the puzzle generator lays out grids exactly the way the app reads them.
 * [rows] must be non-empty and rectangular; the parser checks this first.
 * Results are ordered by number, with across before down for a shared number.
 */
fun findSlots(rows: List<String>): List<Slot> {
    val height = rows.size
    val width = rows.first().length

    fun isWhite(row: Int, col: Int) =
        row in 0 until height && col in 0 until width && rows[row][col] != BLOCK_CHAR

    val slots = mutableListOf<Slot>()
    var nextNumber = 1
    for (row in 0 until height) {
        for (col in 0 until width) {
            if (!isWhite(row, col)) continue
            val startsAcross = !isWhite(row, col - 1) && isWhite(row, col + 1)
            val startsDown = !isWhite(row - 1, col) && isWhite(row + 1, col)
            if (!startsAcross && !startsDown) continue

            val number = nextNumber++
            if (startsAcross) {
                val cells = (col until width).takeWhile { isWhite(row, it) }.map { Position(row, it) }
                slots += Slot(number, Direction.ACROSS, cells)
            }
            if (startsDown) {
                val cells = (row until height).takeWhile { isWhite(it, col) }.map { Position(it, col) }
                slots += Slot(number, Direction.DOWN, cells)
            }
        }
    }
    return slots
}
