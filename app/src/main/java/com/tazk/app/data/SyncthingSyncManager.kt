package com.tazk.app.data

import com.tazk.app.data.local.FocusSessionEntity
import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.HabitLogEntity
import com.tazk.app.data.local.NoteEntity
import com.tazk.app.data.local.SmartFilterEntity
import com.tazk.app.data.local.SubtaskEntity
import com.tazk.app.data.local.TaskEntity

/**
 * Conflict-free Last-Write-Wins (LWW) merger mirroring `tazk-linux/src/data/sync.rs`.
 * Uses `syncId` + `updatedAtMillis` (including `deletedAtMillis` tombstones) and remaps
 * foreign keys (`taskId`, `habitId`) for `subtasks`, `focusSessions`, and `habitLogs`.
 */
object SyncthingSyncManager {
    const val ANDROID_SYNC_FILE = "tazk-android.json"

    fun mergeSnapshots(local: BackupSnapshot, peer: BackupSnapshot): BackupSnapshot {
        val (tasks, peerTaskIdMap) = mergeTasks(local.tasks, peer.tasks)
        val notes = mergeNotes(local.notes, peer.notes)
        val (habits, peerHabitIdMap) = mergeHabits(local.habits, peer.habits)
        val smartFilters = mergeSmartFilters(local.smartFilters, peer.smartFilters)
        val subtasks = mergeSubtasks(local.subtasks, peer.subtasks, peerTaskIdMap)
        val focusSessions = mergeFocusSessions(local.focusSessions, peer.focusSessions, peerTaskIdMap)
        val habitLogs = mergeHabitLogs(local.habitLogs, peer.habitLogs, peerHabitIdMap)

        return BackupSnapshot(
            version = maxOf(local.version, peer.version, 7),
            exportedAtMillis = maxOf(local.exportedAtMillis, peer.exportedAtMillis),
            tasks = tasks,
            subtasks = subtasks,
            notes = notes,
            focusSessions = focusSessions,
            habits = habits,
            habitLogs = habitLogs,
            smartFilters = smartFilters
        )
    }

    private fun taskKey(t: TaskEntity): String =
        t.syncId.ifBlank { "legacy-task-${t.id}" }

    private fun noteKey(n: NoteEntity): String =
        n.syncId.ifBlank { "legacy-note-${n.id}" }

    private fun habitKey(h: HabitEntity): String =
        h.syncId.ifBlank { "legacy-habit-${h.id}" }

    private fun smartFilterKey(sf: SmartFilterEntity): String =
        sf.syncId.ifBlank { "legacy-sf-${sf.id}" }

    private fun lwwExistingWins(
        existingUpdated: Long,
        peerUpdated: Long,
        existingTieKey: () -> String,
        peerTieKey: () -> String
    ): Boolean =
        if (existingUpdated != peerUpdated) {
            existingUpdated > peerUpdated
        } else {
            existingTieKey() >= peerTieKey()
        }

    private fun jsonString(value: String): String = buildString(value.length + 2) {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
        append('"')
    }

    private fun jsonNullable(value: Long?): String = value?.toString() ?: "null"

    private fun jsonNullable(value: Int?): String = value?.toString() ?: "null"

    // Canonical JSON with `id = 0` mirroring `task_tie_key` in `tazk-linux/src/data/sync.rs`.
    private fun taskTieKey(t: TaskEntity): String = buildString {
        append("{\"id\":0")
        append(",\"title\":").append(jsonString(t.title))
        append(",\"notes\":").append(jsonString(t.notes))
        append(",\"tags\":").append(jsonString(t.tags))
        append(",\"isAlarm\":").append(t.isAlarm)
        append(",\"priority\":").append(t.priority.level)
        append(",\"dueDateEpochDay\":").append(jsonNullable(t.dueDateEpochDay))
        append(",\"dueTimeMinutes\":").append(jsonNullable(t.dueTimeMinutes))
        append(",\"durationMinutes\":").append(jsonNullable(t.durationMinutes))
        append(",\"reminderOffsetsMinutes\":").append(jsonString(t.reminderOffsetsMinutes))
        append(",\"estimatedPomodoros\":").append(jsonNullable(t.estimatedPomodoros))
        append(",\"completedPomodoros\":").append(t.completedPomodoros)
        append(",\"recurrenceRule\":").append(jsonString(t.recurrenceRule.name))
        append(",\"isCompleted\":").append(t.isCompleted)
        append(",\"completedAtMillis\":").append(jsonNullable(t.completedAtMillis))
        append(",\"createdAtMillis\":").append(t.createdAtMillis)
        append(",\"sortOrder\":").append(t.sortOrder)
        append(",\"syncId\":").append(jsonString(t.syncId))
        append(",\"updatedAtMillis\":").append(t.updatedAtMillis)
        append(",\"deletedAtMillis\":").append(jsonNullable(t.deletedAtMillis))
        append('}')
    }

    // Canonical JSON with `id = 0` mirroring `note_tie_key` in `tazk-linux/src/data/sync.rs`.
    private fun noteTieKey(n: NoteEntity): String = buildString {
        append("{\"id\":0")
        append(",\"title\":").append(jsonString(n.title))
        append(",\"content\":").append(jsonString(n.content))
        append(",\"tags\":").append(jsonString(n.tags))
        append(",\"isPinned\":").append(n.isPinned)
        append(",\"isLocked\":").append(n.isLocked)
        append(",\"deletedAtMillis\":").append(jsonNullable(n.deletedAtMillis))
        append(",\"createdAtMillis\":").append(n.createdAtMillis)
        append(",\"updatedAtMillis\":").append(n.updatedAtMillis)
        append(",\"syncId\":").append(jsonString(n.syncId))
        append('}')
    }

    // Canonical JSON with `id = 0` mirroring `habit_tie_key` in `tazk-linux/src/data/sync.rs`.
    private fun habitTieKey(h: HabitEntity): String = buildString {
        append("{\"id\":0")
        append(",\"name\":").append(jsonString(h.name))
        append(",\"frequencyType\":").append(jsonString(h.frequencyType.name))
        append(",\"daysMask\":").append(h.daysMask)
        append(",\"targetPerWeek\":").append(h.targetPerWeek)
        append(",\"reminderHour\":").append(jsonNullable(h.reminderHour))
        append(",\"reminderMinute\":").append(jsonNullable(h.reminderMinute))
        append(",\"createdAtMillis\":").append(h.createdAtMillis)
        append(",\"section\":").append(jsonString(h.section.name))
        append(",\"startEpochDay\":").append(jsonNullable(h.startEpochDay))
        append(",\"goalDays\":").append(jsonNullable(h.goalDays))
        append(",\"dailyTargetCount\":").append(h.dailyTargetCount)
        append(",\"unitLabel\":").append(jsonString(h.unitLabel))
        append(",\"syncId\":").append(jsonString(h.syncId))
        append(",\"updatedAtMillis\":").append(h.updatedAtMillis)
        append(",\"deletedAtMillis\":").append(jsonNullable(h.deletedAtMillis))
        append('}')
    }

    private fun mergeTasks(
        local: List<TaskEntity>,
        peer: List<TaskEntity>
    ): Pair<List<TaskEntity>, Map<Long, Long>> {
        val map = LinkedHashMap<String, TaskEntity>()
        val peerIdMap = HashMap<Long, Long>()
        var nextId = (local.maxOfOrNull { it.id } ?: 0L) + 1L

        local.forEach { map[taskKey(it)] = it }
        peer.forEach { p ->
            val key = taskKey(p)
            val existing = map[key]
            when {
                existing != null && lwwExistingWins(
                    existing.updatedAtMillis,
                    p.updatedAtMillis,
                    { taskTieKey(existing) },
                    { taskTieKey(p) }
                ) -> {
                    peerIdMap[p.id] = existing.id
                }
                existing != null -> {
                    peerIdMap[p.id] = existing.id
                    map[key] = p.copy(id = existing.id, syncId = key)
                }
                else -> {
                    val assigned = nextId++
                    peerIdMap[p.id] = assigned
                    map[key] = p.copy(id = assigned, syncId = key)
                }
            }
        }
        val out = map.values.sortedWith(compareBy({ it.isCompleted }, { it.sortOrder }, { it.id }))
        return out to peerIdMap
    }

    private fun mergeNotes(local: List<NoteEntity>, peer: List<NoteEntity>): List<NoteEntity> {
        val map = LinkedHashMap<String, NoteEntity>()
        var nextId = (local.maxOfOrNull { it.id } ?: 0L) + 1L
        local.forEach { map[noteKey(it)] = it }
        peer.forEach { p ->
            val key = noteKey(p)
            val existing = map[key]
            when {
                existing == null -> {
                    map[key] = p.copy(id = nextId++, syncId = key)
                }
                lwwExistingWins(
                    existing.updatedAtMillis,
                    p.updatedAtMillis,
                    { noteTieKey(existing) },
                    { noteTieKey(p) }
                ) -> Unit
                else -> {
                    map[key] = p.copy(id = existing.id, syncId = key)
                }
            }
        }
        return map.values.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.updatedAtMillis })
    }

    private fun mergeHabits(
        local: List<HabitEntity>,
        peer: List<HabitEntity>
    ): Pair<List<HabitEntity>, Map<Long, Long>> {
        val map = LinkedHashMap<String, HabitEntity>()
        val peerIdMap = HashMap<Long, Long>()
        var nextId = (local.maxOfOrNull { it.id } ?: 0L) + 1L

        local.forEach { map[habitKey(it)] = it }
        peer.forEach { p ->
            val key = habitKey(p)
            val existing = map[key]
            when {
                existing != null && lwwExistingWins(
                    existing.updatedAtMillis,
                    p.updatedAtMillis,
                    { habitTieKey(existing) },
                    { habitTieKey(p) }
                ) -> {
                    peerIdMap[p.id] = existing.id
                }
                existing != null -> {
                    peerIdMap[p.id] = existing.id
                    map[key] = p.copy(id = existing.id, syncId = key)
                }
                else -> {
                    val assigned = nextId++
                    peerIdMap[p.id] = assigned
                    map[key] = p.copy(id = assigned, syncId = key)
                }
            }
        }
        return map.values.sortedBy { it.createdAtMillis } to peerIdMap
    }

    private fun mergeSmartFilters(
        local: List<SmartFilterEntity>,
        peer: List<SmartFilterEntity>
    ): List<SmartFilterEntity> {
        val map = LinkedHashMap<String, SmartFilterEntity>()
        var nextId = (local.maxOfOrNull { it.id } ?: 0L) + 1L
        local.forEach { map[smartFilterKey(it)] = it }
        peer.forEach { p ->
            val key = smartFilterKey(p)
            val existing = map[key]
            if (existing == null) {
                map[key] = p.copy(id = nextId++, syncId = key)
            } else if (existing.deletedAtMillis == null && p.deletedAtMillis != null) {
                map[key] = existing.copy(deletedAtMillis = p.deletedAtMillis)
            }
        }
        return map.values.sortedBy { it.id }
    }

    private fun mergeSubtasks(
        local: List<SubtaskEntity>,
        peer: List<SubtaskEntity>,
        peerTaskIdMap: Map<Long, Long>
    ): List<SubtaskEntity> {
        val out = local.toMutableList()
        val seen = HashMap<Pair<Long, String>, Int>()
        local.forEachIndexed { idx, st ->
            seen[st.taskId to st.title.trim().lowercase()] = idx
        }
        var nextId = (local.maxOfOrNull { it.id } ?: 0L) + 1L

        peer.forEach { p ->
            val mappedTaskId = peerTaskIdMap[p.taskId] ?: return@forEach
            val key = mappedTaskId to p.title.trim().lowercase()
            val existingIdx = seen[key]
            if (existingIdx == null) {
                val assigned = nextId++
                out.add(p.copy(id = assigned, taskId = mappedTaskId))
                seen[key] = out.lastIndex
            } else if (p.isCompleted && !out[existingIdx].isCompleted) {
                out[existingIdx] = out[existingIdx].copy(isCompleted = true)
            }
        }
        return out
    }

    private fun mergeFocusSessions(
        local: List<FocusSessionEntity>,
        peer: List<FocusSessionEntity>,
        peerTaskIdMap: Map<Long, Long>
    ): List<FocusSessionEntity> {
        val out = local.toMutableList()
        val seen = local.map { it.startedAtMillis to it.endedAtMillis }.toMutableSet()
        var nextId = (local.maxOfOrNull { it.id } ?: 0L) + 1L

        peer.forEach { p ->
            val key = p.startedAtMillis to p.endedAtMillis
            if (seen.add(key)) {
                val mappedTaskId = p.taskId?.let { peerTaskIdMap[it] }
                out.add(p.copy(id = nextId++, taskId = mappedTaskId))
            }
        }
        return out.sortedByDescending { it.startedAtMillis }
    }

    private fun mergeHabitLogs(
        local: List<HabitLogEntity>,
        peer: List<HabitLogEntity>,
        peerHabitIdMap: Map<Long, Long>
    ): List<HabitLogEntity> {
        val map = LinkedHashMap<Pair<Long, Long>, HabitLogEntity>()
        var nextId = (local.maxOfOrNull { it.id } ?: 0L) + 1L
        local.forEach { map[it.habitId to it.epochDay] = it }

        peer.forEach { p ->
            val mappedHabitId = peerHabitIdMap[p.habitId] ?: return@forEach
            val key = mappedHabitId to p.epochDay
            val existing = map[key]
            if (existing == null) {
                map[key] = p.copy(id = nextId++, habitId = mappedHabitId)
            } else if (p.completedAtMillis > existing.completedAtMillis || p.progressCount > existing.progressCount) {
                map[key] = existing.copy(
                    completedAtMillis = maxOf(existing.completedAtMillis, p.completedAtMillis),
                    progressCount = maxOf(existing.progressCount, p.progressCount)
                )
            }
        }
        return map.values.sortedByDescending { it.epochDay }
    }
}
