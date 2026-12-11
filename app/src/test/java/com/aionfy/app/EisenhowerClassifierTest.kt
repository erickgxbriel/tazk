package com.aionfy.app

import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.data.local.TaskPriority
import com.aionfy.app.domain.EisenhowerClassifier
import com.aionfy.app.domain.EisenhowerQuadrant
import org.junit.Assert.assertEquals
import org.junit.Test

class EisenhowerClassifierTest {

    private val today = 20_000L

    @Test
    fun `classifies tasks into all four Eisenhower quadrants`() {
        val q1 = TaskEntity(title = "Q1", priority = TaskPriority.HIGH, dueDateEpochDay = today)
        val q2 = TaskEntity(title = "Q2", priority = TaskPriority.MEDIUM, dueDateEpochDay = today + 5L)
        val q3 = TaskEntity(title = "Q3", priority = TaskPriority.LOW, dueDateEpochDay = today + 1L)
        val q4 = TaskEntity(title = "Q4", priority = TaskPriority.NONE, dueDateEpochDay = null)

        assertEquals(EisenhowerQuadrant.DO_FIRST, EisenhowerClassifier.classify(q1, today))
        assertEquals(EisenhowerQuadrant.SCHEDULE, EisenhowerClassifier.classify(q2, today))
        assertEquals(EisenhowerQuadrant.DELEGATE, EisenhowerClassifier.classify(q3, today))
        assertEquals(EisenhowerQuadrant.ELIMINATE, EisenhowerClassifier.classify(q4, today))
    }
}
