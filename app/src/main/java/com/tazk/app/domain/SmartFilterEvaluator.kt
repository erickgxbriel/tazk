package com.tazk.app.domain

import com.tazk.app.data.local.SmartFilterDueWindow
import com.tazk.app.data.local.SmartFilterEntity
import com.tazk.app.data.local.TaskEntity

object SmartFilterEvaluator {

    fun matches(
        task: TaskEntity,
        filter: SmartFilterEntity,
        todayEpochDay: Long
    ): Boolean {
        if (task.isCompleted) return false
        if (filter.priorityLevel != null && task.priority.level != filter.priorityLevel) {
            return false
        }
        val cleanTag = filter.tagFilter.trim().removePrefix("#").lowercase()
        if (cleanTag.isNotEmpty()) {
            val taskTags = task.tagList().map { it.lowercase() }
            if (cleanTag !in taskTags) return false
        }
        return when (filter.dueWindow) {
            SmartFilterDueWindow.ANY -> true
            SmartFilterDueWindow.TODAY -> task.dueDateEpochDay == todayEpochDay
            SmartFilterDueWindow.OVERDUE -> {
                val due = task.dueDateEpochDay
                due != null && due < todayEpochDay
            }
            SmartFilterDueWindow.NEXT_7_DAYS -> {
                val due = task.dueDateEpochDay
                due != null && due in todayEpochDay..(todayEpochDay + 6L)
            }
        }
    }

    fun filterTasks(
        tasks: List<TaskEntity>,
        filter: SmartFilterEntity,
        todayEpochDay: Long
    ): List<TaskEntity> = tasks.filter { matches(it, filter, todayEpochDay) }
}
