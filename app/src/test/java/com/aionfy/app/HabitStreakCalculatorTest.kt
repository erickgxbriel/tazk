package com.aionfy.app

import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.HabitFrequencyType
import com.aionfy.app.domain.HabitStreakCalculator
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitStreakCalculatorTest {

    @Test
    fun `daily streak counts today and consecutive previous days`() {
        val today = LocalDate.of(2026, 12, 2).toEpochDay()
        val habit = HabitEntity(id = 1, name = "Meditar", frequencyType = HabitFrequencyType.DAILY)
        val logs = setOf(today, today - 1, today - 2, today - 4)

        assertEquals(3, HabitStreakCalculator.calculateCurrentStreak(habit, logs, today))
    }

    @Test
    fun `daily streak preserves active streak from yesterday when today is pending`() {
        val today = LocalDate.of(2026, 12, 2).toEpochDay()
        val habit = HabitEntity(id = 1, name = "Ler", frequencyType = HabitFrequencyType.DAILY)
        val logs = setOf(today - 1, today - 2)

        assertEquals(2, HabitStreakCalculator.calculateCurrentStreak(habit, logs, today))
    }

    @Test
    fun `specific days streak skips unscheduled rest days without breaking`() {
        // 2026-12-02 is Wednesday (ISO 3). Schedule Mon(0), Wed(2), Fri(4) => 0b0010101 = 21
        val wednesday = LocalDate.of(2026, 12, 2).toEpochDay()
        val monday = LocalDate.of(2026, 11, 30).toEpochDay()
        val prevFriday = LocalDate.of(2026, 11, 27).toEpochDay()
        val habit = HabitEntity(
            id = 2,
            name = "Treino",
            frequencyType = HabitFrequencyType.SPECIFIC_DAYS,
            daysMask = 0b0010101
        )
        val logs = setOf(wednesday, monday, prevFriday)

        assertEquals(3, HabitStreakCalculator.calculateCurrentStreak(habit, logs, wednesday))
    }

    @Test
    fun `x per week streak counts consecutive weeks meeting target`() {
        val wednesday = LocalDate.of(2026, 12, 2).toEpochDay()
        val lastWeekMon = LocalDate.of(2026, 11, 23).toEpochDay()
        val twoWeeksAgoMon = LocalDate.of(2026, 11, 16).toEpochDay()

        val habit = HabitEntity(
            id = 3,
            name = "Corrida",
            frequencyType = HabitFrequencyType.X_PER_WEEK,
            targetPerWeek = 2
        )
        // This week: 1 done so far (still in progress); last week: 2 done; two weeks ago: 2 done
        val logs = setOf(
            wednesday,
            lastWeekMon,
            lastWeekMon + 2,
            twoWeeksAgoMon,
            twoWeeksAgoMon + 4
        )

        assertEquals(2, HabitStreakCalculator.calculateCurrentStreak(habit, logs, wednesday))
    }

    @Test
    fun `weekDaysFor returns Monday through Sunday`() {
        val wednesday = LocalDate.of(2026, 12, 2).toEpochDay()
        val days = HabitStreakCalculator.weekDaysFor(wednesday)

        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 11, 30).toEpochDay(), days.first())
        assertEquals(LocalDate.of(2026, 12, 6).toEpochDay(), days.last())
        assertTrue(HabitStreakCalculator.isDayScheduled(0b0000101, 1))
        assertFalse(HabitStreakCalculator.isDayScheduled(0b0000101, 2))
    }
}
