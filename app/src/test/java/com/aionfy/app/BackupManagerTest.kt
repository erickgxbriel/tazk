package com.aionfy.app

import com.aionfy.app.data.BackupManager
import com.aionfy.app.data.BackupSnapshot
import com.aionfy.app.data.local.FocusMode
import com.aionfy.app.data.local.FocusSessionEntity
import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.HabitFrequencyType
import com.aionfy.app.data.local.HabitLogEntity
import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.data.local.TaskPriority
import com.aionfy.app.data.local.TaskRecurrenceRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupManagerTest {

    @Test
    fun `json export and import preserves all entities and nullable fields`() {
        val original = BackupSnapshot(
            version = 1,
            exportedAtMillis = 123456789L,
            tasks = listOf(
                TaskEntity(
                    id = 1L,
                    title = "Estudar Kotlin",
                    priority = TaskPriority.HIGH,
                    dueDateEpochDay = 20790L,
                    dueTimeMinutes = 540,
                    recurrenceRule = TaskRecurrenceRule.WEEKDAYS,
                    isCompleted = false,
                    completedAtMillis = null,
                    createdAtMillis = 1000L
                ),
                TaskEntity(
                    id = 2L,
                    title = "Caixa de entrada",
                    priority = TaskPriority.NONE,
                    dueDateEpochDay = null,
                    dueTimeMinutes = null,
                    isCompleted = true,
                    completedAtMillis = 2000L,
                    createdAtMillis = 1500L
                )
            ),
            focusSessions = listOf(
                FocusSessionEntity(
                    id = 10L,
                    taskId = 1L,
                    mode = FocusMode.POMODORO,
                    plannedSeconds = 1500,
                    netFocusSeconds = 1480,
                    pausedSeconds = 20,
                    startedAtMillis = 3000L,
                    endedAtMillis = 4500L,
                    isCompleted = true
                )
            ),
            habits = listOf(
                HabitEntity(
                    id = 5L,
                    name = "Meditar",
                    frequencyType = HabitFrequencyType.SPECIFIC_DAYS,
                    daysMask = 0b0010101,
                    targetPerWeek = 3,
                    reminderHour = 8,
                    reminderMinute = 30,
                    createdAtMillis = 5000L
                )
            ),
            habitLogs = listOf(
                HabitLogEntity(
                    id = 99L,
                    habitId = 5L,
                    epochDay = 20790L,
                    completedAtMillis = 6000L
                )
            )
        )

        val json = BackupManager.toJson(original)
        val restored = BackupManager.fromJson(json)

        assertEquals(original.version, restored.version)
        assertEquals(original.exportedAtMillis, restored.exportedAtMillis)
        assertEquals(original.tasks, restored.tasks)
        assertEquals(original.focusSessions, restored.focusSessions)
        assertEquals(original.habits, restored.habits)
        assertEquals(original.habitLogs, restored.habitLogs)
        assertNull(restored.tasks[1].dueDateEpochDay)
        assertNull(restored.tasks[1].dueTimeMinutes)
    }
}
