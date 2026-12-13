package com.tazk.app.domain

import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.HabitFrequencyType
import com.tazk.app.data.local.TaskEntity
import java.time.LocalDate

sealed interface AgendaTimelineEntry {
    val timeMinutes: Int
    val isCompleted: Boolean

    data class TaskEntry(
        val task: TaskEntity,
        override val timeMinutes: Int
    ) : AgendaTimelineEntry {
        override val isCompleted: Boolean get() = task.isCompleted
        val durationMinutes: Int? get() = task.durationMinutes
    }

    data class HabitEntry(
        val habit: HabitEntity,
        override val timeMinutes: Int,
        override val isCompleted: Boolean
    ) : AgendaTimelineEntry
}

data class AgendaDayItems(
    val allDayTasks: List<TaskEntity>,
    val timedEntries: List<AgendaTimelineEntry>
)

object AgendaTimelineBuilder {

    fun build(
        epochDay: Long,
        tasksForDay: List<TaskEntity>,
        habits: List<HabitEntity>,
        completedHabitIdsForDay: Set<Long>
    ): AgendaDayItems {
        val allDayTasks = tasksForDay.filter { it.dueTimeMinutes == null }
        val timedTasks = tasksForDay.mapNotNull { task ->
            task.dueTimeMinutes?.let { minutes ->
                AgendaTimelineEntry.TaskEntry(task = task, timeMinutes = minutes)
            }
        }

        val dayOfWeekValue = LocalDate.ofEpochDay(epochDay).dayOfWeek.value
        val timedHabits = habits.mapNotNull { habit ->
            val hour = habit.reminderHour
            val minute = habit.reminderMinute
            if (hour == null || minute == null) return@mapNotNull null

            val scheduledForDay = when (habit.frequencyType) {
                HabitFrequencyType.DAILY, HabitFrequencyType.X_PER_WEEK -> true
                HabitFrequencyType.SPECIFIC_DAYS ->
                    HabitStreakCalculator.isDayScheduled(habit.daysMask, dayOfWeekValue)
            }
            if (!scheduledForDay) return@mapNotNull null

            AgendaTimelineEntry.HabitEntry(
                habit = habit,
                timeMinutes = hour * 60 + minute,
                isCompleted = habit.id in completedHabitIdsForDay
            )
        }

        val sortedTimeline = (timedTasks + timedHabits).sortedWith(
            compareBy<AgendaTimelineEntry> { it.timeMinutes }
                .thenBy { it is AgendaTimelineEntry.HabitEntry }
        )

        return AgendaDayItems(
            allDayTasks = allDayTasks,
            timedEntries = sortedTimeline
        )
    }
}
