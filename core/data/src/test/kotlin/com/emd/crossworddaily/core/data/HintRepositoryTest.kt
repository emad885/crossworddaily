package com.emd.crossworddaily.core.data

import com.emd.crossworddaily.core.data.testing.TestClock
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HintRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val dataStore by lazy {
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            tmp.newFile("prefs.preferences_pb").also { it.delete() }
        }
    }
    private val clock = TestClock(Instant.parse("2026-12-18T09:00:00Z"))
    private val premium by lazy { DataStorePremiumRepository(dataStore) }
    private val hints by lazy { DataStoreHintRepository(dataStore, premium, clock) }

    @Test
    fun `new players start with the daily free hints`() = scope.runTest {
        assertThat(hints.balance.first()).isEqualTo(HintBalance(tokens = 3, unlimited = false))
    }

    @Test
    fun `spending stops when tokens run out`() = scope.runTest {
        assertThat(hints.spend(2)).isTrue()
        assertThat(hints.spend(2)).isFalse()
        assertThat(hints.spend(1)).isTrue()
        assertThat(hints.balance.first().tokens).isEqualTo(0)
    }

    @Test
    fun `tokens top up to the daily amount the next day, without piling up`() = scope.runTest {
        hints.spend(3)
        clock.now = Instant.parse("2026-12-19T09:00:00Z")
        assertThat(hints.balance.first().tokens).isEqualTo(3)

        hints.grant(4) // 7 today
        clock.now = Instant.parse("2026-12-20T09:00:00Z")
        assertThat(hints.balance.first().tokens).isEqualTo(7) // top-up never reduces
    }

    @Test
    fun `rewarded tokens add to the balance`() = scope.runTest {
        hints.grant(2)
        assertThat(hints.balance.first().tokens).isEqualTo(5)
    }

    @Test
    fun `premium players have unlimited hints`() = scope.runTest {
        premium.setPremium(true)
        repeat(10) { assertThat(hints.spend(2)).isTrue() }
        assertThat(hints.balance.first().unlimited).isTrue()
    }
}
