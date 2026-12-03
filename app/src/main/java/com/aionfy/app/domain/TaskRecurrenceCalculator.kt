package com.aionfy.app.domain

import com.aionfy.app.data.local.TaskRecurrenceRule
import java.time.DayOfWeek
import java.time.LocalDate

object TaskRecurrenceCalculator {

    fun nextDueEpochDay(currentEpochDay: Long, rule: TaskRecurrenceRule): Long? {
        if (rule == TaskRecurrenceRule.NONE) return null
        val current = LocalDate.ofEpochDay(currentEpochDay)
        return when (rule) {
            TaskRecurrenceRule.NONE -> null
            TaskRecurrenceRule.DAILY -> current.plusDays(1).toEpochDay()
            TaskRecurrenceRule.WEEKDAYS -> {
                var next = current.plusDays(1)
                while (next.dayOfWeek == DayOfWeek.SATURDAY || next.dayOfWeek == DayOfWeek.SUNDAY) {
                    next = next.plusDays(1)
                }
                next.toEpochDay()
            }
            TaskRecurrenceRule.WEEKLY -> current.plusWeeks(1).toEpochDay()
            TaskRecurrenceRule.MONTHLY -> current.plusMonths(1).toEpochDay()
        }
    }
}
