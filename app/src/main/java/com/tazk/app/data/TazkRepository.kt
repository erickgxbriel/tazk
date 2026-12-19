package com.tazk.app.data

import com.tazk.app.data.local.FocusSessionDao
import com.tazk.app.data.local.FocusSessionEntity
import com.tazk.app.data.local.HabitDao
import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.HabitLogEntity
import com.tazk.app.data.local.NoteDao
import com.tazk.app.data.local.NoteEntity
import com.tazk.app.data.local.SmartFilterDao
import com.tazk.app.data.local.SmartFilterEntity
import com.tazk.app.data.local.SubtaskDao
import com.tazk.app.data.local.SubtaskEntity
import com.tazk.app.data.local.TaskDao
import com.tazk.app.data.local.TaskEntity
import kotlinx.coroutines.flow.Flow

class TazkRepository(
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val noteDao: NoteDao,
    private val focusSessionDao: FocusSessionDao,
    private val habitDao: HabitDao,
    private val smartFilterDao: SmartFilterDao? = null,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { it() },
    private val onTasksChanged: () -> Unit = {},
    private val onHabitsChanged: () -> Unit = {}
) {
    // Tasks
    fun observeInboxTasks(): Flow<List<TaskEntity>> = taskDao.observeInboxTasks()

    fun observeTodayAndOverdueTasks(todayEpochDay: Long): Flow<List<TaskEntity>> =
        taskDao.observeTodayAndOverdueTasks(todayEpochDay)

    fun observeCompletedTasks(): Flow<List<TaskEntity>> = taskDao.observeCompletedTasks()

    fun observeTasksForDate(epochDay: Long): Flow<List<TaskEntity>> =
        taskDao.observeTasksForDate(epochDay)

    fun observeTasksInRange(startEpoch: Long, endEpoch: Long): Flow<List<TaskEntity>> =
        taskDao.observeTasksInRange(startEpoch, endEpoch)

    fun observeAllActiveTasks(): Flow<List<TaskEntity>> = taskDao.observeAllActiveTasks()

    fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    suspend fun getTaskById(taskId: Long): TaskEntity? = taskDao.getTaskById(taskId)

    suspend fun getScheduledActiveTasks(): List<TaskEntity> = taskDao.getScheduledActiveTasks()

    suspend fun getTodayAndOverdueTasksOnce(todayEpochDay: Long): List<TaskEntity> =
        taskDao.getTodayAndOverdueTasksOnce(todayEpochDay)

    suspend fun saveTask(task: TaskEntity): Long {
        val now = System.currentTimeMillis()
        val savedId = if (task.id == 0L) {
            val topOrder = taskDao.getTopSortOrder()
            taskDao.insert(task.copy(sortOrder = topOrder, updatedAtMillis = now))
        } else {
            taskDao.update(task.copy(updatedAtMillis = now))
            task.id
        }
        onTasksChanged()
        return savedId
    }

    suspend fun updateTaskSortOrders(orderedIds: List<Long>) {
        runInTransaction {
            orderedIds.forEachIndexed { idx, taskId ->
                taskDao.updateSortOrder(taskId, idx)
            }
        }
        onTasksChanged()
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.softDelete(task.id, System.currentTimeMillis())
        onTasksChanged()
    }

    suspend fun postponeAllOverdueToToday(todayEpochDay: Long) {
        taskDao.postponeAllOverdueToToday(todayEpochDay)
        onTasksChanged()
    }

    // Subtasks
    fun observeAllSubtasks(): Flow<List<SubtaskEntity>> = subtaskDao.observeAllSubtasks()

    suspend fun getSubtasksForTask(taskId: Long): List<SubtaskEntity> =
        subtaskDao.getSubtasksForTaskOnce(taskId)

    suspend fun replaceSubtasksForTask(taskId: Long, subtasks: List<SubtaskEntity>) {
        runInTransaction {
            subtaskDao.deleteForTask(taskId)
            val normalized = subtasks
                .map { it.copy(title = it.title.trim()) }
                .filter { it.title.isNotEmpty() }
                .mapIndexed { idx, s -> s.copy(id = 0, taskId = taskId, position = idx) }
            if (normalized.isNotEmpty()) {
                subtaskDao.insertAll(normalized)
            }
        }
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity) =
        subtaskDao.update(subtask.copy(isCompleted = !subtask.isCompleted))

    // Notes
    fun observeNotes(): Flow<List<NoteEntity>> = noteDao.observeNotes()

    fun observeTrashedNotes(): Flow<List<NoteEntity>> = noteDao.observeTrashedNotes()

    suspend fun getNoteById(noteId: Long): NoteEntity? = noteDao.getNoteById(noteId)

    suspend fun softDeleteNote(noteId: Long) = noteDao.softDelete(noteId, System.currentTimeMillis())

    suspend fun restoreNoteFromTrash(noteId: Long) = noteDao.restore(noteId)

    suspend fun purgeExpiredNoteTrash(maxAgeDays: Long = 30L) {
        val cutoff = System.currentTimeMillis() - maxAgeDays * 86_400_000L
        noteDao.purgeExpiredTrash(cutoff)
    }

    suspend fun emptyNoteTrash() = noteDao.emptyTrash()

    suspend fun saveNote(note: NoteEntity): Long {
        val now = System.currentTimeMillis()
        return if (note.id == 0L) {
            noteDao.insert(note.copy(createdAtMillis = now, updatedAtMillis = now))
        } else {
            noteDao.update(note.copy(updatedAtMillis = now))
            note.id
        }
    }

    suspend fun deleteNote(note: NoteEntity) = noteDao.delete(note)

    // Focus
    suspend fun saveFocusSession(session: FocusSessionEntity): Long =
        focusSessionDao.insert(session)

    suspend fun deleteFocusSession(sessionId: Long) =
        focusSessionDao.deleteById(sessionId)

    fun observeFocusSecondsSince(sinceMillis: Long): Flow<Int> =
        focusSessionDao.observeFocusSecondsSince(sinceMillis)

    fun observeCompletedSessionsCountSince(sinceMillis: Long): Flow<Int> =
        focusSessionDao.observeCompletedSessionsCountSince(sinceMillis)

    fun observeAllFocusSessions(): Flow<List<FocusSessionEntity>> =
        focusSessionDao.observeAllSessions()

    // Habits
    fun observeHabits(): Flow<List<HabitEntity>> = habitDao.observeHabits()

    suspend fun getHabitById(habitId: Long): HabitEntity? = habitDao.getHabitById(habitId)

    suspend fun getHabitsWithReminders(): List<HabitEntity> = habitDao.getHabitsWithReminders()

    suspend fun getAllHabitsOnce(): List<HabitEntity> = habitDao.getAllHabitsOnce()

    suspend fun getActiveHabitsOnce(): List<HabitEntity> = habitDao.getActiveHabitsOnce()

    suspend fun getAllHabitLogsOnce(): List<HabitLogEntity> = habitDao.getAllLogsOnce()

    fun observeHabitLogsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitLogEntity>> =
        habitDao.observeLogsInRange(startEpochDay, endEpochDay)

    suspend fun saveHabit(habit: HabitEntity): Long {
        val now = System.currentTimeMillis()
        val savedId = if (habit.id == 0L) {
            habitDao.insertHabit(habit.copy(updatedAtMillis = now))
        } else {
            habitDao.updateHabit(habit.copy(updatedAtMillis = now))
            habit.id
        }
        onHabitsChanged()
        return savedId
    }

    suspend fun deleteHabit(habit: HabitEntity) {
        habitDao.softDeleteHabit(habit.id, System.currentTimeMillis())
        onHabitsChanged()
    }

    suspend fun setHabitCompleted(habitId: Long, epochDay: Long, completed: Boolean) {
        if (completed) {
            val target = habitDao.getHabitById(habitId)?.dailyTargetCount?.coerceAtLeast(1) ?: 1
            val existing = habitDao.getLogForDay(habitId, epochDay)
            habitDao.insertLog(
                HabitLogEntity(
                    id = existing?.id ?: 0L,
                    habitId = habitId,
                    epochDay = epochDay,
                    progressCount = target
                )
            )
        } else {
            habitDao.deleteLog(habitId, epochDay)
        }
        onHabitsChanged()
    }

    suspend fun setHabitProgress(habitId: Long, epochDay: Long, progressCount: Int) {
        if (progressCount <= 0) {
            habitDao.deleteLog(habitId, epochDay)
        } else {
            val existing = habitDao.getLogForDay(habitId, epochDay)
            habitDao.insertLog(
                HabitLogEntity(
                    id = existing?.id ?: 0L,
                    habitId = habitId,
                    epochDay = epochDay,
                    progressCount = progressCount
                )
            )
        }
        onHabitsChanged()
    }

    suspend fun incrementTaskCompletedPomodoros(taskId: Long) {
        taskDao.incrementCompletedPomodoros(taskId)
        onTasksChanged()
    }

    // Smart Filters
    fun observeSmartFilters(): Flow<List<SmartFilterEntity>> =
        smartFilterDao?.observeAll() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    suspend fun saveSmartFilter(filter: SmartFilterEntity): Long {
        val dao = smartFilterDao ?: return 0L
        return if (filter.id == 0L) dao.insert(filter) else {
            dao.update(filter)
            filter.id
        }
    }

    suspend fun deleteSmartFilter(filter: SmartFilterEntity) {
        smartFilterDao?.softDelete(filter.id, System.currentTimeMillis())
    }

    // Backup & Restore
    suspend fun exportSnapshot(): BackupSnapshot = BackupSnapshot(
        tasks = taskDao.getAllTasksOnce(),
        subtasks = subtaskDao.getAllSubtasksOnce(),
        notes = noteDao.getAllNotesOnce(),
        focusSessions = focusSessionDao.getAllSessionsOnce(),
        habits = habitDao.getAllHabitsOnce(),
        habitLogs = habitDao.getAllLogsOnce(),
        smartFilters = smartFilterDao?.getAllOnce().orEmpty()
    )

    suspend fun importSnapshot(snapshot: BackupSnapshot) {
        runInTransaction {
            subtaskDao.deleteAll()
            taskDao.deleteAll()
            noteDao.deleteAll()
            focusSessionDao.deleteAll()
            habitDao.deleteAllHabits()
            smartFilterDao?.deleteAll()

            if (snapshot.tasks.isNotEmpty()) taskDao.insertAll(snapshot.tasks)
            if (snapshot.subtasks.isNotEmpty()) subtaskDao.insertAll(snapshot.subtasks)
            if (snapshot.notes.isNotEmpty()) noteDao.insertAll(snapshot.notes)
            if (snapshot.focusSessions.isNotEmpty()) focusSessionDao.insertAll(snapshot.focusSessions)
            if (snapshot.habits.isNotEmpty()) habitDao.insertAllHabits(snapshot.habits)
            if (snapshot.habitLogs.isNotEmpty()) habitDao.insertAllLogs(snapshot.habitLogs)
            if (snapshot.smartFilters.isNotEmpty()) smartFilterDao?.insertAll(snapshot.smartFilters)
        }
        onTasksChanged()
        onHabitsChanged()
    }
}
