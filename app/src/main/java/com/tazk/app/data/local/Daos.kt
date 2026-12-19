package com.tazk.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(
        "SELECT * FROM tasks WHERE deletedAtMillis IS NULL AND isCompleted = 0 AND dueDateEpochDay IS NULL " +
            "ORDER BY sortOrder ASC, priority DESC, createdAtMillis DESC"
    )
    fun observeInboxTasks(): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE deletedAtMillis IS NULL AND isCompleted = 0 " +
            "AND dueDateEpochDay IS NOT NULL AND dueDateEpochDay <= :todayEpochDay " +
            "ORDER BY sortOrder ASC, dueDateEpochDay ASC, priority DESC, dueTimeMinutes ASC, createdAtMillis DESC"
    )
    fun observeTodayAndOverdueTasks(todayEpochDay: Long): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE deletedAtMillis IS NULL AND isCompleted = 1 " +
            "ORDER BY completedAtMillis DESC LIMIT 100"
    )
    fun observeCompletedTasks(): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE deletedAtMillis IS NULL AND dueDateEpochDay = :epochDay " +
            "ORDER BY isCompleted ASC, dueTimeMinutes ASC, priority DESC, createdAtMillis DESC"
    )
    fun observeTasksForDate(epochDay: Long): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE deletedAtMillis IS NULL AND dueDateEpochDay BETWEEN :startEpoch AND :endEpoch"
    )
    fun observeTasksInRange(startEpoch: Long, endEpoch: Long): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE deletedAtMillis IS NULL AND isCompleted = 0 " +
            "ORDER BY priority DESC, createdAtMillis DESC"
    )
    fun observeAllActiveTasks(): Flow<List<TaskEntity>>

    // UI listing (search/stats): excludes tombstones. Use getAllTasksOnce() for full snapshots.
    @Query("SELECT * FROM tasks WHERE deletedAtMillis IS NULL")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE deletedAtMillis IS NULL AND id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Query(
        "SELECT * FROM tasks WHERE deletedAtMillis IS NULL AND isCompleted = 0 " +
            "AND dueDateEpochDay IS NOT NULL AND dueTimeMinutes IS NOT NULL"
    )
    suspend fun getScheduledActiveTasks(): List<TaskEntity>

    // Full snapshot (export/sync): includes tombstones.
    @Query("SELECT * FROM tasks ORDER BY id ASC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query(
        "SELECT * FROM tasks WHERE deletedAtMillis IS NULL AND isCompleted = 0 " +
            "AND dueDateEpochDay IS NOT NULL AND dueDateEpochDay <= :todayEpochDay " +
            "ORDER BY dueDateEpochDay ASC, priority DESC, dueTimeMinutes ASC, createdAtMillis DESC"
    )
    suspend fun getTodayAndOverdueTasksOnce(todayEpochDay: Long): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Query(
        "UPDATE tasks SET deletedAtMillis = :deletedAtMillis, updatedAtMillis = :deletedAtMillis " +
            "WHERE id = :taskId"
    )
    suspend fun softDelete(taskId: Long, deletedAtMillis: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    @Query(
        "UPDATE tasks SET dueDateEpochDay = :todayEpochDay " +
            "WHERE deletedAtMillis IS NULL AND isCompleted = 0 " +
            "AND dueDateEpochDay IS NOT NULL AND dueDateEpochDay < :todayEpochDay"
    )
    suspend fun postponeAllOverdueToToday(todayEpochDay: Long)

    @Query("UPDATE tasks SET sortOrder = :sortOrder WHERE id = :taskId AND deletedAtMillis IS NULL")
    suspend fun updateSortOrder(taskId: Long, sortOrder: Int)

    @Query("SELECT COALESCE(MIN(sortOrder), 0) - 1 FROM tasks WHERE deletedAtMillis IS NULL AND isCompleted = 0")
    suspend fun getTopSortOrder(): Int

    @Query("UPDATE tasks SET completedPomodoros = completedPomodoros + 1 WHERE id = :taskId AND deletedAtMillis IS NULL")
    suspend fun incrementCompletedPomodoros(taskId: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE deletedAtMillis IS NULL ORDER BY isPinned DESC, updatedAtMillis DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE deletedAtMillis IS NOT NULL ORDER BY deletedAtMillis DESC")
    fun observeTrashedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY id ASC")
    suspend fun getAllNotesOnce(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteById(noteId: Long): NoteEntity?

    @Query("UPDATE notes SET deletedAtMillis = :deletedAtMillis WHERE id = :noteId")
    suspend fun softDelete(noteId: Long, deletedAtMillis: Long)

    @Query("UPDATE notes SET deletedAtMillis = NULL WHERE id = :noteId")
    suspend fun restore(noteId: Long)

    @Query("DELETE FROM notes WHERE deletedAtMillis IS NOT NULL AND deletedAtMillis < :cutoffMillis")
    suspend fun purgeExpiredTrash(cutoffMillis: Long)

    @Query("DELETE FROM notes WHERE deletedAtMillis IS NOT NULL")
    suspend fun emptyTrash()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<NoteEntity>)

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun deleteAll()
}

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks ORDER BY position ASC, id ASC")
    fun observeAllSubtasks(): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY position ASC, id ASC")
    fun observeSubtasksForTask(taskId: Long): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks ORDER BY id ASC")
    suspend fun getAllSubtasksOnce(): List<SubtaskEntity>

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY position ASC, id ASC")
    suspend fun getSubtasksForTaskOnce(taskId: Long): List<SubtaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subtask: SubtaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subtasks: List<SubtaskEntity>)

    @Update
    suspend fun update(subtask: SubtaskEntity)

    @Delete
    suspend fun delete(subtask: SubtaskEntity)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteForTask(taskId: Long)

    @Query("DELETE FROM subtasks")
    suspend fun deleteAll()
}

@Dao
interface FocusSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<FocusSessionEntity>)

    @Query("SELECT COALESCE(SUM(netFocusSeconds), 0) FROM focus_sessions WHERE isCompleted = 1 AND startedAtMillis >= :sinceMillis")
    fun observeFocusSecondsSince(sinceMillis: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM focus_sessions WHERE isCompleted = 1 AND startedAtMillis >= :sinceMillis")
    fun observeCompletedSessionsCountSince(sinceMillis: Long): Flow<Int>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC")
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY id ASC")
    suspend fun getAllSessionsOnce(): List<FocusSessionEntity>

    @Query("DELETE FROM focus_sessions WHERE id = :sessionId")
    suspend fun deleteById(sessionId: Long)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAll()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE deletedAtMillis IS NULL ORDER BY createdAtMillis ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE deletedAtMillis IS NULL AND id = :habitId LIMIT 1")
    suspend fun getHabitById(habitId: Long): HabitEntity?

    @Query(
        "SELECT * FROM habits WHERE deletedAtMillis IS NULL " +
            "AND reminderHour IS NOT NULL AND reminderMinute IS NOT NULL"
    )
    suspend fun getHabitsWithReminders(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE deletedAtMillis IS NULL ORDER BY id ASC")
    suspend fun getActiveHabitsOnce(): List<HabitEntity>

    // Full snapshot (export/sync): includes tombstones.
    @Query("SELECT * FROM habits ORDER BY id ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habit_logs WHERE epochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeLogsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY id ASC")
    suspend fun getAllLogsOnce(): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query(
        "UPDATE habits SET deletedAtMillis = :deletedAtMillis, updatedAtMillis = :deletedAtMillis " +
            "WHERE id = :habitId"
    )
    suspend fun softDeleteHabit(habitId: Long, deletedAtMillis: Long)

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: HabitLogEntity)

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    suspend fun getLogForDay(habitId: Long, epochDay: Long): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteLog(habitId: Long, epochDay: Long)
}

@Dao
interface SmartFilterDao {
    @Query("SELECT * FROM smart_filters WHERE deletedAtMillis IS NULL ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<SmartFilterEntity>>

    // Full snapshot (export/sync): includes tombstones.
    @Query("SELECT * FROM smart_filters ORDER BY id ASC")
    suspend fun getAllOnce(): List<SmartFilterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(filter: SmartFilterEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(filters: List<SmartFilterEntity>)

    @Update
    suspend fun update(filter: SmartFilterEntity)

    @Query("UPDATE smart_filters SET deletedAtMillis = :deletedAtMillis WHERE id = :filterId")
    suspend fun softDelete(filterId: Long, deletedAtMillis: Long)

    @Query("DELETE FROM smart_filters")
    suspend fun deleteAll()
}
