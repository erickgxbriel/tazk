package com.aionfy.app.domain

import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.data.local.TaskPriority

enum class EisenhowerQuadrant {
    DO_FIRST,
    SCHEDULE,
    DELEGATE,
    ELIMINATE
}

object EisenhowerClassifier {

    fun classify(task: TaskEntity, todayEpochDay: Long): EisenhowerQuadrant {
        val isImportant = task.priority == TaskPriority.HIGH || task.priority == TaskPriority.MEDIUM
        val isUrgent = task.dueDateEpochDay != null && task.dueDateEpochDay <= todayEpochDay + 1L
        return when {
            isImportant && isUrgent -> EisenhowerQuadrant.DO_FIRST
            isImportant && !isUrgent -> EisenhowerQuadrant.SCHEDULE
            !isImportant && isUrgent -> EisenhowerQuadrant.DELEGATE
            else -> EisenhowerQuadrant.ELIMINATE
        }
    }
}
