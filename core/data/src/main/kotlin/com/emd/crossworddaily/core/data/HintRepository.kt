package com.emd.crossworddaily.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Whether the player has bought Premium (no ads, unlimited hints). The billing module
 * verifies purchases with Google Play and records the result here; everything else
 * only reads it, so the app works offline with the last known answer.
 */
interface PremiumRepository {
    val isPremium: Flow<Boolean>
    suspend fun setPremium(premium: Boolean)
}

/** How many reveal hints the player can use right now. */
data class HintBalance(val tokens: Int, val unlimited: Boolean) {
    fun canAfford(cost: Int) = unlimited || tokens >= cost
}

/**
 * Hint tokens for reveals. Free players get [DAILY_FREE] each day (topped up, not added:
 * unused tokens don't pile up beyond that) and can earn more from rewarded ads.
 * Premium players have unlimited hints. Checking answers is always free.
 */
interface HintRepository {
    val balance: Flow<HintBalance>

    /** Spends [cost] tokens. Returns false, spending nothing, if the player can't afford it. */
    suspend fun spend(cost: Int): Boolean

    /** Adds tokens, e.g. after a rewarded ad. */
    suspend fun grant(tokens: Int)

    companion object {
        const val DAILY_FREE = 3
        const val REVEAL_SQUARE_COST = 1
        const val REVEAL_WORD_COST = 2
        const val REWARDED_AD_TOKENS = 2
    }
}

@Singleton
class DataStorePremiumRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : PremiumRepository {
    private val key = booleanPreferencesKey("premium")
    override val isPremium: Flow<Boolean> = dataStore.data.map { it[key] ?: false }
    override suspend fun setPremium(premium: Boolean) {
        dataStore.edit { it[key] = premium }
    }
}

@Singleton
class DataStoreHintRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val premium: PremiumRepository,
    private val clock: Clock,
) : HintRepository {
    private val tokensKey = intPreferencesKey("hint_tokens")
    private val refillDayKey = stringPreferencesKey("hint_refill_day")

    private fun today() = LocalDate.now(clock).toString()

    /** Tokens after today's top-up (computed on read; written on the next change). */
    private fun tokensIn(prefs: Preferences): Int {
        val stored = prefs[tokensKey] ?: 0
        return if (prefs[refillDayKey] == today()) stored else maxOf(stored, HintRepository.DAILY_FREE)
    }

    override val balance: Flow<HintBalance> =
        combine(dataStore.data, premium.isPremium) { prefs, isPremium -> HintBalance(tokensIn(prefs), isPremium) }

    override suspend fun spend(cost: Int): Boolean {
        if (premium.isPremium.first()) return true
        var spent = false
        dataStore.edit { prefs ->
            val tokens = tokensIn(prefs)
            if (tokens >= cost) {
                prefs[tokensKey] = tokens - cost
                prefs[refillDayKey] = today()
                spent = true
            }
        }
        return spent
    }

    override suspend fun grant(tokens: Int) {
        dataStore.edit { prefs ->
            prefs[tokensKey] = tokensIn(prefs) + tokens
            prefs[refillDayKey] = today()
        }
    }
}
