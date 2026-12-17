package com.emd.crossworddaily.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.emd.crossworddaily.core.data.settings.DataStoreSettingsRepository
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.data.settings.ThemeMode
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val repository = DataStoreSettingsRepository(
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            tmp.newFile("settings.preferences_pb").also { it.delete() }
        },
    )

    @Test
    fun `defaults apply until something is changed`() = scope.runTest {
        assertThat(repository.settings.first()).isEqualTo(Settings())
    }

    @Test
    fun `changes are stored`() = scope.runTest {
        repository.setThemeMode(ThemeMode.DARK)
        repository.setSkipFilledSquares(true)
        repository.setShowTimer(false)
        repository.setOnboardingComplete(true)

        assertThat(repository.settings.first()).isEqualTo(
            Settings(themeMode = ThemeMode.DARK, skipFilledSquares = true, showTimer = false, onboardingComplete = true),
        )
    }

    @Test
    fun `bundle version is remembered`() = scope.runTest {
        assertThat(repository.importedBundleVersion()).isNull()
        repository.setImportedBundleVersion("abc123")
        assertThat(repository.importedBundleVersion()).isEqualTo("abc123")
    }
}
