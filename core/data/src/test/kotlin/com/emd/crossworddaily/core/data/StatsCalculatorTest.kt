package com.emd.crossworddaily.core.data

import com.emd.crossworddaily.core.data.model.Solve
import com.emd.crossworddaily.core.data.stats.StatsCalculator
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.Difficulty.EASY
import com.emd.crossworddaily.core.puzzle.Difficulty.HARD
import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Test

class StatsCalculatorTest {
    private val zone: ZoneId = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 20)

    /** A daily puzzle for [date], solved on [solvedOn] (defaults to the same day) at noon. */
    private fun solve(
        date: String?,
        solvedOn: String? = date,
        difficulty: Difficulty = EASY,
        millis: Long = 60_000,
        hints: Int = 0,
    ) = Solve(
        puzzleId = "$date-$difficulty-$solvedOn",
        date = date?.let(LocalDate::parse),
        difficulty = difficulty,
        completedAt = LocalDate.parse(solvedOn ?: "2026-12-01").atTime(12, 0).toInstant(ZoneOffset.UTC),
        elapsedMillis = millis,
        hintsUsed = hints,
    )

    @Test
    fun `no solves means no streak`() {
        val stats = StatsCalculator.calculate(emptyList(), today, zone)
        assertThat(stats.currentStreak).isEqualTo(0)
        assertThat(stats.bestStreak).isEqualTo(0)
        assertThat(stats.totalSolved).isEqualTo(0)
    }

    @Test
    fun `consecutive days up to today make the current streak`() {
        val stats = StatsCalculator.calculate(
            listOf(solve("2026-12-18"), solve("2026-12-19"), solve("2026-12-20")),
            today, zone,
        )
        assertThat(stats.currentStreak).isEqualTo(3)
    }

    @Test
    fun `the streak survives until today ends`() {
        val stats = StatsCalculator.calculate(listOf(solve("2026-12-18"), solve("2026-12-19")), today, zone)
        assertThat(stats.currentStreak).isEqualTo(2)
    }

    @Test
    fun `a missed day breaks the current streak but best streak remembers`() {
        val stats = StatsCalculator.calculate(
            listOf(solve("2026-12-10"), solve("2026-12-11"), solve("2026-12-12"), solve("2026-12-18")),
            today, zone,
        )
        assertThat(stats.currentStreak).isEqualTo(0)
        assertThat(stats.bestStreak).isEqualTo(3)
    }

    @Test
    fun `catching up on an old puzzle later doesn't count for streaks`() {
        val stats = StatsCalculator.calculate(
            listOf(solve("2026-12-19", solvedOn = "2026-12-20"), solve("2026-12-20")),
            today, zone,
        )
        assertThat(stats.currentStreak).isEqualTo(1)
        assertThat(stats.streakDays).containsExactly(LocalDate.of(2026, 12, 20))
    }

    @Test
    fun `several puzzles on one day count once`() {
        val stats = StatsCalculator.calculate(
            listOf(solve("2026-12-20", difficulty = EASY), solve("2026-12-20", difficulty = HARD)),
            today, zone,
        )
        assertThat(stats.currentStreak).isEqualTo(1)
        assertThat(stats.totalSolved).isEqualTo(2)
    }

    @Test
    fun `category puzzles count as solves but not for streaks`() {
        val stats = StatsCalculator.calculate(listOf(solve(null, solvedOn = "2026-12-20")), today, zone)
        assertThat(stats.totalSolved).isEqualTo(1)
        assertThat(stats.currentStreak).isEqualTo(0)
    }

    @Test
    fun `times and hints are summarised per difficulty`() {
        val stats = StatsCalculator.calculate(
            listOf(
                solve("2026-12-18", millis = 60_000, hints = 2),
                solve("2026-12-19", millis = 120_000, hints = 0),
                solve("2026-12-19", difficulty = HARD, millis = 900_000, hints = 1),
            ),
            today, zone,
        )
        assertThat(stats.byDifficulty.getValue(EASY).solved).isEqualTo(2)
        assertThat(stats.byDifficulty.getValue(EASY).averageMillis).isEqualTo(90_000)
        assertThat(stats.byDifficulty.getValue(EASY).bestMillis).isEqualTo(60_000)
        assertThat(stats.byDifficulty.getValue(Difficulty.MEDIUM).averageMillis).isNull()
        assertThat(stats.averageHints).isWithin(0.001).of(1.0)
    }
}
