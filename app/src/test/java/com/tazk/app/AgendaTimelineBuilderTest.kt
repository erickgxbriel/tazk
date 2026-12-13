package com.tazk.app

import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.HabitFrequencyType
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.domain.AgendaTimelineBuilder
import com.tazk.app.domain.AgendaTimelineEntry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgendaTimelineBuilderTest {

    @Test
    fun `merges timed tasks and scheduled habits chronologically and separates all-day tasks`() {
        // 2026-12-03 is Thursday (ISO 4 -> bit 3 = 8)
        val thursday = LocalDate.of(2026, 12, 3).toEpochDay()
        val tasks = listOf(
            TaskEntity(id = 1, title = "Sem horário", dueDateEpochDay = thursday, dueTimeMinutes = null),
            TaskEntity(id = 2, title = "Fatura MP", dueDateEpochDay = thursday, dueTimeMinutes = 9 * 60, durationMinutes = 90),
            TaskEntity(id = 3, title = "Revisar dia", dueDateEpochDay = thursday, dueTimeMinutes = 21 * 60)
        )
        val habits = listOf(
            HabitEntity(
                id = 10,
                name = "Beber água",
                frequencyType = HabitFrequencyType.DAILY,
                reminderHour = 9,
                reminderMinute = 0
            ),
            HabitEntity(
                id = 11,
                name = "Ler livros",
                frequencyType = HabitFrequencyType.SPECIFIC_DAYS,
                daysMask = 1 shl 3, // Thursday
                reminderHour = 20,
                reminderMinute = 0
            ),
            HabitEntity(
                id = 12,
                name = "Só segunda",
                frequencyType = HabitFrequencyType.SPECIFIC_DAYS,
                daysMask = 1 shl 0, // Monday only
                reminderHour = 10,
                reminderMinute = 0
            ),
            HabitEntity(
                id = 13,
                name = "Sem lembrete",
                frequencyType = HabitFrequencyType.DAILY,
                reminderHour = null,
                reminderMinute = null
            )
        )

        val result = AgendaTimelineBuilder.build(
            epochDay = thursday,
            tasksForDay = tasks,
            habits = habits,
            completedHabitIdsForDay = setOf(10L)
        )

        assertEquals(1, result.allDayTasks.size)
        assertEquals("Sem horário", result.allDayTasks.first().title)

        assertEquals(4, result.timedEntries.size)
        assertTrue(result.timedEntries[0] is AgendaTimelineEntry.TaskEntry)
        assertEquals(9 * 60, result.timedEntries[0].timeMinutes)
        assertEquals(90, (result.timedEntries[0] as AgendaTimelineEntry.TaskEntry).durationMinutes)
        assertTrue(result.timedEntries[1] is AgendaTimelineEntry.HabitEntry)
        assertEquals(9 * 60, result.timedEntries[1].timeMinutes)
        assertTrue(result.timedEntries[1].isCompleted)
        assertTrue(result.timedEntries[2] is AgendaTimelineEntry.HabitEntry)
        assertEquals(20 * 60, result.timedEntries[2].timeMinutes)
        assertTrue(result.timedEntries[3] is AgendaTimelineEntry.TaskEntry)
        assertEquals(21 * 60, result.timedEntries[3].timeMinutes)
    }
}
