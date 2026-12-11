package com.aionfy.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class TaskPriority(val level: Int) {
    NONE(0),
    LOW(1),
    MEDIUM(2),
    HIGH(3);

    companion object {
        fun fromLevel(level: Int): TaskPriority =
            entries.firstOrNull { it.level == level } ?: NONE
    }
}

enum class TaskRecurrenceRule {
    NONE,
    DAILY,
    WEEKDAYS,
    WEEKLY,
    MONTHLY
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val tags: String = "",
    val isAlarm: Boolean = false,
    val priority: TaskPriority = TaskPriority.NONE,
    val dueDateEpochDay: Long? = null,
    val dueTimeMinutes: Int? = null,
    val recurrenceRule: TaskRecurrenceRule = TaskRecurrenceRule.NONE,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun tagList(): List<String> =
        tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "subtasks",
    indices = [Index(value = ["taskId"])],
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val position: Int = 0
)

enum class FocusMode {
    POMODORO,
    STOPWATCH
}

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long? = null,
    val mode: FocusMode,
    val plannedSeconds: Int,
    val netFocusSeconds: Int,
    val pausedSeconds: Int,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val isCompleted: Boolean
)

enum class HabitFrequencyType {
    DAILY,
    SPECIFIC_DAYS,
    X_PER_WEEK
}

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val frequencyType: HabitFrequencyType = HabitFrequencyType.DAILY,
    /** Bitmask for ISO DayOfWeek (bit 0 = Monday .. bit 6 = Sunday). */
    val daysMask: Int = 0b1111111,
    val targetPerWeek: Int = 7,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    indices = [Index(value = ["habitId", "epochDay"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val epochDay: Long,
    val completedAtMillis: Long = System.currentTimeMillis()
)

class AionfyConverters {
    @TypeConverter
    fun fromPriority(priority: TaskPriority): Int = priority.level

    @TypeConverter
    fun toPriority(level: Int): TaskPriority = TaskPriority.fromLevel(level)

    @TypeConverter
    fun fromFocusMode(mode: FocusMode): String = mode.name

    @TypeConverter
    fun toFocusMode(value: String): FocusMode = FocusMode.valueOf(value)

    @TypeConverter
    fun fromFrequencyType(type: HabitFrequencyType): String = type.name

    @TypeConverter
    fun toFrequencyType(value: String): HabitFrequencyType = HabitFrequencyType.valueOf(value)

    @TypeConverter
    fun fromRecurrenceRule(rule: TaskRecurrenceRule): String = rule.name

    @TypeConverter
    fun toRecurrenceRule(value: String): TaskRecurrenceRule =
        runCatching { TaskRecurrenceRule.valueOf(value) }.getOrDefault(TaskRecurrenceRule.NONE)
}
