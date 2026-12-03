package com.aionfy.app.data

import com.aionfy.app.data.local.FocusSessionDao
import com.aionfy.app.data.local.FocusSessionEntity
import com.aionfy.app.data.local.HabitDao
import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.HabitLogEntity
import com.aionfy.app.data.local.TaskDao
import com.aionfy.app.data.local.TaskEntity
import kotlinx.coroutines.flow.Flow

class AionfyRepository(
    private val taskDao: TaskDao,
    private val focusSessionDao: FocusSessionDao,
    private val habitDao: HabitDao,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { it() }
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

    suspend fun saveTask(task: TaskEntity): Long =
        if (task.id == 0L) taskDao.insert(task) else {
            taskDao.update(task)
            task.id
        }

    suspend fun deleteTask(task: TaskEntity) = taskDao.delete(task)

    suspend fun postponeAllOverdueToToday(todayEpochDay: Long) =
        taskDao.postponeAllOverdueToToday(todayEpochDay)

    // Focus
    suspend fun saveFocusSession(session: FocusSessionEntity): Long =
        focusSessionDao.insert(session)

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

    fun observeHabitLogsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitLogEntity>> =
        habitDao.observeLogsInRange(startEpochDay, endEpochDay)

    suspend fun saveHabit(habit: HabitEntity): Long =
        if (habit.id == 0L) habitDao.insertHabit(habit) else {
            habitDao.updateHabit(habit)
            habit.id
        }

    suspend fun deleteHabit(habit: HabitEntity) = habitDao.deleteHabit(habit)

    suspend fun setHabitCompleted(habitId: Long, epochDay: Long, completed: Boolean) {
        if (completed) {
            habitDao.insertLog(HabitLogEntity(habitId = habitId, epochDay = epochDay))
        } else {
            habitDao.deleteLog(habitId, epochDay)
        }
    }

    // Backup & Restore
    suspend fun exportSnapshot(): BackupSnapshot = BackupSnapshot(
        tasks = taskDao.getAllTasksOnce(),
        focusSessions = focusSessionDao.getAllSessionsOnce(),
        habits = habitDao.getAllHabitsOnce(),
        habitLogs = habitDao.getAllLogsOnce()
    )

    suspend fun importSnapshot(snapshot: BackupSnapshot) {
        runInTransaction {
            taskDao.deleteAll()
            focusSessionDao.deleteAll()
            habitDao.deleteAllHabits()

            if (snapshot.tasks.isNotEmpty()) taskDao.insertAll(snapshot.tasks)
            if (snapshot.focusSessions.isNotEmpty()) focusSessionDao.insertAll(snapshot.focusSessions)
            if (snapshot.habits.isNotEmpty()) habitDao.insertAllHabits(snapshot.habits)
            if (snapshot.habitLogs.isNotEmpty()) habitDao.insertAllLogs(snapshot.habitLogs)
        }
    }
}
