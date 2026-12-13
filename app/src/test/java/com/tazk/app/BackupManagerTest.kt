package com.tazk.app

import com.tazk.app.data.BackupManager
import com.tazk.app.data.BackupSnapshot
import com.tazk.app.data.local.FocusMode
import com.tazk.app.data.local.FocusSessionEntity
import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.HabitFrequencyType
import com.tazk.app.data.local.HabitLogEntity
import com.tazk.app.data.local.NoteEntity
import com.tazk.app.data.local.SmartFilterDueWindow
import com.tazk.app.data.local.SmartFilterEntity
import com.tazk.app.data.local.SubtaskEntity
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.data.local.TaskPriority
import com.tazk.app.data.local.TaskRecurrenceRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupManagerTest {

    @Test
    fun `json export and import preserves all entities and nullable fields`() {
        val original = BackupSnapshot(
            version = 7,
            exportedAtMillis = 123456789L,
            tasks = listOf(
                TaskEntity(
                    id = 1L,
                    title = "Estudar Kotlin",
                    notes = "Focar em Coroutines e Flow",
                    tags = "estudos,kotlin",
                    isAlarm = true,
                    priority = TaskPriority.HIGH,
                    dueDateEpochDay = 20790L,
                    dueTimeMinutes = 540,
                    durationMinutes = 90,
                    reminderOffsetsMinutes = "0,15,1440",
                    estimatedPomodoros = 4,
                    completedPomodoros = 2,
                    recurrenceRule = TaskRecurrenceRule.WEEKDAYS,
                    isCompleted = false,
                    completedAtMillis = null,
                    createdAtMillis = 1000L,
                    sortOrder = 3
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
            subtasks = listOf(
                SubtaskEntity(id = 11L, taskId = 1L, title = "Ler docs", isCompleted = true, position = 0),
                SubtaskEntity(id = 12L, taskId = 1L, title = "Fazer exercícios", isCompleted = false, position = 1)
            ),
            notes = listOf(
                NoteEntity(
                    id = 21L,
                    title = "Arquitetura Offline",
                    content = "# Ideias\n- [ ] Exportar em .md",
                    tags = "dev,tazk",
                    isPinned = true,
                    isLocked = true,
                    deletedAtMillis = null,
                    createdAtMillis = 7000L,
                    updatedAtMillis = 8000L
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
            ),
            smartFilters = listOf(
                SmartFilterEntity(
                    id = 31L,
                    name = "Urgentes Trabalho",
                    priorityLevel = 3,
                    tagFilter = "trabalho",
                    dueWindow = SmartFilterDueWindow.NEXT_7_DAYS,
                    createdAtMillis = 9000L
                )
            )
        )

        val json = BackupManager.toJson(original)
        val restored = BackupManager.fromJson(json)

        assertEquals(original.version, restored.version)
        assertEquals(original.exportedAtMillis, restored.exportedAtMillis)
        assertEquals(original.tasks, restored.tasks)
        assertEquals(original.subtasks, restored.subtasks)
        assertEquals(original.notes, restored.notes)
        assertEquals(original.focusSessions, restored.focusSessions)
        assertEquals(original.habits, restored.habits)
        assertEquals(original.habitLogs, restored.habitLogs)
        assertNull(restored.tasks[1].dueDateEpochDay)
        assertNull(restored.tasks[1].dueTimeMinutes)
    }

    @Test
    fun `v1 backup without notes or subtasks restores cleanly with defaults`() {
        val v1Json = """
            {
              "version": 1,
              "exportedAtMillis": 1000,
              "tasks": [
                {
                  "id": 7,
                  "title": "Tarefa v1",
                  "priority": 2,
                  "dueDateEpochDay": null,
                  "dueTimeMinutes": null,
                  "recurrenceRule": "NONE",
                  "isCompleted": false,
                  "completedAtMillis": null,
                  "createdAtMillis": 900
                }
              ],
              "focusSessions": [],
              "habits": [],
              "habitLogs": []
            }
        """.trimIndent()

        val restored = BackupManager.fromJson(v1Json)

        assertEquals(1, restored.version)
        assertEquals(1, restored.tasks.size)
        assertEquals("", restored.tasks[0].notes)
        assertEquals("", restored.tasks[0].tags)
        assertEquals(false, restored.tasks[0].isAlarm)
        assertEquals(0, restored.tasks[0].sortOrder)
        assertEquals(emptyList<SubtaskEntity>(), restored.subtasks)
        assertEquals(emptyList<NoteEntity>(), restored.notes)
    }
}
