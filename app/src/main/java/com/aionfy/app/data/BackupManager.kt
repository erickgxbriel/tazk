package com.aionfy.app.data

import com.aionfy.app.data.local.FocusMode
import com.aionfy.app.data.local.FocusSessionEntity
import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.HabitFrequencyType
import com.aionfy.app.data.local.HabitLogEntity
import com.aionfy.app.data.local.SubtaskEntity
import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.data.local.TaskPriority
import com.aionfy.app.data.local.TaskRecurrenceRule
import org.json.JSONArray
import org.json.JSONObject

data class BackupSnapshot(
    val version: Int = 3,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity>,
    val subtasks: List<SubtaskEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity>,
    val habits: List<HabitEntity>,
    val habitLogs: List<HabitLogEntity>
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
                        put("recurrenceRule", t.recurrenceRule.name)
                        put("isCompleted", t.isCompleted)
                        put("completedAtMillis", t.completedAtMillis ?: JSONObject.NULL)
                        put("createdAtMillis", t.createdAtMillis)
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
                        recurrenceRule = runCatching {
                            TaskRecurrenceRule.valueOf(o.optString("recurrenceRule", "NONE"))
                        }.getOrDefault(TaskRecurrenceRule.NONE),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAtMillis = o.optNullableLong("completedAtMillis"),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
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
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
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
                        completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        return BackupSnapshot(
            version = version,
            exportedAtMillis = exportedAt,
            tasks = tasks,
            subtasks = subtasks,
            focusSessions = sessions,
            habits = habits,
            habitLogs = logs
        )
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (!has(key) || isNull(key)) null else getInt(key)
}
