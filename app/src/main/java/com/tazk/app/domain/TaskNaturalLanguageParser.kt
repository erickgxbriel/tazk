package com.tazk.app.domain

import com.tazk.app.data.local.TaskPriority
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class ParsedTaskInput(
    val cleanedTitle: String,
    val dueDateEpochDay: Long? = null,
    val dueTimeMinutes: Int? = null,
    val durationMinutes: Int? = null,
    val priority: TaskPriority? = null,
    val tags: List<String> = emptyList()
)

object TaskNaturalLanguageParser {

    private val combiningMarksRegex = "\\p{Mn}+".toRegex()
    private val tagRegex = """(?:^|\s)#([a-zA-Z0-9_\u00C0-\u024F-]+)""".toRegex()
    private val priorityRegex = """(?i)(?:^|\s)!(alta|high|urgente|3|m[eé]dia|medium|med|2|baixa|low|baja|1)(?=\s|$)""".toRegex()
    private val colonRangeRegex = """(?i)(?:(?:às|as|at|a\s+las)\s+)?\b([01]?\d|2[0-3]):([0-5]\d)\s*[-–]\s*([01]?\d|2[0-3]):([0-5]\d)\b""".toRegex()
    private val hourRangeRegex = """(?i)(?:(?:às|as|at|a\s+las)\s+)?\b([01]?\d|2[0-3])h([0-5]\d)?\s*[-–]\s*([01]?\d|2[0-3])h([0-5]\d)?\b""".toRegex()
    private val colonTimeRegex = """(?i)(?:(?:às|as|at|a\s+las)\s+)?\b([01]?\d|2[0-3]):([0-5]\d)\b""".toRegex()
    private val hourTimeRegex = """(?i)(?:(?:às|as|at|a\s+las)\s+)?\b([01]?\d|2[0-3])h([0-5]\d)?\b""".toRegex()
    private val dateWordRegex = """(?i)(?:^|\s)(hoje|today|hoy|amanh[aã]|tomorrow|ma[nñ]ana|segunda(?:-feira)?|ter[cç]a(?:-feira)?|quarta(?:-feira)?|quinta(?:-feira)?|sexta(?:-feira)?|s[aá]bado|domingo|monday|tuesday|wednesday|thursday|friday|saturday|sunday|lunes|martes|mi[eé]rcoles|jueves|viernes)(?=\s|$)""".toRegex()
    private val multiSpaceRegex = """\s{2,}""".toRegex()

    fun parse(raw: String, today: LocalDate = LocalDate.now()): ParsedTaskInput {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ParsedTaskInput(cleanedTitle = "")

        var working = trimmed

        // 1. Extract #tags
        val extractedTags = mutableListOf<String>()
        working = tagRegex.replace(working) { match ->
            val cleanedTag = match.groupValues[1].trim().lowercase(Locale.ROOT)
            if (cleanedTag.isNotEmpty() && cleanedTag !in extractedTags) {
                extractedTags.add(cleanedTag)
            }
            " "
        }

        // 2. Extract !priority
        var detectedPriority: TaskPriority? = null
        working = priorityRegex.replace(working) { match ->
            val token = stripAccents(match.groupValues[1]).lowercase(Locale.ROOT)
            val parsed = when (token) {
                "alta", "high", "urgente", "3" -> TaskPriority.HIGH
                "media", "medium", "med", "2" -> TaskPriority.MEDIUM
                "baixa", "low", "baja", "1" -> TaskPriority.LOW
                else -> null
            }
            if (parsed != null && detectedPriority == null) {
                detectedPriority = parsed
                " "
            } else {
                match.value
            }
        }

        // 3. Extract time range (HH:mm-HH:mm / Xh-Yh) or single time (HH:mm or Xh / XhMM)
        var detectedTimeMinutes: Int? = null
        var detectedDurationMinutes: Int? = null
        val colonRangeMatch = colonRangeRegex.find(working)
        val hourRangeMatch = if (colonRangeMatch == null) hourRangeRegex.find(working) else null
        when {
            colonRangeMatch != null -> {
                val startMin = colonRangeMatch.groupValues[1].toInt() * 60 + colonRangeMatch.groupValues[2].toInt()
                val endMin = colonRangeMatch.groupValues[3].toInt() * 60 + colonRangeMatch.groupValues[4].toInt()
                detectedTimeMinutes = startMin
                if (endMin > startMin) detectedDurationMinutes = endMin - startMin
                working = working.removeRange(colonRangeMatch.range)
            }
            hourRangeMatch != null -> {
                val startMin = hourRangeMatch.groupValues[1].toInt() * 60 +
                    (hourRangeMatch.groupValues[2].takeIf { it.isNotEmpty() }?.toInt() ?: 0)
                val endMin = hourRangeMatch.groupValues[3].toInt() * 60 +
                    (hourRangeMatch.groupValues[4].takeIf { it.isNotEmpty() }?.toInt() ?: 0)
                detectedTimeMinutes = startMin
                if (endMin > startMin) detectedDurationMinutes = endMin - startMin
                working = working.removeRange(hourRangeMatch.range)
            }
            else -> {
                val colonMatch = colonTimeRegex.find(working)
                if (colonMatch != null) {
                    val h = colonMatch.groupValues[1].toInt()
                    val m = colonMatch.groupValues[2].toInt()
                    detectedTimeMinutes = h * 60 + m
                    working = working.removeRange(colonMatch.range)
                } else {
                    val hourMatch = hourTimeRegex.find(working)
                    if (hourMatch != null) {
                        val h = hourMatch.groupValues[1].toInt()
                        val m = hourMatch.groupValues[2].takeIf { it.isNotEmpty() }?.toInt() ?: 0
                        detectedTimeMinutes = h * 60 + m
                        working = working.removeRange(hourMatch.range)
                    }
                }
            }
        }

        // 4. Extract date keyword (today / tomorrow / weekday)
        var detectedDueEpochDay: Long? = null
        working = dateWordRegex.replace(working) { match ->
            if (detectedDueEpochDay != null) return@replace match.value
            val token = stripAccents(match.groupValues[1]).lowercase(Locale.ROOT)
            val epochDay = when {
                token in setOf("hoje", "today", "hoy") -> today.toEpochDay()
                token in setOf("amanha", "tomorrow", "manana") -> today.plusDays(1).toEpochDay()
                token.startsWith("segunda") || token == "monday" || token == "lunes" ->
                    today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).toEpochDay()
                token.startsWith("terca") || token == "tuesday" || token == "martes" ->
                    today.with(TemporalAdjusters.next(DayOfWeek.TUESDAY)).toEpochDay()
                token.startsWith("quarta") || token == "wednesday" || token == "miercoles" ->
                    today.with(TemporalAdjusters.next(DayOfWeek.WEDNESDAY)).toEpochDay()
                token.startsWith("quinta") || token == "thursday" || token == "jueves" ->
                    today.with(TemporalAdjusters.next(DayOfWeek.THURSDAY)).toEpochDay()
                token.startsWith("sexta") || token == "friday" || token == "viernes" ->
                    today.with(TemporalAdjusters.next(DayOfWeek.FRIDAY)).toEpochDay()
                token == "sabado" || token == "saturday" ->
                    today.with(TemporalAdjusters.next(DayOfWeek.SATURDAY)).toEpochDay()
                token == "domingo" || token == "sunday" ->
                    today.with(TemporalAdjusters.next(DayOfWeek.SUNDAY)).toEpochDay()
                else -> null
            }
            if (epochDay != null) {
                detectedDueEpochDay = epochDay
                " "
            } else {
                match.value
            }
        }

        if (detectedTimeMinutes != null && detectedDueEpochDay == null) {
            detectedDueEpochDay = today.toEpochDay()
        }

        val cleanedTitle = multiSpaceRegex.replace(working, " ").trim()
        return ParsedTaskInput(
            cleanedTitle = if (cleanedTitle.isNotEmpty()) cleanedTitle else trimmed,
            dueDateEpochDay = detectedDueEpochDay,
            dueTimeMinutes = detectedTimeMinutes,
            durationMinutes = detectedDurationMinutes,
            priority = detectedPriority,
            tags = extractedTags
        )
    }

    private fun stripAccents(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        return combiningMarksRegex.replace(decomposed, "")
    }
}
