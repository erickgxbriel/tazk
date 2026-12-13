package com.tazk.app

import com.tazk.app.domain.TaskReminderOffsets
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskReminderOffsetsTest {

    @Test
    fun `parse handles legacy empty, none sentinel, and sorted presets`() {
        assertEquals(listOf(0), TaskReminderOffsets.parse(""))
        assertEquals(emptyList<Int>(), TaskReminderOffsets.parse(TaskReminderOffsets.NONE_SENTINEL))
        assertEquals(listOf(0, 15, 1440), TaskReminderOffsets.parse("1440, 0, 15, 15"))
    }

    @Test
    fun `format normalizes order and writes sentinel when empty`() {
        assertEquals(TaskReminderOffsets.NONE_SENTINEL, TaskReminderOffsets.format(emptyList()))
        assertEquals("0,60,1440", TaskReminderOffsets.format(listOf(1440, 0, 60, 0)))
    }
}
