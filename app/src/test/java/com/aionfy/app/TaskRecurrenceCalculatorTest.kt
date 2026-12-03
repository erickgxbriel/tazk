package com.aionfy.app

import com.aionfy.app.data.local.TaskRecurrenceRule
import com.aionfy.app.domain.TaskRecurrenceCalculator
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskRecurrenceCalculatorTest {

    @Test
    fun `none returns null and daily advances one day`() {
        val thursday = LocalDate.of(2026, 12, 3).toEpochDay()
        assertNull(TaskRecurrenceCalculator.nextDueEpochDay(thursday, TaskRecurrenceRule.NONE))
        assertEquals(thursday + 1L, TaskRecurrenceCalculator.nextDueEpochDay(thursday, TaskRecurrenceRule.DAILY))
    }

    @Test
    fun `weekdays skips saturday and sunday`() {
        val friday = LocalDate.of(2026, 12, 4).toEpochDay()
        val monday = LocalDate.of(2026, 12, 7).toEpochDay()
        assertEquals(monday, TaskRecurrenceCalculator.nextDueEpochDay(friday, TaskRecurrenceRule.WEEKDAYS))
    }

    @Test
    fun `weekly and monthly advance correctly`() {
        val dec3 = LocalDate.of(2026, 12, 3).toEpochDay()
        val dec10 = LocalDate.of(2026, 12, 10).toEpochDay()
        val jan3 = LocalDate.of(2027, 1, 3).toEpochDay()
        assertEquals(dec10, TaskRecurrenceCalculator.nextDueEpochDay(dec3, TaskRecurrenceRule.WEEKLY))
        assertEquals(jan3, TaskRecurrenceCalculator.nextDueEpochDay(dec3, TaskRecurrenceRule.MONTHLY))
    }
}
