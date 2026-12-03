package com.aionfy.app.domain

import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.HabitFrequencyType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object HabitStreakCalculator {

    private const val MAX_LOOKBACK_DAYS = 3650

    /** Returns true if ISO dayOfWeekValue (1 = Monday .. 7 = Sunday) is enabled in [daysMask]. */
    fun isDayScheduled(daysMask: Int, dayOfWeekValue: Int): Boolean {
        val bit = 1 shl (dayOfWeekValue - 1)
        return (daysMask and bit) != 0
    }

    /** Returns Monday..Sunday epochDays for the ISO week containing [todayEpochDay]. */
    fun weekDaysFor(todayEpochDay: Long): List<Long> {
        val monday = LocalDate.ofEpochDay(todayEpochDay)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toEpochDay()
        return (0L..6L).map { monday + it }
    }

    /**
     * Calculates the current streak:
     * - DAILY: consecutive days up to today (or yesterday if today is still pending).
     * - SPECIFIC_DAYS: consecutive scheduled days, skipping unscheduled rest days.
     * - X_PER_WEEK: consecutive ISO weeks meeting [HabitEntity.targetPerWeek].
     */
    fun calculateCurrentStreak(
        habit: HabitEntity,
        completedEpochDays: Set<Long>,
        todayEpochDay: Long
    ): Int {
        if (completedEpochDays.isEmpty()) return 0

        return when (habit.frequencyType) {
            HabitFrequencyType.DAILY -> calculateDailyStreak(completedEpochDays, todayEpochDay)
            HabitFrequencyType.SPECIFIC_DAYS ->
                calculateSpecificDaysStreak(habit.daysMask, completedEpochDays, todayEpochDay)
            HabitFrequencyType.X_PER_WEEK ->
                calculateWeeklyStreak(habit.targetPerWeek, completedEpochDays, todayEpochDay)
        }
    }

    private fun calculateDailyStreak(completedEpochDays: Set<Long>, todayEpochDay: Long): Int {
        var cursor = if (todayEpochDay in completedEpochDays) todayEpochDay else todayEpochDay - 1
        var streak = 0
        while (cursor in completedEpochDays && streak < MAX_LOOKBACK_DAYS) {
            streak++
            cursor--
        }
        return streak
    }

    private fun calculateSpecificDaysStreak(
        daysMask: Int,
        completedEpochDays: Set<Long>,
        todayEpochDay: Long
    ): Int {
        if (daysMask == 0) return 0
        var streak = 0
        var cursor = todayEpochDay

        // Today is still open if scheduled and not yet completed
        if (todayEpochDay in completedEpochDays) {
            streak++
        }
        cursor--

        var checked = 0
        while (checked < MAX_LOOKBACK_DAYS) {
            val dow = LocalDate.ofEpochDay(cursor).dayOfWeek.value
            val scheduled = isDayScheduled(daysMask, dow)
            val completed = cursor in completedEpochDays
            if (scheduled) {
                if (completed) {
                    streak++
                } else {
                    break
                }
            } else if (completed) {
                streak++
            }
            cursor--
            checked++
        }
        return streak
    }

    private fun calculateWeeklyStreak(
        targetPerWeek: Int,
        completedEpochDays: Set<Long>,
        todayEpochDay: Long
    ): Int {
        val target = targetPerWeek.coerceAtLeast(1)
        val countsByWeekStart = mutableMapOf<Long, Int>()
        for (day in completedEpochDays) {
            val weekStart = LocalDate.ofEpochDay(day)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .toEpochDay()
            countsByWeekStart[weekStart] = (countsByWeekStart[weekStart] ?: 0) + 1
        }

        val currentWeekStart = LocalDate.ofEpochDay(todayEpochDay)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toEpochDay()

        var streakWeeks = 0
        var weekCursor = if ((countsByWeekStart[currentWeekStart] ?: 0) >= target) {
            currentWeekStart
        } else {
            currentWeekStart - 7L
        }

        while ((countsByWeekStart[weekCursor] ?: 0) >= target && streakWeeks < 520) {
            streakWeeks++
            weekCursor -= 7L
        }
        return streakWeeks
    }
}
