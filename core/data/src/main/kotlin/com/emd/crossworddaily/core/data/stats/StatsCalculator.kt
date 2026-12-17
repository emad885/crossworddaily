package com.emd.crossworddaily.core.data.stats

import com.emd.crossworddaily.core.data.model.Solve
import com.emd.crossworddaily.core.puzzle.Difficulty
import java.time.LocalDate
import java.time.ZoneId

data class DifficultyStats(val solved: Int, val averageMillis: Long?, val bestMillis: Long?)

data class Stats(
    /** Days in a row, up to today, with a daily puzzle solved on its own day. */
    val currentStreak: Int,
    val bestStreak: Int,
    val totalSolved: Int,
    val byDifficulty: Map<Difficulty, DifficultyStats>,
    /** Average hints per solved puzzle. */
    val averageHints: Double,
    /** Days that count towards streaks, for the calendar. */
    val streakDays: Set<LocalDate>,
)

/**
 * Turns solve records into statistics. Pure logic, no Android, fully unit-tested.
 *
 * **Streak rule:** a day counts when at least one daily puzzle dated that day was solved
 * on that same day (in the player's time zone). Today not being solved *yet* doesn't break
 * the streak: it is still alive until today ends. Hints don't affect streaks.
 */
object StatsCalculator {
    fun calculate(solves: List<Solve>, today: LocalDate, zone: ZoneId): Stats {
        val streakDays = solves
            .filter { it.date != null && it.completedAt.atZone(zone).toLocalDate() == it.date }
            .mapNotNull { it.date }
            .toSet()

        var current = 0
        var day = if (today in streakDays) today else today.minusDays(1)
        while (day in streakDays) {
            current++
            day = day.minusDays(1)
        }

        var best = 0
        var run = 0
        var previous: LocalDate? = null
        for (d in streakDays.sorted()) {
            run = if (previous != null && previous.plusDays(1) == d) run + 1 else 1
            best = maxOf(best, run)
            previous = d
        }

        val byDifficulty = Difficulty.entries.associateWith { difficulty ->
            val times = solves.filter { it.difficulty == difficulty }.map { it.elapsedMillis }
            DifficultyStats(
                solved = times.size,
                averageMillis = times.takeIf { it.isNotEmpty() }?.average()?.toLong(),
                bestMillis = times.minOrNull(),
            )
        }

        return Stats(
            currentStreak = current,
            bestStreak = best,
            totalSolved = solves.size,
            byDifficulty = byDifficulty,
            averageHints = if (solves.isEmpty()) 0.0 else solves.sumOf { it.hintsUsed }.toDouble() / solves.size,
            streakDays = streakDays,
        )
    }
}
