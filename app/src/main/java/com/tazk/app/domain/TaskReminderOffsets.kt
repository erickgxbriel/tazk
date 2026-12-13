package com.tazk.app.domain

object TaskReminderOffsets {
    const val NONE_SENTINEL = "none"
    val KNOWN_PRESETS = listOf(0, 15, 60, 1440)

    /**
     * Parses stored reminder offsets.
     * Empty string defaults to [0] (at due time) for backwards compatibility with existing tasks.
     */
    fun parse(raw: String): List<Int> {
        val trimmed = raw.trim()
        if (trimmed == NONE_SENTINEL) return emptyList()
        if (trimmed.isEmpty()) return listOf(0)
        return trimmed.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it >= 0 }
            .distinct()
            .sorted()
    }

    fun format(offsets: Collection<Int>): String {
        val cleaned = offsets.filter { it >= 0 }.distinct().sorted()
        return if (cleaned.isEmpty()) NONE_SENTINEL else cleaned.joinToString(",")
    }
}
