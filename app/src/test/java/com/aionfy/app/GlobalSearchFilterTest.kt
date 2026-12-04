package com.aionfy.app

import com.aionfy.app.data.local.FocusMode
import com.aionfy.app.data.local.FocusSessionEntity
import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.SubtaskEntity
import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.domain.GlobalSearchFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchFilterTest {

    private val tasks = listOf(
        TaskEntity(id = 1L, title = "Estudar Room", notes = "Revisar migração v3"),
        TaskEntity(id = 2L, title = "Mercado", notes = "")
    )

    private val subtasks = mapOf(
        2L to listOf(
            SubtaskEntity(id = 10L, taskId = 2L, title = "Comprar café moído", position = 0)
        )
    )

    private val habits = listOf(
        HabitEntity(id = 5L, name = "Meditação diária")
    )

    private val sessions = listOf(
        FocusSessionEntity(
            id = 20L,
            taskId = 1L,
            mode = FocusMode.POMODORO,
            plannedSeconds = 1500,
            netFocusSeconds = 1500,
            pausedSeconds = 0,
            startedAtMillis = 1000L,
            endedAtMillis = 2500L,
            isCompleted = true
        ),
        FocusSessionEntity(
            id = 21L,
            taskId = 2L,
            mode = FocusMode.STOPWATCH,
            plannedSeconds = 0,
            netFocusSeconds = 120,
            pausedSeconds = 0,
            startedAtMillis = 3000L,
            endedAtMillis = 3120L,
            isCompleted = false
        )
    )

    @Test
    fun `blank query returns empty results`() {
        val result = GlobalSearchFilter.search("   ", tasks, subtasks, habits, sessions)
        assertTrue(result.isEmpty)
    }

    @Test
    fun `search matches task title, notes, subtask title and accents`() {
        val byNotes = GlobalSearchFilter.search("migracao", tasks, subtasks, habits, sessions)
        assertEquals(listOf(1L), byNotes.tasks.map { it.id })

        val bySubtask = GlobalSearchFilter.search("cafe", tasks, subtasks, habits, sessions)
        assertEquals(listOf(2L), bySubtask.tasks.map { it.id })

        val byHabit = GlobalSearchFilter.search("meditacao", tasks, subtasks, habits, sessions)
        assertEquals(listOf(5L), byHabit.habits.map { it.id })
    }

    @Test
    fun `search matches completed focus sessions by linked task title`() {
        val result = GlobalSearchFilter.search("room", tasks, subtasks, habits, sessions)
        assertEquals(1, result.sessions.size)
        assertEquals(20L, result.sessions.first().session.id)
        assertEquals("Estudar Room", result.sessions.first().taskTitle)
    }
}
