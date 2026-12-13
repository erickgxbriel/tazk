package com.tazk.app

import com.tazk.app.data.local.SmartFilterDueWindow
import com.tazk.app.data.local.SmartFilterEntity
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.data.local.TaskPriority
import com.tazk.app.domain.SmartFilterEvaluator
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartFilterEvaluatorTest {

    private val today = 20_000L

    @Test
    fun `filters by priority, tag, and due window`() {
        val t1 = TaskEntity(
            id = 1,
            title = "Entrega",
            priority = TaskPriority.HIGH,
            tags = "trabalho,urgente",
            dueDateEpochDay = today + 2L
        )
        val t2 = TaskEntity(
            id = 2,
            title = "Atrasada",
            priority = TaskPriority.HIGH,
            tags = "trabalho",
            dueDateEpochDay = today - 1L
        )
        val t3 = TaskEntity(
            id = 3,
            title = "Baixa",
            priority = TaskPriority.LOW,
            tags = "trabalho",
            dueDateEpochDay = today
        )
        val t4 = TaskEntity(
            id = 4,
            title = "Concluida",
            priority = TaskPriority.HIGH,
            tags = "trabalho",
            dueDateEpochDay = today,
            isCompleted = true
        )

        val next7 = SmartFilterEntity(
            name = "Trabalho 7d",
            priorityLevel = TaskPriority.HIGH.level,
            tagFilter = "trabalho",
            dueWindow = SmartFilterDueWindow.NEXT_7_DAYS
        )
        assertEquals(listOf(1L), SmartFilterEvaluator.filterTasks(listOf(t1, t2, t3, t4), next7, today).map { it.id })

        val overdue = SmartFilterEntity(
            name = "Atrasadas",
            dueWindow = SmartFilterDueWindow.OVERDUE
        )
        assertEquals(listOf(2L), SmartFilterEvaluator.filterTasks(listOf(t1, t2, t3, t4), overdue, today).map { it.id })
    }
}
