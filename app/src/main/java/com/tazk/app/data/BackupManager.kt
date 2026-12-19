package com.tazk.app.data

import com.tazk.app.data.local.FocusMode
import com.tazk.app.data.local.FocusSessionEntity
import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.HabitFrequencyType
import com.tazk.app.data.local.HabitLogEntity
import com.tazk.app.data.local.HabitSection
import com.tazk.app.data.local.NoteEntity
import com.tazk.app.data.local.SmartFilterDueWindow
import com.tazk.app.data.local.SmartFilterEntity
import com.tazk.app.data.local.SubtaskEntity
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.data.local.TaskPriority
import com.tazk.app.data.local.TaskRecurrenceRule
import org.json.JSONArray
import org.json.JSONObject

data class BackupSnapshot(
    val version: Int = 7,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity>,
    val subtasks: List<SubtaskEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity>,
    val habits: List<HabitEntity>,
    val habitLogs: List<HabitLogEntity>,
    val smartFilters: List<SmartFilterEntity> = emptyList()
)

object BackupManager {

    fun toJson(snapshot: BackupSnapshot): String {
        val root = JSONObject().apply {
            put("version", snapshot.version)
            put("exportedAtMillis", snapshot.exportedAtMillis)
            put("tasks", JSONArray().apply {
                snapshot.tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("notes", t.notes)
                        put("tags", t.tags)
                        put("isAlarm", t.isAlarm)
                        put("priority", t.priority.level)
                        put("dueDateEpochDay", t.dueDateEpochDay ?: JSONObject.NULL)
                        put("dueTimeMinutes", t.dueTimeMinutes ?: JSONObject.NULL)
                        put("durationMinutes", t.durationMinutes ?: JSONObject.NULL)
                        put("reminderOffsetsMinutes", t.reminderOffsetsMinutes)
                        put("estimatedPomodoros", t.estimatedPomodoros ?: JSONObject.NULL)
                        put("completedPomodoros", t.completedPomodoros)
                        put("recurrenceRule", t.recurrenceRule.name)
                        put("isCompleted", t.isCompleted)
                        put("completedAtMillis", t.completedAtMillis ?: JSONObject.NULL)
                        put("createdAtMillis", t.createdAtMillis)
                        put("sortOrder", t.sortOrder)
                        put("syncId", t.syncId)
                        put("updatedAtMillis", t.updatedAtMillis)
                        put("deletedAtMillis", t.deletedAtMillis ?: JSONObject.NULL)
                    })
                }
            })
            put("subtasks", JSONArray().apply {
                snapshot.subtasks.forEach { st ->
                    put(JSONObject().apply {
                        put("id", st.id)
                        put("taskId", st.taskId)
                        put("title", st.title)
                        put("isCompleted", st.isCompleted)
                        put("position", st.position)
                    })
                }
            })
            put("notes", JSONArray().apply {
                snapshot.notes.forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("title", n.title)
                        put("content", n.content)
                        put("tags", n.tags)
                        put("isPinned", n.isPinned)
                        put("isLocked", n.isLocked)
                        put("deletedAtMillis", n.deletedAtMillis ?: JSONObject.NULL)
                        put("createdAtMillis", n.createdAtMillis)
                        put("updatedAtMillis", n.updatedAtMillis)
                        put("syncId", n.syncId)
                    })
                }
            })
            put("focusSessions", JSONArray().apply {
                snapshot.focusSessions.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("taskId", s.taskId ?: JSONObject.NULL)
                        put("mode", s.mode.name)
                        put("plannedSeconds", s.plannedSeconds)
                        put("netFocusSeconds", s.netFocusSeconds)
                        put("pausedSeconds", s.pausedSeconds)
                        put("startedAtMillis", s.startedAtMillis)
                        put("endedAtMillis", s.endedAtMillis)
                        put("isCompleted", s.isCompleted)
                    })
                }
            })
            put("habits", JSONArray().apply {
                snapshot.habits.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("name", h.name)
                        put("frequencyType", h.frequencyType.name)
                        put("daysMask", h.daysMask)
                        put("targetPerWeek", h.targetPerWeek)
                        put("reminderHour", h.reminderHour ?: JSONObject.NULL)
                        put("reminderMinute", h.reminderMinute ?: JSONObject.NULL)
                        put("createdAtMillis", h.createdAtMillis)
                        put("section", h.section.name)
                        put("startEpochDay", h.startEpochDay ?: JSONObject.NULL)
                        put("goalDays", h.goalDays ?: JSONObject.NULL)
                        put("dailyTargetCount", h.dailyTargetCount)
                        put("unitLabel", h.unitLabel)
                        put("syncId", h.syncId)
                        put("updatedAtMillis", h.updatedAtMillis)
                        put("deletedAtMillis", h.deletedAtMillis ?: JSONObject.NULL)
                    })
                }
            })
            put("habitLogs", JSONArray().apply {
                snapshot.habitLogs.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("habitId", l.habitId)
                        put("epochDay", l.epochDay)
                        put("completedAtMillis", l.completedAtMillis)
                        put("progressCount", l.progressCount)
                    })
                }
            })
            put("smartFilters", JSONArray().apply {
                snapshot.smartFilters.forEach { sf ->
                    put(JSONObject().apply {
                        put("id", sf.id)
                        put("name", sf.name)
                        put("priorityLevel", sf.priorityLevel ?: JSONObject.NULL)
                        put("tagFilter", sf.tagFilter)
                        put("dueWindow", sf.dueWindow.name)
                        put("createdAtMillis", sf.createdAtMillis)
                        put("syncId", sf.syncId)
                        put("deletedAtMillis", sf.deletedAtMillis ?: JSONObject.NULL)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun fromJson(json: String): BackupSnapshot {
        val root = JSONObject(json)
        val version = root.optInt("version", 1)
        val exportedAt = root.optLong("exportedAtMillis", System.currentTimeMillis())

        val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
        val tasks = buildList(tasksArr.length()) {
            for (i in 0 until tasksArr.length()) {
                val o = tasksArr.getJSONObject(i)
                add(
                    TaskEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        notes = o.optString("notes", ""),
                        tags = o.optString("tags", ""),
                        isAlarm = o.optBoolean("isAlarm", false),
                        priority = TaskPriority.fromLevel(o.optInt("priority", 0)),
                        dueDateEpochDay = o.optNullableLong("dueDateEpochDay"),
                        dueTimeMinutes = o.optNullableInt("dueTimeMinutes"),
                        durationMinutes = o.optNullableInt("durationMinutes"),
                        reminderOffsetsMinutes = o.optString("reminderOffsetsMinutes", ""),
                        estimatedPomodoros = o.optNullableInt("estimatedPomodoros"),
                        completedPomodoros = o.optInt("completedPomodoros", 0),
                        recurrenceRule = runCatching {
                            TaskRecurrenceRule.valueOf(o.optString("recurrenceRule", "NONE"))
                        }.getOrDefault(TaskRecurrenceRule.NONE),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAtMillis = o.optNullableLong("completedAtMillis"),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                        sortOrder = o.optInt("sortOrder", 0),
                        syncId = o.optString("syncId", ""),
                        updatedAtMillis = o.optLong("updatedAtMillis", o.optLong("createdAtMillis", 0L)),
                        deletedAtMillis = o.optNullableLong("deletedAtMillis")
                    )
                )
            }
        }

        val subtasksArr = root.optJSONArray("subtasks") ?: JSONArray()
        val subtasks = buildList(subtasksArr.length()) {
            for (i in 0 until subtasksArr.length()) {
                val o = subtasksArr.getJSONObject(i)
                add(
                    SubtaskEntity(
                        id = o.getLong("id"),
                        taskId = o.getLong("taskId"),
                        title = o.getString("title"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        position = o.optInt("position", i)
                    )
                )
            }
        }

        val notesArr = root.optJSONArray("notes") ?: JSONArray()
        val notes = buildList(notesArr.length()) {
            for (i in 0 until notesArr.length()) {
                val o = notesArr.getJSONObject(i)
                add(
                    NoteEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        content = o.optString("content", ""),
                        tags = o.optString("tags", ""),
                        isPinned = o.optBoolean("isPinned", false),
                        isLocked = o.optBoolean("isLocked", false),
                        deletedAtMillis = o.optNullableLong("deletedAtMillis"),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()),
                        syncId = o.optString("syncId", "")
                    )
                )
            }
        }

        val sessionsArr = root.optJSONArray("focusSessions") ?: JSONArray()
        val sessions = buildList(sessionsArr.length()) {
            for (i in 0 until sessionsArr.length()) {
                val o = sessionsArr.getJSONObject(i)
                add(
                    FocusSessionEntity(
                        id = o.getLong("id"),
                        taskId = o.optNullableLong("taskId"),
                        mode = FocusMode.valueOf(o.getString("mode")),
                        plannedSeconds = o.optInt("plannedSeconds", 0),
                        netFocusSeconds = o.optInt("netFocusSeconds", 0),
                        pausedSeconds = o.optInt("pausedSeconds", 0),
                        startedAtMillis = o.getLong("startedAtMillis"),
                        endedAtMillis = o.getLong("endedAtMillis"),
                        isCompleted = o.optBoolean("isCompleted", false)
                    )
                )
            }
        }

        val habitsArr = root.optJSONArray("habits") ?: JSONArray()
        val habits = buildList(habitsArr.length()) {
            for (i in 0 until habitsArr.length()) {
                val o = habitsArr.getJSONObject(i)
                add(
                    HabitEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        frequencyType = HabitFrequencyType.valueOf(o.getString("frequencyType")),
                        daysMask = o.optInt("daysMask", 0b1111111),
                        targetPerWeek = o.optInt("targetPerWeek", 7),
                        reminderHour = o.optNullableInt("reminderHour"),
                        reminderMinute = o.optNullableInt("reminderMinute"),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                        section = runCatching {
                            HabitSection.valueOf(o.optString("section", HabitSection.ANYTIME.name))
                        }.getOrDefault(HabitSection.ANYTIME),
                        startEpochDay = o.optNullableLong("startEpochDay"),
                        goalDays = o.optNullableInt("goalDays"),
                        dailyTargetCount = o.optInt("dailyTargetCount", 1).coerceAtLeast(1),
                        unitLabel = o.optString("unitLabel", ""),
                        syncId = o.optString("syncId", ""),
                        updatedAtMillis = o.optLong("updatedAtMillis", o.optLong("createdAtMillis", 0L)),
                        deletedAtMillis = o.optNullableLong("deletedAtMillis")
                    )
                )
            }
        }

        val logsArr = root.optJSONArray("habitLogs") ?: JSONArray()
        val logs = buildList(logsArr.length()) {
            for (i in 0 until logsArr.length()) {
                val o = logsArr.getJSONObject(i)
                add(
                    HabitLogEntity(
                        id = o.getLong("id"),
                        habitId = o.getLong("habitId"),
                        epochDay = o.getLong("epochDay"),
                        completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis()),
                        progressCount = o.optInt("progressCount", 1).coerceAtLeast(1)
                    )
                )
            }
        }

        val smartFiltersArr = root.optJSONArray("smartFilters") ?: JSONArray()
        val smartFilters = buildList(smartFiltersArr.length()) {
            for (i in 0 until smartFiltersArr.length()) {
                val o = smartFiltersArr.getJSONObject(i)
                add(
                    SmartFilterEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        priorityLevel = o.optNullableInt("priorityLevel"),
                        tagFilter = o.optString("tagFilter", ""),
                        dueWindow = runCatching {
                            SmartFilterDueWindow.valueOf(o.optString("dueWindow", "ANY"))
                        }.getOrDefault(SmartFilterDueWindow.ANY),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                        syncId = o.optString("syncId", ""),
                        deletedAtMillis = o.optNullableLong("deletedAtMillis")
                    )
                )
            }
        }

        return BackupSnapshot(
            version = version,
            exportedAtMillis = exportedAt,
            tasks = tasks,
            subtasks = subtasks,
            notes = notes,
            focusSessions = sessions,
            habits = habits,
            habitLogs = logs,
            smartFilters = smartFilters
        )
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (!has(key) || isNull(key)) null else getInt(key)
}
