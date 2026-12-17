package com.emd.crossworddaily.core.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import com.emd.crossworddaily.core.data.stats.StatsCalculator
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/**
 * Runs once a day in the evening. Shows a reminder only if reminders are on and the player
 * hasn't touched today's puzzles yet; mentions the streak when there is one to protect.
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val settings: SettingsRepository,
    private val puzzles: PuzzleRepository,
    private val clock: Clock,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val message = reminderMessage() ?: return Result.success()
        notify(applicationContext, message)
        return Result.success()
    }

    /** What to say, or null when no reminder is needed. Public for tests. */
    suspend fun reminderMessage(): String? {
        if (!settings.settings.first().dailyReminder) return null
        val today = LocalDate.now(clock)
        val todays = puzzles.observeLatestDaily(today).first().filter { it.date == today }
        if (todays.isEmpty() || todays.any { it.status != PuzzleStatus.NOT_STARTED }) return null
        val streak = StatsCalculator.calculate(puzzles.observeSolves().first(), today, clock.zone).currentStreak
        return if (streak > 0) {
            "Keep your $streak-day streak going – today's puzzles are waiting."
        } else {
            "Today's crosswords are ready. Fancy a quick Easy one?"
        }
    }

    companion object {
        const val CHANNEL_ID = "daily_reminder"
        private const val NOTIFICATION_ID = 1

        fun createChannel(context: Context) {
            val channel = NotificationChannel(CHANNEL_ID, "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "A reminder when you haven't played today's puzzle" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        fun notify(context: Context, message: String) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            createChannel(context)
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val tap = PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Crossword Daily")
                .setContentText(message)
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
