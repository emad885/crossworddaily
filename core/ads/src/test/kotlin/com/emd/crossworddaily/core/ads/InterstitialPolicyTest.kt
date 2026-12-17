package com.emd.crossworddaily.core.ads

import com.google.common.truth.Truth.assertThat
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource
import org.junit.Test

class InterstitialPolicyTest {
    private val time = TestTimeSource()
    private val policy = InterstitialPolicy(time)

    @Test
    fun `shows after every second solve at most`() {
        assertThat(policy.shouldShow()).isFalse()
        assertThat(policy.shouldShow()).isTrue()
        policy.onShown()
        time += 10.minutes
        assertThat(policy.shouldShow()).isFalse()
        assertThat(policy.shouldShow()).isTrue()
    }

    @Test
    fun `never twice within the minimum gap`() {
        policy.shouldShow()
        policy.shouldShow()
        policy.onShown()
        policy.shouldShow()
        assertThat(policy.shouldShow()).isFalse()
        time += 3.minutes
        assertThat(policy.shouldShow()).isTrue()
    }
}
