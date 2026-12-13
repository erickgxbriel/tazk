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
import java.util.concurrent.atomic.AtomicLong

enum class NoteBlockType {
    PLAIN,
    H1,
    H2,
    H3,
    BULLET,
    NUMBERED,
    CHECKLIST,
    QUOTE,
    DIVIDER,
    CODE
}

enum class NoteInlineFormat {
    BOLD,
    ITALIC,
    UNDERLINE,
    STRIKE,
    HIGHLIGHT,
    CODE
}

data class NoteInlineSpan(
    val start: Int,
    val end: Int,
    val format: NoteInlineFormat
)

data class NoteBlock(
    val id: Long,
    val type: NoteBlockType = NoteBlockType.PLAIN,
    val checked: Boolean = false,
    val field: TextFieldValue = TextFieldValue(""),
    val spans: List<NoteInlineSpan> = emptyList()
)

object NoteBlockCodec {

    private val idCounter = AtomicLong(1L)
    fun nextId(): Long = idCounter.getAndIncrement()

    private val headingRegex = Regex("^\\s*(#{1,3})\\s+(.*)$")
    private val checklistRegex = Regex("^\\s*[-*]\\s+\\[([ xX])]\\s*(.*)$")
    private val bulletRegex = Regex("^\\s*[-*]\\s+(.*)$")
    private val numberedRegex = Regex("^\\s*\\d+\\.\\s+(.*)$")
    private val quoteRegex = Regex("^\\s*>\\s?(.*)$")
    private val dividerRegex = Regex("^\\s*---\\s*$")

    fun fromMarkdown(markdown: String): List<NoteBlock> {
        if (markdown.isEmpty()) {
            return listOf(NoteBlock(id = nextId(), type = NoteBlockType.PLAIN))
        }
        val lines = markdown.split('\n')
        val blocks = mutableListOf<NoteBlock>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.trim() == "```") {
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && lines[i].trim() != "```") {
                    codeLines.add(lines[i])
                    i++
                }
                val codeText = codeLines.joinToString("\n")
                blocks.add(
                    NoteBlock(
                        id = nextId(),
                        type = NoteBlockType.CODE,
                        field = TextFieldValue(codeText, TextRange(codeText.length))
                    )
                )
                i++
                continue
            }

            when {
                dividerRegex.matches(line) -> blocks.add(
                    NoteBlock(id = nextId(), type = NoteBlockType.DIVIDER)
                )
                headingRegex.matches(line) -> {
                    val m = headingRegex.matchEntire(line)!!
                    val type = when (m.groupValues[1].length) {
                        1 -> NoteBlockType.H1
                        2 -> NoteBlockType.H2
                        else -> NoteBlockType.H3
                    }
                    val (plain, spans) = parseInline(m.groupValues[2])
                    blocks.add(NoteBlock(id = nextId(), type = type, field = TextFieldValue(plain), spans = spans))
                }
                checklistRegex.matches(line) -> {
                    val m = checklistRegex.matchEntire(line)!!
                    val checked = m.groupValues[1].equals("x", ignoreCase = true)
                    val (plain, spans) = parseInline(m.groupValues[2])
                    blocks.add(
                        NoteBlock(
                            id = nextId(),
                            type = NoteBlockType.CHECKLIST,
                            checked = checked,
                            field = TextFieldValue(plain),
                            spans = spans
                        )
                    )
                }
                numberedRegex.matches(line) -> {
                    val m = numberedRegex.matchEntire(line)!!
                    val (plain, spans) = parseInline(m.groupValues[1])
                    blocks.add(
                        NoteBlock(id = nextId(), type = NoteBlockType.NUMBERED, field = TextFieldValue(plain), spans = spans)
                    )
                }
                bulletRegex.matches(line) -> {
                    val m = bulletRegex.matchEntire(line)!!
                    val (plain, spans) = parseInline(m.groupValues[1])
                    blocks.add(
                        NoteBlock(id = nextId(), type = NoteBlockType.BULLET, field = TextFieldValue(plain), spans = spans)
                    )
                }
                quoteRegex.matches(line) -> {
                    val m = quoteRegex.matchEntire(line)!!
                    val (plain, spans) = parseInline(m.groupValues[1])
                    blocks.add(
                        NoteBlock(id = nextId(), type = NoteBlockType.QUOTE, field = TextFieldValue(plain), spans = spans)
                    )
                }
                else -> {
                    val (plain, spans) = parseInline(line)
                    blocks.add(
                        NoteBlock(id = nextId(), type = NoteBlockType.PLAIN, field = TextFieldValue(plain), spans = spans)
                    )
                }
            }
            i++
        }
        return blocks.ifEmpty { listOf(NoteBlock(id = nextId(), type = NoteBlockType.PLAIN)) }
    }

    fun toMarkdown(blocks: List<NoteBlock>): String {
        if (blocks.size == 1 && blocks[0].type == NoteBlockType.PLAIN && blocks[0].field.text.isEmpty()) {
            return ""
        }
        var numCounter = 1
        return blocks.joinToString("\n") { block ->
            if (block.type != NoteBlockType.NUMBERED) numCounter = 1
            when (block.type) {
                NoteBlockType.DIVIDER -> "---"
                NoteBlockType.CODE -> "```\n${block.field.text}\n```"
                NoteBlockType.H1 -> "# ${serializeInline(block.field.text, block.spans)}"
                NoteBlockType.H2 -> "## ${serializeInline(block.field.text, block.spans)}"
                NoteBlockType.H3 -> "### ${serializeInline(block.field.text, block.spans)}"
                NoteBlockType.CHECKLIST -> {
                    val mark = if (block.checked) "x" else " "
                    "- [$mark] ${serializeInline(block.field.text, block.spans)}"
                }
                NoteBlockType.BULLET -> "- ${serializeInline(block.field.text, block.spans)}"
                NoteBlockType.NUMBERED -> {
                    val n = numCounter++
                    "$n. ${serializeInline(block.field.text, block.spans)}"
                }
                NoteBlockType.QUOTE -> "> ${serializeInline(block.field.text, block.spans)}"
                NoteBlockType.PLAIN -> serializeInline(block.field.text, block.spans)
            }
        }
    }

    fun toPlainSnippet(markdown: String, maxChars: Int = 140): String {
        val blocks = fromMarkdown(markdown)
        val joined = blocks
            .mapNotNull { b ->
                when (b.type) {
                    NoteBlockType.DIVIDER -> null
                    NoteBlockType.CHECKLIST -> "${if (b.checked) "☑" else "☐"} ${b.field.text}".trim()
                    NoteBlockType.BULLET -> "• ${b.field.text}".trim()
                    else -> b.field.text.trim()
                }
            }
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        return if (joined.length <= maxChars) joined else joined.take(maxChars).trimEnd() + "…"
    }

    fun applyTextChange(
        block: NoteBlock,
        nextField: TextFieldValue,
        activeFormats: Set<NoteInlineFormat>
    ): NoteBlock {
        val oldText = block.field.text
        val newText = nextField.text
        if (oldText == newText) {
            return block.copy(field = nextField)
        }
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
        val insertedCount = newSuffix - prefix

        val shifted = shiftSpans(block.spans, prefix, deletedCount, insertedCount).toMutableList()
        if (insertedCount > 0 && activeFormats.isNotEmpty() && block.type != NoteBlockType.CODE) {
            activeFormats.forEach { fmt ->
                shifted.add(NoteInlineSpan(prefix, prefix + insertedCount, fmt))
            }
        }
        return block.copy(field = nextField, spans = mergeSpans(shifted))
    }

    fun splitOnEnter(block: NoteBlock): List<NoteBlock> {
        val text = block.field.text
        // Empty list/checklist item -> exit list to PLAIN
        if (text.isEmpty() && block.type in setOf(NoteBlockType.CHECKLIST, NoteBlockType.BULLET, NoteBlockType.NUMBERED, NoteBlockType.QUOTE)) {
            return listOf(block.copy(type = NoteBlockType.PLAIN, checked = false))
        }
        val cursor = minOf(block.field.selection.start, block.field.selection.end).coerceIn(0, text.length)
        val beforeText = text.substring(0, cursor)
        val afterText = text.substring(cursor)

        val beforeSpans = block.spans.mapNotNull { s ->
            val end = minOf(s.end, cursor)
            if (s.start < end) s.copy(end = end) else null
        }
        val afterSpans = block.spans.mapNotNull { s ->
            val start = maxOf(s.start, cursor) - cursor
            val end = s.end - cursor
            if (start < end) s.copy(start = start, end = end) else null
        }

        val nextType = when (block.type) {
            NoteBlockType.CHECKLIST, NoteBlockType.BULLET, NoteBlockType.NUMBERED -> block.type
            else -> NoteBlockType.PLAIN
        }
        return listOf(
            block.copy(field = TextFieldValue(beforeText, TextRange(beforeText.length)), spans = mergeSpans(beforeSpans)),
            NoteBlock(
                id = nextId(),
                type = nextType,
                checked = false,
                field = TextFieldValue(afterText, TextRange(0)),
                spans = mergeSpans(afterSpans)
            )
        )
    }

    fun toggleInlineFormat(
        block: NoteBlock,
        format: NoteInlineFormat,
        activeFormats: Set<NoteInlineFormat>
    ): Pair<NoteBlock, Set<NoteInlineFormat>> {
        val sel = block.field.selection
        val start = minOf(sel.start, sel.end)
        val end = maxOf(sel.start, sel.end)
        if (start == end) {
            val nextActive = if (format in activeFormats) activeFormats - format else activeFormats + format
            return block to nextActive
        }
        val allCovered = (start until end).all { idx ->
            block.spans.any { it.format == format && idx in it.start until it.end }
        }
        val nextSpans = if (allCovered) {
            removeFormatInRange(block.spans, start, end, format)
        } else {
            mergeSpans(block.spans + NoteInlineSpan(start, end, format))
        }
        return block.copy(spans = nextSpans) to activeFormats
    }

    fun buildVisualText(block: NoteBlock): AnnotatedString {
        val text = block.field.text
        return buildAnnotatedString {
            append(text)
            if (block.type == NoteBlockType.CHECKLIST && block.checked && text.isNotEmpty()) {
                addStyle(
                    SpanStyle(color = Color(0xFF71717A), textDecoration = TextDecoration.LineThrough),
                    0,
                    text.length
                )
            }
            block.spans.forEach { span ->
                val s = span.start.coerceIn(0, text.length)
                val e = span.end.coerceIn(s, text.length)
                if (s < e) {
                    val style = when (span.format) {
                        NoteInlineFormat.BOLD -> SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFFF5F5F7))
                        NoteInlineFormat.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                        NoteInlineFormat.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                        NoteInlineFormat.STRIKE -> SpanStyle(textDecoration = TextDecoration.LineThrough, color = Color(0xFFA1A1AA))
                        NoteInlineFormat.HIGHLIGHT -> SpanStyle(background = Color(0x45FBBF24), color = Color(0xFFF5F5F7))
                        NoteInlineFormat.CODE -> SpanStyle(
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

    private fun parseInline(raw: String): Pair<String, List<NoteInlineSpan>> {
        val out = StringBuilder()
        val spans = mutableListOf<NoteInlineSpan>()
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("**", i) -> {
                    val close = raw.indexOf("**", i + 2)
                    if (close != -1 && close > i + 2) {
                        val s = out.length
                        out.append(raw.substring(i + 2, close))
                        spans.add(NoteInlineSpan(s, out.length, NoteInlineFormat.BOLD))
                        i = close + 2
                    } else {
                        out.append(raw[i]); i++
                    }
                }
                raw.startsWith("<u>", i) -> {
                    val close = raw.indexOf("</u>", i + 3)
                    if (close != -1 && close > i + 3) {
                        val s = out.length
                        out.append(raw.substring(i + 3, close))
                        spans.add(NoteInlineSpan(s, out.length, NoteInlineFormat.UNDERLINE))
                        i = close + 4
                    } else {
                        out.append(raw[i]); i++
                    }
                }
                raw.startsWith("~~", i) -> {
                    val close = raw.indexOf("~~", i + 2)
                    if (close != -1 && close > i + 2) {
                        val s = out.length
                        out.append(raw.substring(i + 2, close))
                        spans.add(NoteInlineSpan(s, out.length, NoteInlineFormat.STRIKE))
                        i = close + 2
                    } else {
                        out.append(raw[i]); i++
                    }
                }
                raw.startsWith("==", i) -> {
                    val close = raw.indexOf("==", i + 2)
                    if (close != -1 && close > i + 2) {
                        val s = out.length
                        out.append(raw.substring(i + 2, close))
                        spans.add(NoteInlineSpan(s, out.length, NoteInlineFormat.HIGHLIGHT))
                        i = close + 2
                    } else {
                        out.append(raw[i]); i++
                    }
                }
                raw[i] == '`' -> {
                    val close = raw.indexOf('`', i + 1)
                    if (close != -1 && close > i + 1) {
                        val s = out.length
                        out.append(raw.substring(i + 1, close))
                        spans.add(NoteInlineSpan(s, out.length, NoteInlineFormat.CODE))
                        i = close + 1
                    } else {
                        out.append(raw[i]); i++
                    }
                }
                raw[i] == '*' && !(i + 1 < raw.length && raw[i + 1] == '*') -> {
                    var searchFrom = i + 1
                    var close = -1
                    while (searchFrom < raw.length) {
                        val cand = raw.indexOf('*', searchFrom)
                        if (cand == -1) break
                        if (cand + 1 < raw.length && raw[cand + 1] == '*') searchFrom = cand + 2
                        else { close = cand; break }
                    }
                    if (close != -1 && close > i + 1) {
                        val s = out.length
                        out.append(raw.substring(i + 1, close))
                        spans.add(NoteInlineSpan(s, out.length, NoteInlineFormat.ITALIC))
                        i = close + 1
                    } else {
                        out.append(raw[i]); i++
                    }
                }
                else -> { out.append(raw[i]); i++ }
            }
        }
        return out.toString() to mergeSpans(spans)
    }

    private fun serializeInline(text: String, spans: List<NoteInlineSpan>): String {
        if (text.isEmpty() || spans.isEmpty()) return text
        val out = StringBuilder()
        var current = emptySet<NoteInlineFormat>()
        for (idx in text.indices) {
            val next = spans.filter { idx in it.start until it.end }.map { it.format }.toSet()
            if (next != current) {
                closeDelims(out, current - next)
                openDelims(out, next - current)
                current = next
            }
            out.append(text[idx])
        }
        closeDelims(out, current)
        return out.toString()
    }

    private fun openDelims(out: StringBuilder, formats: Set<NoteInlineFormat>) {
        if (NoteInlineFormat.BOLD in formats) out.append("**")
        if (NoteInlineFormat.ITALIC in formats) out.append("*")
        if (NoteInlineFormat.UNDERLINE in formats) out.append("<u>")
        if (NoteInlineFormat.STRIKE in formats) out.append("~~")
        if (NoteInlineFormat.HIGHLIGHT in formats) out.append("==")
        if (NoteInlineFormat.CODE in formats) out.append("`")
    }

    private fun closeDelims(out: StringBuilder, formats: Set<NoteInlineFormat>) {
        if (NoteInlineFormat.CODE in formats) out.append("`")
        if (NoteInlineFormat.HIGHLIGHT in formats) out.append("==")
        if (NoteInlineFormat.STRIKE in formats) out.append("~~")
        if (NoteInlineFormat.UNDERLINE in formats) out.append("</u>")
        if (NoteInlineFormat.ITALIC in formats) out.append("*")
        if (NoteInlineFormat.BOLD in formats) out.append("**")
    }

    private fun shiftSpans(
        spans: List<NoteInlineSpan>,
        editPos: Int,
        deletedCount: Int,
        insertedCount: Int
    ): List<NoteInlineSpan> {
        val editEnd = editPos + deletedCount
        val delta = insertedCount - deletedCount
        val out = mutableListOf<NoteInlineSpan>()
        for (span in spans) {
            when {
                span.end <= editPos -> out.add(span)
                span.start >= editEnd -> out.add(span.copy(start = span.start + delta, end = span.end + delta))
                else -> {
                    val newStart = minOf(span.start, editPos)
                    val newEnd = if (span.end <= editEnd) editPos else span.end + delta
                    if (newEnd > newStart) out.add(span.copy(start = newStart, end = newEnd))
                }
            }
        }
        return mergeSpans(out)
    }

    private fun removeFormatInRange(
        spans: List<NoteInlineSpan>,
        start: Int,
        end: Int,
        format: NoteInlineFormat
    ): List<NoteInlineSpan> {
        val out = mutableListOf<NoteInlineSpan>()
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

    private fun mergeSpans(spans: List<NoteInlineSpan>): List<NoteInlineSpan> {
        if (spans.isEmpty()) return emptyList()
        val out = mutableListOf<NoteInlineSpan>()
        for (format in NoteInlineFormat.entries) {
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

class NoteBlockVisualTransformation(
    private val blockProvider: () -> NoteBlock
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val block = blockProvider()
        val visual = if (block.field.text == text.text) {
            NoteBlockCodec.buildVisualText(block)
        } else {
            text
        }
        return TransformedText(text = visual, offsetMapping = OffsetMapping.Identity)
    }
}
