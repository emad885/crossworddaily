package com.emd.crossworddaily.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.emd.crossworddaily.core.data.content.ContentVersionStore
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** The player's preferences. Defaults apply until the player changes something. */
data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** When typing, jump over squares that already have a letter. */
    val skipFilledSquares: Boolean = false,
    val showTimer: Boolean = true,
    val onboardingComplete: Boolean = false,
    /** Evening notification if today's puzzle hasn't been played. */
    val dailyReminder: Boolean = true,
)

interface SettingsRepository {
    val settings: Flow<Settings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setSkipFilledSquares(enabled: Boolean)
    suspend fun setShowTimer(enabled: Boolean)
    suspend fun setOnboardingComplete(complete: Boolean)
    suspend fun setDailyReminder(enabled: Boolean)
}

/**
 * Settings stored with DataStore: a small key-value file that is read and written
 * asynchronously, so it never blocks the UI. Also stores the imported bundle version.
 */
@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository, ContentVersionStore {

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val skipFilled = booleanPreferencesKey("skip_filled_squares")
        val showTimer = booleanPreferencesKey("show_timer")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val dailyReminder = booleanPreferencesKey("daily_reminder")
        val bundleVersion = stringPreferencesKey("imported_bundle_version")
    }

    private val preferences: Flow<Preferences> = dataStore.data.catch { e ->
        // A corrupt or unreadable file falls back to defaults instead of crashing.
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    override val settings: Flow<Settings> = preferences.map { p ->
        val defaults = Settings()
        Settings(
            themeMode = p[Keys.themeMode]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: defaults.themeMode,
            skipFilledSquares = p[Keys.skipFilled] ?: defaults.skipFilledSquares,
            showTimer = p[Keys.showTimer] ?: defaults.showTimer,
            onboardingComplete = p[Keys.onboardingComplete] ?: defaults.onboardingComplete,
            dailyReminder = p[Keys.dailyReminder] ?: defaults.dailyReminder,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) = set { it[Keys.themeMode] = mode.name }
    override suspend fun setSkipFilledSquares(enabled: Boolean) = set { it[Keys.skipFilled] = enabled }
    override suspend fun setShowTimer(enabled: Boolean) = set { it[Keys.showTimer] = enabled }
    override suspend fun setOnboardingComplete(complete: Boolean) = set { it[Keys.onboardingComplete] = complete }
    override suspend fun setDailyReminder(enabled: Boolean) = set { it[Keys.dailyReminder] = enabled }

    override suspend fun importedBundleVersion(): String? = preferences.first()[Keys.bundleVersion]
    override suspend fun setImportedBundleVersion(version: String) = set { it[Keys.bundleVersion] = version }

    private suspend fun set(block: (MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }
}
