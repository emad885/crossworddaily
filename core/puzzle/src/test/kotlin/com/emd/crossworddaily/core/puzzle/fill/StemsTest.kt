package com.emd.crossworddaily.core.puzzle.fill

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class StemsTest {
    @Test
    fun `different forms of a word share a stem`() {
        assertThat(stemOf("RISKS")).isEqualTo(stemOf("RISK"))
        assertThat(stemOf("EATEN")).isEqualTo(stemOf("EAT"))
        assertThat(stemOf("JUMPING")).isEqualTo(stemOf("JUMPED"))
        assertThat(stemOf("BERRIES")).isEqualTo("BERRY")
    }

    @Test
    fun `short words are left alone`() {
        assertThat(stemOf("BUS")).isEqualTo("BUS")
        assertThat(stemOf("RED")).isEqualTo("RED")
    }

    @Test
    fun `unrelated words keep different stems`() {
        assertThat(stemOf("TEAMS")).isNotEqualTo(stemOf("TEST"))
    }

    @Test
    fun `answers containing another 4+ letter answer are too similar`() {
        assertThat(tooSimilar("FRESCO", "ALFRESCO")).isTrue()
        assertThat(tooSimilar("ERASER", "ERASE")).isTrue()
        assertThat(tooSimilar("RISK", "RISKS")).isTrue()
    }

    @Test
    fun `short words inside longer ones are fine`() {
        assertThat(tooSimilar("TEA", "STEAM")).isFalse()
        assertThat(tooSimilar("DATA", "TEST")).isFalse()
    }
}
