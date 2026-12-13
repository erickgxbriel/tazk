package com.tazk.app.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

enum class InlineFormat {
    BOLD,
    ITALIC,
    STRIKE,
    CODE
}

enum class HeadingLevel {
    H1,
    H2,
    H3
}

data class InlineSpan(
    val start: Int,
    val end: Int,
    val format: InlineFormat
)

data class RichNoteState(
    val field: TextFieldValue,
    val spans: List<InlineSpan> = emptyList(),
    val headings: Map<Int, HeadingLevel> = emptyMap(),
    val activeFormats: Set<InlineFormat> = emptySet()
)

object RichNoteCodec {

    private val headingRegex = Regex("^\\s*(#{1,3})\\s+(.*)$")
    private val checklistRegex = Regex("^\\s*[-*]\\s+\\[([ xX])]\\s*(.*)$")
    private val bulletRegex = Regex("^\\s*[-*]\\s+(.*)$")
    private val quoteRegex = Regex("^\\s*>\\s?(.*)$")

    fun fromMarkdown(markdown: String): RichNoteState {
        if (markdown.isEmpty()) {
            return RichNoteState(field = TextFieldValue(""))
        }
        val out = StringBuilder()
        val spans = mutableListOf<InlineSpan>()
        val headings = mutableMapOf<Int, HeadingLevel>()
        val lines = markdown.split('\n')

        for (lineIdx in lines.indices) {
            val line = lines[lineIdx]
            val body: String
            when {
                headingRegex.matches(line) -> {
                    val m = headingRegex.matchEntire(line)!!
                    headings[lineIdx] = when (m.groupValues[1].length) {
                        1 -> HeadingLevel.H1
                        2 -> HeadingLevel.H2
                        else -> HeadingLevel.H3
                    }
                    body = m.groupValues[2]
                }
                checklistRegex.matches(line) -> {
                    val m = checklistRegex.matchEntire(line)!!
                    val checked = m.groupValues[1].equals("x", ignoreCase = true)
                    out.append(if (checked) "☑ " else "☐ ")
                    body = m.groupValues[2]
                }
                quoteRegex.matches(line) -> {
                    val m = quoteRegex.matchEntire(line)!!
                    out.append("│ ")
                    body = m.groupValues[1]
                }
                bulletRegex.matches(line) -> {
                    val m = bulletRegex.matchEntire(line)!!
                    out.append("• ")
                    body = m.groupValues[1]
                }
                else -> body = line
            }

            parseInlineInto(body, out, spans)
            if (lineIdx < lines.lastIndex) {
                out.append('\n')
            }
        }

        val text = out.toString()
        return RichNoteState(
            field = TextFieldValue(text = text, selection = TextRange(text.length)),
            spans = mergeSpans(spans),
            headings = headings
        )
    }

    private fun parseInlineInto(
        raw: String,
        out: StringBuilder,
        spans: MutableList<InlineSpan>
    ) {
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("**", i) -> {
                    val close = raw.indexOf("**", i + 2)
                    if (close != -1 && close > i + 2) {
                        val s = out.length
                        out.append(raw.substring(i + 2, close))
                        spans.add(InlineSpan(s, out.length, InlineFormat.BOLD))
                        i = close + 2
                    } else {
                        out.append(raw[i])
                        i++
                    }
                }
                raw.startsWith("~~", i) -> {
                    val close = raw.indexOf("~~", i + 2)
                    if (close != -1 && close > i + 2) {
                        val s = out.length
                        out.append(raw.substring(i + 2, close))
                        spans.add(InlineSpan(s, out.length, InlineFormat.STRIKE))
                        i = close + 2
                    } else {
                        out.append(raw[i])
                        i++
                    }
                }
                raw[i] == '`' -> {
                    val close = raw.indexOf('`', i + 1)
                    if (close != -1 && close > i + 1) {
                        val s = out.length
                        out.append(raw.substring(i + 1, close))
                        spans.add(InlineSpan(s, out.length, InlineFormat.CODE))
                        i = close + 1
                    } else {
                        out.append(raw[i])
                        i++
                    }
                }
                raw[i] == '*' && !(i + 1 < raw.length && raw[i + 1] == '*') -> {
                    var searchFrom = i + 1
                    var close = -1
                    while (searchFrom < raw.length) {
                        val cand = raw.indexOf('*', searchFrom)
                        if (cand == -1) break
                        if (cand + 1 < raw.length && raw[cand + 1] == '*') {
                            searchFrom = cand + 2
                        } else {
                            close = cand
                            break
                        }
                    }
                    if (close != -1 && close > i + 1) {
                        val s = out.length
                        out.append(raw.substring(i + 1, close))
                        spans.add(InlineSpan(s, out.length, InlineFormat.ITALIC))
                        i = close + 1
                    } else {
                        out.append(raw[i])
                        i++
                    }
                }
                else -> {
                    out.append(raw[i])
                    i++
                }
            }
        }
    }

    fun toMarkdown(state: RichNoteState): String {
        val text = state.field.text
        if (text.isEmpty() && state.headings.isEmpty()) return ""
        val lines = text.split('\n')
        val result = StringBuilder()
        var lineStart = 0

        for (lineIdx in lines.indices) {
            val line = lines[lineIdx]
            val heading = state.headings[lineIdx]
            val bodyStartInLine: Int
            when {
                heading != null -> {
                    result.append(
                        when (heading) {
                            HeadingLevel.H1 -> "# "
                            HeadingLevel.H2 -> "## "
                            HeadingLevel.H3 -> "### "
                        }
                    )
                    bodyStartInLine = 0
                }
                line.startsWith("☐ ") -> {
                    result.append("- [ ] ")
                    bodyStartInLine = 2
                }
                line.startsWith("☑ ") -> {
                    result.append("- [x] ")
                    bodyStartInLine = 2
                }
                line.startsWith("• ") -> {
                    result.append("- ")
                    bodyStartInLine = 2
                }
                line.startsWith("│ ") -> {
                    result.append("> ")
                    bodyStartInLine = 2
                }
                else -> bodyStartInLine = 0
            }

            val absStart = lineStart + bodyStartInLine
            val absEnd = lineStart + line.length
            appendFormattedRange(result, text, absStart, absEnd, state.spans)

            if (lineIdx < lines.lastIndex) result.append('\n')
            lineStart += line.length + 1
        }
        return result.toString()
    }

    private fun appendFormattedRange(
        out: StringBuilder,
        text: String,
        start: Int,
        end: Int,
        spans: List<InlineSpan>
    ) {
        if (start >= end) return
        val activeAt = { idx: Int ->
            spans.filter { idx in it.start until it.end }.map { it.format }.toSet()
        }
        var currentFormats = emptySet<InlineFormat>()
        for (idx in start until end) {
            val nextFormats = activeAt(idx)
            if (nextFormats != currentFormats) {
                closeDelimiters(out, currentFormats - nextFormats)
                openDelimiters(out, nextFormats - currentFormats)
                currentFormats = nextFormats
            }
            out.append(text[idx])
        }
        closeDelimiters(out, currentFormats)
    }

    private fun openDelimiters(out: StringBuilder, formats: Set<InlineFormat>) {
        if (InlineFormat.BOLD in formats) out.append("**")
        if (InlineFormat.ITALIC in formats) out.append("*")
        if (InlineFormat.STRIKE in formats) out.append("~~")
        if (InlineFormat.CODE in formats) out.append("`")
    }

    private fun closeDelimiters(out: StringBuilder, formats: Set<InlineFormat>) {
        if (InlineFormat.CODE in formats) out.append("`")
        if (InlineFormat.STRIKE in formats) out.append("~~")
        if (InlineFormat.ITALIC in formats) out.append("*")
        if (InlineFormat.BOLD in formats) out.append("**")
    }

    fun applyTextChange(current: RichNoteState, nextField: TextFieldValue): RichNoteState {
        val oldText = current.field.text
        var newText = nextField.text
        var newSelection = nextField.selection

        if (oldText == newText) {
            val cursor = minOf(newSelection.start, newSelection.end)
            val formatsAtCursor = if (newSelection.collapsed && cursor > 0) {
                current.spans.filter { (cursor - 1) in it.start until it.end }.map { it.format }.toSet()
            } else {
                current.activeFormats
            }
            return current.copy(field = nextField, activeFormats = formatsAtCursor)
        }

        // Compute common prefix & suffix
        var prefix = 0
        val minLen = minOf(oldText.length, newText.length)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++

        var oldSuffix = oldText.length
        var newSuffix = newText.length
        while (oldSuffix > prefix && newSuffix > prefix && oldText[oldSuffix - 1] == newText[newSuffix - 1]) {
            oldSuffix--
            newSuffix--
        }

        val deletedCount = oldSuffix - prefix
        var insertedCount = newSuffix - prefix

        // Auto-continue bullet or checklist on Enter
        var autoPrefixInserted = false
        if (deletedCount == 0 && insertedCount == 1 && newText[prefix] == '\n') {
            val prevLineStart = oldText.lastIndexOf('\n', (prefix - 1).coerceAtLeast(0)).let {
                if (it == -1 || prefix == 0) 0 else it + 1
            }
            val prevLine = oldText.substring(prevLineStart, prefix)
            val cont = when {
                prevLine == "☐ " || prevLine == "☑ " || prevLine == "• " -> null // exit list
                prevLine.startsWith("☐ ") || prevLine.startsWith("☑ ") -> "☐ "
                prevLine.startsWith("• ") -> "• "
                else -> ""
            }
            if (cont == null) {
                // Remove empty list prefix on previous line
                newText = newText.removeRange(prevLineStart, prefix + 1)
                val nextCursor = prevLineStart
                newSelection = TextRange(nextCursor)
                val delta = -(prefix + 1 - prevLineStart)
                val adjustedSpans = shiftSpans(current.spans, prevLineStart, prefix + 1 - prevLineStart, 0)
                val adjustedHeadings = shiftHeadings(current.headings, oldText, newText, prevLineStart, prefix + 1 - prevLineStart, 0)
                return current.copy(
                    field = TextFieldValue(newText, newSelection),
                    spans = adjustedSpans,
                    headings = adjustedHeadings
                )
            } else if (cont.isNotEmpty()) {
                newText = newText.replaceRange(prefix + 1, prefix + 1, cont)
                newSelection = TextRange(prefix + 1 + cont.length)
                insertedCount += cont.length
                autoPrefixInserted = true
            }
        }

        val adjustedSpans = shiftSpans(current.spans, prefix, deletedCount, insertedCount).toMutableList()
        if (insertedCount > 0 && !autoPrefixInserted && current.activeFormats.isNotEmpty()) {
            current.activeFormats.forEach { fmt ->
                adjustedSpans.add(InlineSpan(prefix, prefix + insertedCount, fmt))
            }
        }
        val adjustedHeadings = shiftHeadings(current.headings, oldText, newText, prefix, deletedCount, insertedCount)

        return current.copy(
            field = TextFieldValue(newText, newSelection),
            spans = mergeSpans(adjustedSpans),
            headings = adjustedHeadings
        )
    }

    fun toggleInlineFormat(current: RichNoteState, format: InlineFormat): RichNoteState {
        val sel = current.field.selection
        val start = minOf(sel.start, sel.end)
        val end = maxOf(sel.start, sel.end)

        if (start == end) {
            val nextActive = if (format in current.activeFormats) {
                current.activeFormats - format
            } else {
                current.activeFormats + format
            }
            return current.copy(activeFormats = nextActive)
        }

        val allCovered = (start until end).all { idx ->
            current.spans.any { it.format == format && idx in it.start until it.end }
        }

        val nextSpans = if (allCovered) {
            removeFormatInRange(current.spans, start, end, format)
        } else {
            mergeSpans(current.spans + InlineSpan(start, end, format))
        }
        return current.copy(spans = nextSpans)
    }

    fun toggleHeading(current: RichNoteState, level: HeadingLevel): RichNoteState {
        val text = current.field.text
        val cursor = minOf(current.field.selection.start, current.field.selection.end).coerceIn(0, text.length)
        val lineIdx = text.substring(0, cursor).count { it == '\n' }
        val nextHeadings = current.headings.toMutableMap()
        if (nextHeadings[lineIdx] == level) {
            nextHeadings.remove(lineIdx)
        } else {
            nextHeadings[lineIdx] = level
        }
        return current.copy(headings = nextHeadings)
    }

    fun toggleLinePrefix(current: RichNoteState, prefix: String): RichNoteState {
        val text = current.field.text
        val cursor = minOf(current.field.selection.start, current.field.selection.end).coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let {
            if (it == -1 || cursor == 0) 0 else it + 1
        }
        val lineEnd = text.indexOf('\n', cursor).let { if (it == -1) text.length else it }
        val line = text.substring(lineStart, lineEnd)

        val (newLine, deletedLen, insertedLen) = when {
            prefix == "☐ " && line.startsWith("☐ ") -> Triple("☑ " + line.removePrefix("☐ "), 2, 2)
            prefix == "☐ " && line.startsWith("☑ ") -> Triple(line.removePrefix("☑ "), 2, 0)
            line.startsWith(prefix) -> Triple(line.removePrefix(prefix), prefix.length, 0)
            else -> Triple(prefix + line, 0, prefix.length)
        }

        val updatedText = text.replaceRange(lineStart, lineEnd, newLine)
        val newCursor = (cursor + insertedLen - deletedLen).coerceIn(lineStart, lineStart + newLine.length)
        val shiftedSpans = shiftSpans(current.spans, lineStart, deletedLen, insertedLen)
        return current.copy(
            field = TextFieldValue(updatedText, TextRange(newCursor)),
            spans = shiftedSpans
        )
    }

    fun buildVisualText(state: RichNoteState): AnnotatedString {
        val text = state.field.text
        return buildAnnotatedString {
            append(text)
            val lines = text.split('\n')
            var lineStart = 0
            for (lineIdx in lines.indices) {
                val line = lines[lineIdx]
                val lineEnd = lineStart + line.length
                when (state.headings[lineIdx]) {
                    HeadingLevel.H1 -> addStyle(
                        SpanStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5F7)),
                        lineStart,
                        lineEnd
                    )
                    HeadingLevel.H2 -> addStyle(
                        SpanStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF5F5F7)),
                        lineStart,
                        lineEnd
                    )
                    HeadingLevel.H3 -> addStyle(
                        SpanStyle(fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF5F5F7)),
                        lineStart,
                        lineEnd
                    )
                    null -> when {
                        line.startsWith("☐ ") -> addStyle(
                            SpanStyle(color = Color(0xFF60A5FA), fontWeight = FontWeight.SemiBold),
                            lineStart,
                            (lineStart + 1).coerceAtMost(lineEnd)
                        )
                        line.startsWith("☑ ") -> {
                            addStyle(
                                SpanStyle(color = Color(0xFF4ADE80), fontWeight = FontWeight.SemiBold),
                                lineStart,
                                (lineStart + 1).coerceAtMost(lineEnd)
                            )
                            if (line.length > 2) {
                                addStyle(
                                    SpanStyle(color = Color(0xFFA1A1AA), textDecoration = TextDecoration.LineThrough),
                                    lineStart + 2,
                                    lineEnd
                                )
                            }
                        }
                        line.startsWith("• ") -> addStyle(
                            SpanStyle(color = Color(0xFFA1A1AA), fontWeight = FontWeight.Bold),
                            lineStart,
                            (lineStart + 1).coerceAtMost(lineEnd)
                        )
                        line.startsWith("│ ") -> {
                            addStyle(
                                SpanStyle(color = Color(0xFF71717A), fontWeight = FontWeight.Bold),
                                lineStart,
                                (lineStart + 1).coerceAtMost(lineEnd)
                            )
                            if (line.length > 2) {
                                addStyle(
                                    SpanStyle(color = Color(0xFFA1A1AA), fontStyle = FontStyle.Italic),
                                    lineStart + 2,
                                    lineEnd
                                )
                            }
                        }
                    }
                }
                lineStart += line.length + 1
            }

            state.spans.forEach { span ->
                val s = span.start.coerceIn(0, text.length)
                val e = span.end.coerceIn(s, text.length)
                if (s < e) {
                    val style = when (span.format) {
                        InlineFormat.BOLD -> SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFFF5F5F7))
                        InlineFormat.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                        InlineFormat.STRIKE -> SpanStyle(textDecoration = TextDecoration.LineThrough, color = Color(0xFFA1A1AA))
                        InlineFormat.CODE -> SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = Color(0xFF1F2026),
                            color = Color(0xFFE4E4E7)
                        )
                    }
                    addStyle(style, s, e)
                }
            }
        }
    }

    private fun shiftSpans(
        spans: List<InlineSpan>,
        editPos: Int,
        deletedCount: Int,
        insertedCount: Int
    ): List<InlineSpan> {
        val editEnd = editPos + deletedCount
        val delta = insertedCount - deletedCount
        val out = mutableListOf<InlineSpan>()
        for (span in spans) {
            when {
                span.end <= editPos -> out.add(span)
                span.start >= editEnd -> out.add(span.copy(start = span.start + delta, end = span.end + delta))
                else -> {
                    val newStart = minOf(span.start, editPos)
                    val newEnd = if (span.end <= editEnd) editPos else span.end + delta
                    if (newEnd > newStart) {
                        out.add(span.copy(start = newStart, end = newEnd))
                    }
                }
            }
        }
        return mergeSpans(out)
    }

    private fun shiftHeadings(
        headings: Map<Int, HeadingLevel>,
        oldText: String,
        newText: String,
        editPos: Int,
        deletedCount: Int,
        insertedCount: Int
    ): Map<Int, HeadingLevel> {
        if (headings.isEmpty()) return emptyMap()
        val editLine = oldText.substring(0, editPos.coerceIn(0, oldText.length)).count { it == '\n' }
        val deletedNewlines = oldText.substring(
            editPos.coerceIn(0, oldText.length),
            (editPos + deletedCount).coerceIn(0, oldText.length)
        ).count { it == '\n' }
        val insertedNewlines = newText.substring(
            editPos.coerceIn(0, newText.length),
            (editPos + insertedCount).coerceIn(0, newText.length)
        ).count { it == '\n' }
        val lineDelta = insertedNewlines - deletedNewlines
        if (deletedNewlines == 0 && insertedNewlines == 0) return headings
        val out = mutableMapOf<Int, HeadingLevel>()
        headings.forEach { (line, lvl) ->
            when {
                line < editLine -> out[line] = lvl
                line == editLine -> {
                    // If Enter pressed at start of heading line, shift heading down
                    val lineStart = oldText.lastIndexOf('\n', (editPos - 1).coerceAtLeast(0)).let {
                        if (it == -1 || editPos == 0) 0 else it + 1
                    }
                    if (editPos == lineStart && insertedNewlines > 0 && deletedNewlines == 0) {
                        out[line + insertedNewlines] = lvl
                    } else {
                        out[line] = lvl
                    }
                }
                deletedNewlines > 0 && line <= editLine + deletedNewlines -> Unit
                else -> out[(line + lineDelta).coerceAtLeast(0)] = lvl
            }
        }
        return out
    }

    private fun removeFormatInRange(
        spans: List<InlineSpan>,
        start: Int,
        end: Int,
        format: InlineFormat
    ): List<InlineSpan> {
        val out = mutableListOf<InlineSpan>()
        for (span in spans) {
            if (span.format != format || span.end <= start || span.start >= end) {
                out.add(span)
            } else {
                if (span.start < start) out.add(span.copy(end = start))
                if (span.end > end) out.add(span.copy(start = end))
            }
        }
        return mergeSpans(out)
    }

    private fun mergeSpans(spans: List<InlineSpan>): List<InlineSpan> {
        if (spans.isEmpty()) return emptyList()
        val out = mutableListOf<InlineSpan>()
        for (format in InlineFormat.entries) {
            val sorted = spans.filter { it.format == format && it.end > it.start }.sortedBy { it.start }
            for (span in sorted) {
                val last = out.lastOrNull()
                if (last != null && last.format == format && span.start <= last.end) {
                    out[out.lastIndex] = last.copy(end = maxOf(last.end, span.end))
                } else {
                    out.add(span)
                }
            }
        }
        return out
    }
}

class RichNoteVisualTransformation(
    private val stateProvider: () -> RichNoteState
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val state = stateProvider()
        val visual = if (state.field.text == text.text) {
            RichNoteCodec.buildVisualText(state)
        } else {
            text
        }
        return TransformedText(
            text = visual,
            offsetMapping = OffsetMapping.Identity
        )
    }
}
