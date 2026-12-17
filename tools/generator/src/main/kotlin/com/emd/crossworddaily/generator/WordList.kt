package com.emd.crossworddaily.generator

import java.io.File
import java.util.BitSet

/** The character for a square the filler hasn't decided yet. */
const val EMPTY = '.'

/**
 * Every allowed answer word with its commonness score (25–100, higher = more common),
 * indexed so the filler can quickly ask "which words fit _ O _ S?".
 *
 * Words are grouped by length. Within a group they are sorted most-common first, so
 * "words with score ≥ N" is always the first k words of the group.
 */
class WordList(entries: Map<String, Int>) {

    /** All words of one length, plus a lookup from (position, letter) to the words that have it. */
    class Bucket(val words: List<String>, val scores: IntArray) {
        private val length = words.first().length

        // byLetter[i][c] has bit w set when words[w] has letter 'A'+c at position i.
        private val byLetter = Array(length) { Array(26) { BitSet(words.size) } }

        init {
            words.forEachIndexed { w, word ->
                word.forEachIndexed { i, ch -> byLetter[i][ch - 'A'].set(w) }
            }
        }

        /**
         * The words that fit [pattern] (letters, with [EMPTY] for unknown squares) and score at
         * least [minScore], as a set of indexes into [words].
         */
        fun matching(pattern: CharArray, minScore: Int): BitSet {
            val result = BitSet(words.size)
            result.set(0, scores.count { it >= minScore }) // sorted by score, so a prefix
            pattern.forEachIndexed { i, ch ->
                if (ch != EMPTY) result.and(byLetter[i][ch - 'A'])
            }
            return result
        }
    }

    private val buckets: Map<Int, Bucket> = entries.entries
        .groupBy { it.key.length }
        .mapValues { (_, group) ->
            val sorted = group.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            Bucket(sorted.map { it.key }, sorted.map { it.value }.toIntArray())
        }

    val size: Int = entries.size

    /** All words of [length], or null if there are none. */
    fun bucket(length: Int): Bucket? = buckets[length]

    fun contains(word: String): Boolean = buckets[word.length]?.words?.contains(word) == true

    companion object {
        private val WORD = Regex("[A-Z]{3,15}")

        /**
         * Reads `WORD;score` lines (blank lines and `#` comments skipped) and drops any word
         * in [blocked].
         */
        fun parse(lines: Sequence<String>, blocked: Set<String> = emptySet(), extra: Map<String, Int> = emptyMap()): WordList {
            val entries = extra.filterKeys { it !in blocked }.toMutableMap()
            lines.map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .forEach { line ->
                    val (word, score) = line.split(';').also {
                        require(it.size == 2) { "Bad word list line: '$line'" }
                    }
                    val upper = word.uppercase()
                    require(WORD.matches(upper)) { "Bad word '$word'" }
                    if (upper !in blocked) entries[upper] = score.toInt()
                }
            return WordList(entries)
        }

        /** [extra] adds words (with scores) that aren't in the file, e.g. theme words. */
        fun load(file: File, blocked: Set<String>, extra: Map<String, Int> = emptyMap()): WordList =
            file.useLines { parse(it, blocked, extra) }

        /** Reads one-word-per-line lists such as blocked.txt, uppercased. */
        fun readWordSet(vararg files: File): Set<String> = files
            .filter { it.exists() }
            .flatMap { it.readLines() }
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toSet()
    }
}
