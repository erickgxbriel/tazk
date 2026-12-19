package com.tazk.app.data

import android.app.Application
import androidx.room.Room
import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.SmartFilterEntity
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.data.local.TazkDatabase
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class TombstoneFlowTest {

    private lateinit var db: TazkDatabase
    private lateinit var repository: TazkRepository

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, TazkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TazkRepository(
            taskDao = db.taskDao(),
            subtaskDao = db.subtaskDao(),
            noteDao = db.noteDao(),
            focusSessionDao = db.focusSessionDao(),
            habitDao = db.habitDao(),
            smartFilterDao = db.smartFilterDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun softDeleteHidesItemsFromActiveListsButKeepsTombstonesInSnapshot() = runBlocking {
        val today = LocalDate.now().toEpochDay()
        val inboxId = repository.saveTask(TaskEntity(title = "Inbox"))
        val scheduledId = repository.saveTask(
            TaskEntity(title = "Agendada", dueDateEpochDay = today, dueTimeMinutes = 600)
        )
        val completedId = repository.saveTask(
            TaskEntity(title = "Concluída", isCompleted = true, completedAtMillis = 1_000L)
        )
        val habitId = repository.saveHabit(
            HabitEntity(
                name = "Hábito",
                frequencyType = com.tazk.app.data.local.HabitFrequencyType.DAILY,
                reminderHour = 8,
                reminderMinute = 30
            )
        )
        val filterId = repository.saveSmartFilter(SmartFilterEntity(name = "Filtro"))

        assertTrue(repository.observeInboxTasks().first().any { it.id == inboxId })
        assertTrue(repository.observeTodayAndOverdueTasks(today).first().any { it.id == scheduledId })
        assertTrue(repository.observeCompletedTasks().first().any { it.id == completedId })
        assertTrue(repository.observeAllActiveTasks().first().any { it.id == inboxId })
        assertEquals(3, repository.observeAllTasks().first().size)
        assertTrue(repository.observeTasksForDate(today).first().any { it.id == scheduledId })
        assertTrue(repository.observeTasksInRange(today, today).first().any { it.id == scheduledId })
        assertTrue(repository.getScheduledActiveTasks().any { it.id == scheduledId })
        assertTrue(repository.getTodayAndOverdueTasksOnce(today).any { it.id == scheduledId })
        assertTrue(repository.observeHabits().first().any { it.id == habitId })
        assertTrue(repository.getHabitsWithReminders().any { it.id == habitId })
        assertTrue(repository.observeSmartFilters().first().any { it.id == filterId })

        val savedTasks = listOf(inboxId, scheduledId, completedId).mapNotNull { repository.getTaskById(it) }
        val savedHabit = repository.getHabitById(habitId)!!
        val savedFilter = repository.observeSmartFilters().first().single { it.id == filterId }

        val deleteBefore = System.currentTimeMillis()
        savedTasks.forEach { repository.deleteTask(it) }
        repository.deleteHabit(savedHabit)
        repository.deleteSmartFilter(savedFilter)
        val deleteAfter = System.currentTimeMillis()

        assertTrue(repository.observeInboxTasks().first().isEmpty())
        assertTrue(repository.observeTodayAndOverdueTasks(today).first().isEmpty())
        assertTrue(repository.observeCompletedTasks().first().isEmpty())
        assertTrue(repository.observeAllActiveTasks().first().isEmpty())
        assertTrue(repository.observeAllTasks().first().isEmpty())
        assertTrue(repository.observeTasksForDate(today).first().isEmpty())
        assertTrue(repository.observeTasksInRange(today, today).first().isEmpty())
        assertTrue(repository.getScheduledActiveTasks().isEmpty())
        assertTrue(repository.getTodayAndOverdueTasksOnce(today).isEmpty())
        savedTasks.forEach { assertNull(repository.getTaskById(it.id)) }
        assertTrue(repository.observeHabits().first().isEmpty())
        assertTrue(repository.getActiveHabitsOnce().isEmpty())
        assertTrue(repository.getHabitsWithReminders().isEmpty())
        assertNull(repository.getHabitById(habitId))
        assertTrue(repository.observeSmartFilters().first().isEmpty())

        val snapshot = repository.exportSnapshot()
        assertEquals(3, snapshot.tasks.size)
        snapshot.tasks.forEach { tombstone ->
            val deletedAt = tombstone.deletedAtMillis
            assertNotNull(deletedAt)
            assertTrue(deletedAt!! in deleteBefore..deleteAfter)
            assertEquals(deletedAt, tombstone.updatedAtMillis)
        }
        val habitTombstone = snapshot.habits.single { it.id == habitId }
        assertNotNull(habitTombstone.deletedAtMillis)
        assertTrue(habitTombstone.deletedAtMillis!! in deleteBefore..deleteAfter)
        assertEquals(habitTombstone.deletedAtMillis, habitTombstone.updatedAtMillis)
        val filterTombstone = snapshot.smartFilters.single { it.id == filterId }
        assertNotNull(filterTombstone.deletedAtMillis)
        assertTrue(filterTombstone.deletedAtMillis!! in deleteBefore..deleteAfter)
    }
}
