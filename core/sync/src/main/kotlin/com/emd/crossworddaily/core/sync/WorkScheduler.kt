package com.emd.crossworddaily.core.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Schedules the background jobs. Safe to call on every launch: existing schedules are kept. */
@Singleton
class WorkScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    private val workManager get() = WorkManager.getInstance(context)

    fun scheduleAll(remindersEnabled: Boolean) {
        val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        // Check for new puzzles now (if online) and then about twice a day.
        workManager.enqueueUniqueWork(
            SYNC_NOW,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<FeedSyncWorker>()
                .setConstraints(network)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build(),
        )
        workManager.enqueueUniquePeriodicWork(
            SYNC_PERIODIC,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<FeedSyncWorker>(12, TimeUnit.HOURS).setConstraints(network).build(),
        )
        setReminders(remindersEnabled)
    }

    fun setReminders(enabled: Boolean) {
        if (!enabled) {
            workManager.cancelUniqueWork(REMINDER)
            return
        }
        workManager.enqueueUniquePeriodicWork(
            REMINDER,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delayUntil(REMINDER_TIME).toMillis(), TimeUnit.MILLISECONDS)
                .build(),
        )
    }

    /** Time from now until the next [time] of day. */
    internal fun delayUntil(time: LocalTime): Duration {
        val now = ZonedDateTime.now(clock)
        var next = now.with(time)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    companion object {
        const val SYNC_NOW = "feed-sync-now"
        const val SYNC_PERIODIC = "feed-sync"
        const val REMINDER = "daily-reminder"
        val REMINDER_TIME: LocalTime = LocalTime.of(19, 0)
    }
}
