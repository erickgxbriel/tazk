package com.aionfy.app.domain

import com.aionfy.app.data.local.FocusSessionEntity
import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.SubtaskEntity
import com.aionfy.app.data.local.TaskEntity
import java.text.Normalizer
import java.util.Locale

data class FocusSessionMatch(
    val session: FocusSessionEntity,
    val taskTitle: String?
)

data class GlobalSearchResult(
    val tasks: List<TaskEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val sessions: List<FocusSessionMatch> = emptyList()
) {
    val isEmpty: Boolean
        get() = tasks.isEmpty() && habits.isEmpty() && sessions.isEmpty()
}

object GlobalSearchFilter {

    private val combiningMarksRegex = "\\p{Mn}+".toRegex()

    fun search(
        query: String,
        tasks: List<TaskEntity>,
        subtasksByTaskId: Map<Long, List<SubtaskEntity>>,
        habits: List<HabitEntity>,
        sessions: List<FocusSessionEntity>
    ): GlobalSearchResult {
        val needle = normalize(query)
        if (needle.isEmpty()) return GlobalSearchResult()

        val taskTitlesById = tasks.associate { it.id to it.title }

        val tagNeedle = needle.removePrefix("#")
        val matchedTasks = tasks.filter { task ->
            normalize(task.title).contains(needle) ||
                normalize(task.notes).contains(needle) ||
                (tagNeedle.isNotEmpty() && normalize(task.tags).contains(tagNeedle)) ||
                subtasksByTaskId[task.id].orEmpty().any { st ->
                    normalize(st.title).contains(needle)
                }
        }

        val matchedHabits = habits.filter { habit ->
            normalize(habit.name).contains(needle)
        }

        val matchedSessions = sessions
            .asSequence()
            .filter { it.isCompleted }
            .map { session ->
                val linkedTitle = session.taskId?.let { taskTitlesById[it] }
                FocusSessionMatch(session = session, taskTitle = linkedTitle)
            }
            .filter { match ->
                (match.taskTitle != null && normalize(match.taskTitle).contains(needle)) ||
                    normalize(match.session.mode.name).contains(needle)
            }
            .toList()

        return GlobalSearchResult(
            tasks = matchedTasks,
            habits = matchedHabits,
            sessions = matchedSessions
        )
    }

    private fun normalize(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return ""
        val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        return combiningMarksRegex.replace(decomposed, "").lowercase(Locale.ROOT)
    }
}
