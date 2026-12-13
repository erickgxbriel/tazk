package com.tazk.app

import com.tazk.app.data.local.TaskPriority
import com.tazk.app.domain.TaskNaturalLanguageParser
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskNaturalLanguageParserTest {

    // Friday, Dec 11 2026
    private val fixedToday = LocalDate.of(2026, 12, 11)

    @Test
    fun `parses Portuguese date, time, priority and tags`() {
        val parsed = TaskNaturalLanguageParser.parse(
            "Pagar conta amanhã 14h !alta #casa #financas",
            today = fixedToday
        )
        assertEquals("Pagar conta", parsed.cleanedTitle)
        assertEquals(fixedToday.plusDays(1).toEpochDay(), parsed.dueDateEpochDay)
        assertEquals(14 * 60, parsed.dueTimeMinutes)
        assertEquals(TaskPriority.HIGH, parsed.priority)
        assertEquals(listOf("casa", "financas"), parsed.tags)
    }

    @Test
    fun `parses English and Spanish time and priority tokens`() {
        val en = TaskNaturalLanguageParser.parse(
            "Review PR tomorrow at 09:30 !med #Work",
            today = fixedToday
        )
        assertEquals("Review PR", en.cleanedTitle)
        assertEquals(fixedToday.plusDays(1).toEpochDay(), en.dueDateEpochDay)
        assertEquals(9 * 60 + 30, en.dueTimeMinutes)
        assertEquals(TaskPriority.MEDIUM, en.priority)
        assertEquals(listOf("work"), en.tags)

        val es = TaskNaturalLanguageParser.parse(
            "Estudiar hoy 18h30 !1 #estudio",
            today = fixedToday
        )
        assertEquals("Estudiar", es.cleanedTitle)
        assertEquals(fixedToday.toEpochDay(), es.dueDateEpochDay)
        assertEquals(18 * 60 + 30, es.dueTimeMinutes)
        assertEquals(TaskPriority.LOW, es.priority)
        assertEquals(listOf("estudio"), es.tags)
    }

    @Test
    fun `parses next weekday and leaves plain titles untouched`() {
        val weekday = TaskNaturalLanguageParser.parse("Reunião segunda 10:00", today = fixedToday)
        assertEquals("Reunião", weekday.cleanedTitle)
        assertEquals(fixedToday.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).toEpochDay(), weekday.dueDateEpochDay)
        assertEquals(10 * 60, weekday.dueTimeMinutes)
        assertNull(weekday.priority)

        val plain = TaskNaturalLanguageParser.parse("Comprar café e pão", today = fixedToday)
        assertEquals("Comprar café e pão", plain.cleanedTitle)
        assertNull(plain.dueDateEpochDay)
        assertNull(plain.dueTimeMinutes)
        assertNull(plain.priority)
        assertEquals(emptyList<String>(), plain.tags)
    }

    @Test
    fun `parses time ranges for duration time blocking`() {
        val colonRange = TaskNaturalLanguageParser.parse("Reunião amanhã 14:00-15:30", today = fixedToday)
        assertEquals("Reunião", colonRange.cleanedTitle)
        assertEquals(14 * 60, colonRange.dueTimeMinutes)
        assertEquals(90, colonRange.durationMinutes)

        val hourRange = TaskNaturalLanguageParser.parse("Estudar 19h-20h30", today = fixedToday)
        assertEquals("Estudar", hourRange.cleanedTitle)
        assertEquals(19 * 60, hourRange.dueTimeMinutes)
        assertEquals(90, hourRange.durationMinutes)
    }
}
