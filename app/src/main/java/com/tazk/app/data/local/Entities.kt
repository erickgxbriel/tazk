package com.tazk.app.data.local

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
    val durationMinutes: Int? = null,
    val reminderOffsetsMinutes: String = "",
    val estimatedPomodoros: Int? = null,
    val completedPomodoros: Int = 0,
    val recurrenceRule: TaskRecurrenceRule = TaskRecurrenceRule.NONE,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
    val syncId: String = "",
    val updatedAtMillis: Long = createdAtMillis,
    val deletedAtMillis: Long? = null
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

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String = "",
    val tags: String = "",
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val deletedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val syncId: String = ""
) {
    fun tagList(): List<String> =
        tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}

enum class HabitSection {
    MORNING,
    AFTERNOON,
    EVENING,
    ANYTIME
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
    val createdAtMillis: Long = System.currentTimeMillis(),
    val section: HabitSection = HabitSection.ANYTIME,
    val startEpochDay: Long? = null,
    val goalDays: Int? = null,
    val dailyTargetCount: Int = 1,
    val unitLabel: String = "",
    val syncId: String = "",
    val updatedAtMillis: Long = createdAtMillis,
    val deletedAtMillis: Long? = null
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
    val completedAtMillis: Long = System.currentTimeMillis(),
    val progressCount: Int = 1
)

enum class SmartFilterDueWindow {
    ANY,
    TODAY,
    NEXT_7_DAYS,
    OVERDUE
}

@Entity(tableName = "smart_filters")
data class SmartFilterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val priorityLevel: Int? = null,
    val tagFilter: String = "",
    val dueWindow: SmartFilterDueWindow = SmartFilterDueWindow.ANY,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncId: String = "",
    val deletedAtMillis: Long? = null
)

class TazkConverters {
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

    @TypeConverter
    fun fromSmartFilterDueWindow(window: SmartFilterDueWindow): String = window.name

    @TypeConverter
    fun toSmartFilterDueWindow(value: String): SmartFilterDueWindow =
        runCatching { SmartFilterDueWindow.valueOf(value) }.getOrDefault(SmartFilterDueWindow.ANY)

    @TypeConverter
    fun fromHabitSection(section: HabitSection): String = section.name

    @TypeConverter
    fun toHabitSection(value: String): HabitSection =
        runCatching { HabitSection.valueOf(value) }.getOrDefault(HabitSection.ANYTIME)
}
