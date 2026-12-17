package com.emd.crossworddaily.core.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.data.model.Solve
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.data.testing.FakePuzzleRepository
import com.emd.crossworddaily.core.data.testing.FakeSettingsRepository
import com.emd.crossworddaily.core.data.testing.TestClock
import com.emd.crossworddaily.core.data.testing.summary
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReminderTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val puzzles = FakePuzzleRepository()
    private val settings = FakeSettingsRepository()
    private val clock = TestClock(Instant.parse("2026-12-18T19:00:00Z"))

    private fun worker(): ReminderWorker = TestListenableWorkerBuilder<ReminderWorker>(context)
        .setWorkerFactory(object : WorkerFactory() {
            override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters): ListenableWorker =
                ReminderWorker(appContext, workerParameters, settings, puzzles, clock)
        })
        .build()

    @Test
    fun `reminds when today's puzzles are untouched`() = runTest {
        puzzles.summaries.value = listOf(summary("e", "2026-12-18"), summary("m", "2026-12-18", Difficulty.MEDIUM))
        assertThat(worker().reminderMessage()).contains("Today's crosswords are ready")
    }

    @Test
    fun `mentions the streak when there is one`() = runTest {
        puzzles.summaries.value = listOf(summary("e", "2026-12-18"))
        puzzles.solves.value = listOf(
            Solve("y", LocalDate.of(2026, 12, 17), Difficulty.EASY, Instant.parse("2026-12-17T10:00:00Z"), 1, 0),
        )
        assertThat(worker().reminderMessage()).contains("1-day streak")
    }

    @Test
    fun `stays quiet once the player has started, or if reminders are off, or no puzzle today`() = runTest {
        puzzles.summaries.value = listOf(summary("e", "2026-12-18", status = PuzzleStatus.IN_PROGRESS))
        assertThat(worker().reminderMessage()).isNull()

        puzzles.summaries.value = listOf(summary("old", "2026-12-17"))
        assertThat(worker().reminderMessage()).isNull()

        puzzles.summaries.value = listOf(summary("e", "2026-12-18"))
        settings.state.value = Settings(dailyReminder = false)
        assertThat(worker().reminderMessage()).isNull()
    }

    @Test
    fun `worker succeeds`() = runTest {
        assertThat(worker().doWork()).isEqualTo(ListenableWorker.Result.success())
    }

    @Test
    fun `reminder delay counts to the next 7pm`() {
        val scheduler = WorkScheduler(context, TestClock(Instant.parse("2026-12-18T18:30:00Z")))
        assertThat(scheduler.delayUntil(LocalTime.of(19, 0))).isEqualTo(Duration.ofMinutes(30))
        val late = WorkScheduler(context, TestClock(Instant.parse("2026-12-18T20:00:00Z")))
        assertThat(late.delayUntil(LocalTime.of(19, 0))).isEqualTo(Duration.ofHours(23))
    }
}
