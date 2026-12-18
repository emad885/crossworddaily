package com.emd.crossworddaily

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.emd.crossworddaily.core.data.content.BundledPuzzleImporter
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import com.emd.crossworddaily.core.sync.WorkScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Application entry point. @HiltAndroidApp sets up dependency injection for the whole app.
 * It also gives WorkManager a Hilt-aware factory, so background workers get their
 * dependencies injected, schedules the background jobs and starts the bundled-puzzle import.
 */
@HiltAndroidApp
class CrosswordDailyApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var workScheduler: WorkScheduler
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var puzzleImporter: BundledPuzzleImporter

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Copy any new bundled puzzles in straight away, so the first screen rarely has to wait.
        appScope.launch { puzzleImporter.importIfNeeded() }
        appScope.launch {
            workScheduler.scheduleAll(remindersEnabled = settings.settings.first().dailyReminder)
        }
    }
}
