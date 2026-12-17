package com.emd.crossworddaily.core.data.db

import com.emd.crossworddaily.core.puzzle.Cell
import com.emd.crossworddaily.core.puzzle.Grid
import com.emd.crossworddaily.core.puzzle.Position

/**
 * Converts per-square data to and from compact strings, one character per square in
 * row order. A 15×15 grid is 225 characters, small, readable while debugging, and
 * easy to check for corruption by length.
 */
internal object GridCodec {
    private const val EMPTY = '.'
    private const val BLOCK = '#'

    fun encodeEntries(grid: Grid, entries: Map<Position, Char>): String =
        grid.positions.joinToString("") { p ->
            when (grid[p]) {
                Cell.Block -> BLOCK.toString()
                is Cell.Letter -> (entries[p] ?: EMPTY).toString()
            }
        }

    /** Returns null if [text] doesn't fit [grid], e.g. because the puzzle has changed since saving. */
    fun decodeEntries(grid: Grid, text: String): Map<Position, Char>? {
        if (text.length != grid.positions.size) return null
        val entries = mutableMapOf<Position, Char>()
        grid.positions.forEachIndexed { i, p ->
            val ch = text[i]
            when (grid[p]) {
                Cell.Block -> if (ch != BLOCK) return null
                is Cell.Letter -> when (ch) {
                    EMPTY -> Unit
                    in 'A'..'Z' -> entries[p] = ch
                    else -> return null
                }
            }
        }
        return entries
    }

    fun encodeMask(grid: Grid, positions: Set<Position>): String =
        grid.positions.joinToString("") { if (it in positions) "1" else "0" }

    fun decodeMask(grid: Grid, text: String): Set<Position>? {
        if (text.length != grid.positions.size || text.any { it != '0' && it != '1' }) return null
        return grid.positions.filterIndexed { i, _ -> text[i] == '1' }.toSet()
    }
}
