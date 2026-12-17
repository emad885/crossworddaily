package com.emd.crossworddaily.core.puzzle.fill

import com.emd.crossworddaily.core.puzzle.BLOCK_CHAR
import kotlin.random.Random

/**
 * Makes random black-square patterns that meet the publishing rules by construction:
 * 180° symmetric, every answer at least 3 letters (so every square is crossed both ways),
 * all white squares connected, and no answer longer than [maxWordLength].
 *
 * It adds symmetric pairs of black squares one at a time and keeps each pair only if
 * the grid is still valid, first breaking up answers that are too long, then adding
 * pairs at random until it reaches [targetBlocks] or runs out of legal places.
 */
class TemplateGenerator(private val random: Random) {

    fun generate(width: Int, height: Int, targetBlocks: Int, maxWordLength: Int): List<String>? {
        val blocks = Array(height) { BooleanArray(width) }
        var count = 0

        fun mirrorOf(r: Int, c: Int) = (height - 1 - r) to (width - 1 - c)

        fun tryPlace(r: Int, c: Int): Boolean {
            val (mr, mc) = mirrorOf(r, c)
            if (blocks[r][c] || blocks[mr][mc]) return false
            blocks[r][c] = true
            blocks[mr][mc] = true
            if (hasShortRuns(blocks) || !isConnected(blocks)) {
                blocks[r][c] = false
                blocks[mr][mc] = false
                return false
            }
            count += if (r == mr && c == mc) 1 else 2
            return true
        }

        // 1. Break up runs longer than allowed.
        var guard = 0
        while (true) {
            val tooLong = longRunSquares(blocks, maxWordLength)
            if (tooLong.isEmpty()) break
            if (++guard > 500) return null
            val (r, c) = tooLong.random(random)
            tryPlace(r, c)
        }

        // 2. Add random pairs up to the target.
        val squares = (0 until height).flatMap { r -> (0 until width).map { c -> r to c } }.shuffled(random)
        for ((r, c) in squares) {
            if (count >= targetBlocks) break
            tryPlace(r, c)
        }

        return blocks.map { row -> row.joinToString("") { if (it) BLOCK_CHAR.toString() else EMPTY.toString() } }
    }

    /** Lengths of every across and down run of white squares. */
    private fun runs(blocks: Array<BooleanArray>): Sequence<List<Pair<Int, Int>>> = sequence {
        val height = blocks.size
        val width = blocks[0].size
        for (r in 0 until height) yieldAll(splitRuns((0 until width).map { r to it }, blocks))
        for (c in 0 until width) yieldAll(splitRuns((0 until height).map { it to c }, blocks))
    }

    private fun splitRuns(line: List<Pair<Int, Int>>, blocks: Array<BooleanArray>): List<List<Pair<Int, Int>>> {
        val result = mutableListOf<List<Pair<Int, Int>>>()
        var current = mutableListOf<Pair<Int, Int>>()
        for (square in line) {
            if (blocks[square.first][square.second]) {
                if (current.isNotEmpty()) result += current
                current = mutableListOf()
            } else {
                current += square
            }
        }
        if (current.isNotEmpty()) result += current
        return result
    }

    private fun hasShortRuns(blocks: Array<BooleanArray>) = runs(blocks).any { it.size < 3 }

    private fun longRunSquares(blocks: Array<BooleanArray>, max: Int) =
        runs(blocks).filter { it.size > max }.flatten().toList()

    private fun isConnected(blocks: Array<BooleanArray>): Boolean {
        val white = blocks.indices.flatMap { r -> blocks[r].indices.filter { !blocks[r][it] }.map { r to it } }.toSet()
        if (white.isEmpty()) return false
        val reached = mutableSetOf(white.first())
        val queue = ArrayDeque(reached)
        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
                .filter { it in white && reached.add(it) }
                .forEach(queue::addLast)
        }
        return reached.size == white.size
    }
}
