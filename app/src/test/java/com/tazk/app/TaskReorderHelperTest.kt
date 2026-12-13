package com.tazk.app

import com.tazk.app.domain.TaskReorderHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskReorderHelperTest {

    @Test
    fun `moveItem reorders elements forward and backward preserving remaining items`() {
        val initial = listOf(10L, 20L, 30L, 40L)

        val movedDown = TaskReorderHelper.moveItem(initial, 0, 2)
        assertEquals(listOf(20L, 30L, 10L, 40L), movedDown)

        val movedUp = TaskReorderHelper.moveItem(movedDown, 3, 1)
        assertEquals(listOf(20L, 40L, 30L, 10L), movedUp)
    }

    @Test
    fun `moveItem ignores out-of-bounds or identical indices`() {
        val initial = listOf("a", "b", "c")
        assertEquals(initial, TaskReorderHelper.moveItem(initial, 1, 1))
        assertEquals(initial, TaskReorderHelper.moveItem(initial, -1, 1))
        assertEquals(initial, TaskReorderHelper.moveItem(initial, 0, 5))
    }
}
