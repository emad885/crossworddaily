package com.emd.crossworddaily.core.puzzle.fill

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WordListTest {

    private val words = WordList.parse(
        sequenceOf("# comment", "", "CAT;90", "COT;50", "DOG;100", "CUT;30", "ARSE;90"),
        blocked = setOf("ARSE"),
    )

    private fun WordList.match(pattern: String, minScore: Int = 0): List<String> {
        val bucket = bucket(pattern.length)!!
        val bits = bucket.matching(pattern.toCharArray(), minScore)
        return bits.stream().toArray().map { bucket.words[it] }
    }

    @Test
    fun `skips comments, blank lines and blocked words`() {
        assertThat(words.size).isEqualTo(4)
        assertThat(words.contains("ARSE")).isFalse()
        assertThat(words.bucket(4)).isNull()
    }

    @Test
    fun `finds words matching a pattern, most common first`() {
        assertThat(words.match("C.T")).containsExactly("CAT", "COT", "CUT").inOrder()
        assertThat(words.match("...")).containsExactly("DOG", "CAT", "COT", "CUT").inOrder()
        assertThat(words.match("D.G")).containsExactly("DOG")
        assertThat(words.match("X..")).isEmpty()
    }

    @Test
    fun `minimum score filters out rarer words`() {
        assertThat(words.match("C.T", minScore = 50)).containsExactly("CAT", "COT").inOrder()
    }
}
