package com.aionfy.app.data

import com.aionfy.app.data.local.FocusSessionDao
import com.aionfy.app.data.local.FocusSessionEntity
import com.aionfy.app.data.local.HabitDao
import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.HabitLogEntity
import com.aionfy.app.data.local.SubtaskDao
import com.aionfy.app.data.local.SubtaskEntity
import com.aionfy.app.data.local.TaskDao
import com.aionfy.app.data.local.TaskEntity
import kotlinx.coroutines.flow.Flow

class AionfyRepository(
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val focusSessionDao: FocusSessionDao,
    private val habitDao: HabitDao,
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

    fun observeAllActiveTasks(): Flow<List<TaskEntity>> = taskDao.observeAllActiveTasks()

    fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    suspend fun getTaskById(taskId: Long): TaskEntity? = taskDao.getTaskById(taskId)

    suspend fun getScheduledActiveTasks(): List<TaskEntity> = taskDao.getScheduledActiveTasks()

    suspend fun getTodayAndOverdueTasksOnce(todayEpochDay: Long): List<TaskEntity> =
        taskDao.getTodayAndOverdueTasksOnce(todayEpochDay)

    suspend fun saveTask(task: TaskEntity): Long {
        val savedId = if (task.id == 0L) taskDao.insert(task) else {
            taskDao.update(task)
            task.id
        }
        onTasksChanged()
        return savedId
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.delete(task)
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

    suspend fun getAllHabitLogsOnce(): List<HabitLogEntity> = habitDao.getAllLogsOnce()

    fun observeHabitLogsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitLogEntity>> =
        habitDao.observeLogsInRange(startEpochDay, endEpochDay)

    suspend fun saveHabit(habit: HabitEntity): Long {
        val savedId = if (habit.id == 0L) habitDao.insertHabit(habit) else {
            habitDao.updateHabit(habit)
            habit.id
        }
        onHabitsChanged()
        return savedId
    }

    suspend fun deleteHabit(habit: HabitEntity) {
        habitDao.deleteHabit(habit)
        onHabitsChanged()
    }

    suspend fun setHabitCompleted(habitId: Long, epochDay: Long, completed: Boolean) {
        if (completed) {
            habitDao.insertLog(HabitLogEntity(habitId = habitId, epochDay = epochDay))
        } else {
            habitDao.deleteLog(habitId, epochDay)
        }
        onHabitsChanged()
    }

    // Backup & Restore
    suspend fun exportSnapshot(): BackupSnapshot = BackupSnapshot(
        tasks = taskDao.getAllTasksOnce(),
        subtasks = subtaskDao.getAllSubtasksOnce(),
        focusSessions = focusSessionDao.getAllSessionsOnce(),
        habits = habitDao.getAllHabitsOnce(),
        habitLogs = habitDao.getAllLogsOnce()
    )

    suspend fun importSnapshot(snapshot: BackupSnapshot) {
        runInTransaction {
            subtaskDao.deleteAll()
            taskDao.deleteAll()
            focusSessionDao.deleteAll()
            habitDao.deleteAllHabits()

            if (snapshot.tasks.isNotEmpty()) taskDao.insertAll(snapshot.tasks)
            if (snapshot.subtasks.isNotEmpty()) subtaskDao.insertAll(snapshot.subtasks)
            if (snapshot.focusSessions.isNotEmpty()) focusSessionDao.insertAll(snapshot.focusSessions)
            if (snapshot.habits.isNotEmpty()) habitDao.insertAllHabits(snapshot.habits)
            if (snapshot.habitLogs.isNotEmpty()) habitDao.insertAllLogs(snapshot.habitLogs)
        }
        onTasksChanged()
        onHabitsChanged()
    }
}
