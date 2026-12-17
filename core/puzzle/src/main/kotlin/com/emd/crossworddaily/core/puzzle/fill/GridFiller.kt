package com.emd.crossworddaily.core.puzzle.fill

import com.emd.crossworddaily.core.puzzle.findSlots
import java.util.BitSet
import kotlin.random.Random

/**
 * Fills a black-square pattern with words from a [WordList].
 *
 * It is a backtracking search with two standard heuristics:
 *  - **Most constrained slot first.** At each step, fill the answer slot with the fewest
 *    fitting words. Dead ends show up immediately (a slot with zero options) instead of
 *    many steps later.
 *  - **Best words first.** Try words in order of commonness score (plus any [bonus]), with
 *    a little random noise so every run gives a different puzzle, and try at most
 *    [branchLimit] per slot.
 *
 * No word is used twice, nor two forms of one word (see [tooSimilar]). If the search takes
 * more than [maxSteps] steps it gives up and returns null; the caller then tries a new
 * pattern or seed.
 */
class GridFiller(
    private val words: WordList,
    private val minScore: Int,
    private val random: Random,
    private val maxSteps: Int = 50_000,
    private val branchLimit: Int = 30,
    private val scoreNoise: Int = 20,
    /** Extra score for particular words, e.g. a theme's words or words that already have clues. */
    private val bonus: (String) -> Int = { 0 },
) {
    private class OutOfSteps : RuntimeException(null, null, false, false)

    /** [template] rows use [EMPTY] for squares to fill and '#' for black squares. */
    fun fill(template: List<String>): List<String>? {
        val grid = template.map { it.toCharArray() }
        val slots = findSlots(template)
        val buckets = slots.map { words.bucket(it.cells.size) ?: return null }
        val placed = BooleanArray(slots.size)
        // Words already in the grid, per word length, as bits in that length's bucket.
        val used = slots.map { it.cells.size }.distinct().associateWith { BitSet() }
        val usedWords = mutableListOf<String>()
        var steps = 0

        fun options(slot: Int): BitSet {
            val cells = slots[slot].cells
            val pattern = CharArray(cells.size) { grid[cells[it].row][cells[it].col] }
            return buckets[slot].matching(pattern, minScore).apply { andNot(used.getValue(cells.size)) }
        }

        fun search(): Boolean {
            if (++steps > maxSteps) throw OutOfSteps()

            // Pick the open slot with the fewest options.
            var best = -1
            var bestOptions = BitSet()
            for (s in slots.indices) {
                if (placed[s]) continue
                val options = options(s)
                val count = options.cardinality()
                if (count == 0) return false
                if (best == -1 || count < bestOptions.cardinality()) {
                    best = s
                    bestOptions = options
                }
            }
            if (best == -1) return true // every slot filled

            val bucket = buckets[best]
            val cells = slots[best].cells
            // Draw each word's random noise once, before sorting, so the order is consistent.
            val ordered = bestOptions.stream().toArray()
                .map { it to bucket.scores[it] + bonus(bucket.words[it]) + random.nextInt(scoreNoise + 1) }
                .sortedByDescending { it.second }
                .take(branchLimit)
                .map { it.first }

            for (index in ordered) {
                val word = bucket.words[index]
                if (usedWords.any { tooSimilar(it, word) }) continue
                val changed = cells.indices.filter { i ->
                    val p = cells[i]
                    (grid[p.row][p.col] == EMPTY).also { if (it) grid[p.row][p.col] = word[i] }
                }
                placed[best] = true
                used.getValue(word.length).set(index)
                usedWords += word
                if (search()) return true
                usedWords.removeAt(usedWords.lastIndex)
                used.getValue(word.length).clear(index)
                placed[best] = false
                changed.forEach { i -> grid[cells[i].row][cells[i].col] = EMPTY }
            }
            return false
        }

        return try {
            if (search()) grid.map { String(it) } else null
        } catch (_: OutOfSteps) {
            null
        }
    }
}
