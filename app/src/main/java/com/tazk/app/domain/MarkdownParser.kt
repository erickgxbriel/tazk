package com.tazk.app.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

sealed interface MarkdownBlock {
    val lineIndex: Int

    data class Heading(override val lineIndex: Int, val level: Int, val text: AnnotatedString) : MarkdownBlock
    data class ChecklistItem(override val lineIndex: Int, val checked: Boolean, val text: AnnotatedString) : MarkdownBlock
    data class BulletItem(override val lineIndex: Int, val text: AnnotatedString) : MarkdownBlock
    data class Quote(override val lineIndex: Int, val text: AnnotatedString) : MarkdownBlock
    data class CodeBlock(override val lineIndex: Int, val code: String) : MarkdownBlock
    data class Paragraph(override val lineIndex: Int, val text: AnnotatedString) : MarkdownBlock
    data class Blank(override val lineIndex: Int) : MarkdownBlock
}

object MarkdownParser {

    private val headingRegex = Regex("^\\s*(#{1,3})\\s+(.+)$")
    private val checklistRegex = Regex("^(\\s*[-*]\\s+)\\[([ xX])]\\s*(.*)$")
    private val bulletRegex = Regex("^\\s*[-*]\\s+(.+)$")
    private val quoteRegex = Regex("^\\s*>\\s?(.*)$")

    fun parseBlocks(markdown: String): List<MarkdownBlock> {
        if (markdown.isEmpty()) return emptyList()
        val lines = markdown.split('\n')
        val blocks = mutableListOf<MarkdownBlock>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()
            when {
                trimmed.startsWith("```") -> {
                    val startLine = i
                    i++
                    val codeLines = mutableListOf<String>()
                    while (i < lines.size && !lines[i].trim().startsWith("```")) {
                        codeLines.add(lines[i])
                        i++
                    }
                    blocks.add(MarkdownBlock.CodeBlock(startLine, codeLines.joinToString("\n")))
                }
                trimmed.isEmpty() -> blocks.add(MarkdownBlock.Blank(i))
                checklistRegex.matches(line) -> {
                    val match = checklistRegex.matchEntire(line)!!
                    val checked = match.groupValues[2].equals("x", ignoreCase = true)
                    blocks.add(MarkdownBlock.ChecklistItem(i, checked, parseInline(match.groupValues[3])))
                }
                headingRegex.matches(line) -> {
                    val match = headingRegex.matchEntire(line)!!
                    val level = match.groupValues[1].length
                    blocks.add(MarkdownBlock.Heading(i, level, parseInline(match.groupValues[2])))
                }
                quoteRegex.matches(line) -> {
                    val match = quoteRegex.matchEntire(line)!!
                    blocks.add(MarkdownBlock.Quote(i, parseInline(match.groupValues[1])))
                }
                bulletRegex.matches(line) -> {
                    val match = bulletRegex.matchEntire(line)!!
                    blocks.add(MarkdownBlock.BulletItem(i, parseInline(match.groupValues[1])))
                }
                else -> blocks.add(MarkdownBlock.Paragraph(i, parseInline(line)))
            }
            i++
        }
        return blocks
    }

    fun parseInline(raw: String): AnnotatedString {
        return buildAnnotatedString {
            var idx = 0
            while (idx < raw.length) {
                when {
                    raw.startsWith("**", idx) -> {
                        val end = raw.indexOf("**", idx + 2)
                        if (end != -1) {
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                            append(raw.substring(idx + 2, end))
                            pop()
                            idx = end + 2
                        } else {
                            append(raw[idx])
                            idx++
                        }
                    }
                    raw.startsWith("~~", idx) -> {
                        val end = raw.indexOf("~~", idx + 2)
                        if (end != -1) {
                            pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                            append(raw.substring(idx + 2, end))
                            pop()
                            idx = end + 2
                        } else {
                            append(raw[idx])
                            idx++
                        }
                    }
                    raw[idx] == '`' -> {
                        val end = raw.indexOf('`', idx + 1)
                        if (end != -1) {
                            pushStyle(
                                SpanStyle(
                                    fontFamily = FontFamily.Monospace,
                                    background = Color(0xFF1F2026),
                                    color = Color(0xFFE4E4E7)
                                )
                            )
                            append(raw.substring(idx + 1, end))
                            pop()
                            idx = end + 1
                        } else {
                            append(raw[idx])
                            idx++
                        }
                    }
                    raw[idx] == '*' -> {
                        val end = raw.indexOf('*', idx + 1)
                        if (end != -1 && end > idx + 1) {
                            pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                            append(raw.substring(idx + 1, end))
                            pop()
                            idx = end + 1
                        } else {
                            append(raw[idx])
                            idx++
                        }
                    }
                    else -> {
                        append(raw[idx])
                        idx++
                    }
                }
            }
        }
    }

    fun toggleChecklistLine(markdown: String, lineIndex: Int): String {
        val lines = markdown.split('\n').toMutableList()
        if (lineIndex !in lines.indices) return markdown
        val match = checklistRegex.matchEntire(lines[lineIndex]) ?: return markdown
        val prefix = match.groupValues[1]
        val wasChecked = match.groupValues[2].equals("x", ignoreCase = true)
        val body = match.groupValues[3]
        val nextMark = if (wasChecked) " " else "x"
        lines[lineIndex] = "$prefix[$nextMark] $body".trimEnd()
        return lines.joinToString("\n")
    }

    fun previewSnippet(markdown: String, maxChars: Int = 140): String {
        val plain = RichNoteCodec.fromMarkdown(markdown).field.text
        val cleaned = plain
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("```") }
            .joinToString(" · ")
        return if (cleaned.length <= maxChars) cleaned else cleaned.take(maxChars).trimEnd() + "…"
    }

    fun transformForEditor(raw: String): TransformedText {
        val origToTrans = IntArray(raw.length + 1)
        val transToOrig = ArrayList<Int>(raw.length + 1)
        val builder = AnnotatedString.Builder()

        fun emitChar(origIdx: Int, ch: Char, style: SpanStyle? = null) {
            origToTrans[origIdx] = builder.length
            transToOrig.add(origIdx)
            if (style != null) {
                builder.pushStyle(style)
                builder.append(ch)
                builder.pop()
            } else {
                builder.append(ch)
            }
        }

        fun skipRange(fromOrig: Int, toOrigExclusive: Int) {
            val transPos = builder.length
            for (i in fromOrig until toOrigExclusive) {
                origToTrans[i] = transPos
            }
        }

        fun replaceRange(fromOrig: Int, toOrigExclusive: Int, replacement: String, style: SpanStyle? = null) {
            val transPos = builder.length
            for (i in fromOrig until toOrigExclusive) {
                origToTrans[i] = transPos
            }
            if (style != null) builder.pushStyle(style)
            for (ch in replacement) {
                transToOrig.add(fromOrig)
                builder.append(ch)
            }
            if (style != null) builder.pop()
        }

        var lineStart = 0
        val lines = raw.split('\n')
        for (lineIdx in lines.indices) {
            val line = lines[lineIdx]
            var i = 0
            var lineStyle: SpanStyle? = null
            var isCheckedLine = false

            val headingMatch = headingRegex.matchEntire(line)
            val checklistMatch = checklistRegex.matchEntire(line)
            when {
                headingMatch != null -> {
                    val level = headingMatch.groupValues[1].length
                    val prefixLen = line.indexOf('#') + level + 1
                    skipRange(lineStart, (lineStart + prefixLen).coerceAtMost(lineStart + line.length))
                    i = prefixLen.coerceAtMost(line.length)
                    lineStyle = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = when (level) {
                            1 -> 22.sp
                            2 -> 19.sp
                            else -> 16.5.sp
                        },
                        color = Color(0xFFF5F5F7)
                    )
                }
                checklistMatch != null -> {
                    val checked = checklistMatch.groupValues[2].equals("x", ignoreCase = true)
                    isCheckedLine = checked
                    val prefixEnd = (line.indexOf(']') + 2).coerceAtMost(line.length)
                    val glyph = if (checked) "☑ " else "☐ "
                    replaceRange(
                        lineStart,
                        lineStart + prefixEnd,
                        glyph,
                        SpanStyle(
                            color = if (checked) Color(0xFF4ADE80) else Color(0xFF60A5FA),
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    i = prefixEnd
                    if (checked) {
                        lineStyle = SpanStyle(
                            color = Color(0xFFA1A1AA),
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }
                line.trimStart().startsWith("> ") -> {
                    val prefixEnd = line.indexOf('>') + 2
                    replaceRange(
                        lineStart,
                        (lineStart + prefixEnd).coerceAtMost(lineStart + line.length),
                        "│ ",
                        SpanStyle(color = Color(0xFF71717A), fontWeight = FontWeight.Bold)
                    )
                    i = prefixEnd.coerceAtMost(line.length)
                    lineStyle = SpanStyle(color = Color(0xFFA1A1AA), fontStyle = FontStyle.Italic)
                }
                line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") -> {
                    val bulletIdx = line.indexOfFirst { it == '-' || it == '*' }
                    val prefixEnd = (bulletIdx + 2).coerceAtMost(line.length)
                    replaceRange(
                        lineStart,
                        lineStart + prefixEnd,
                        "• ",
                        SpanStyle(color = Color(0xFFA1A1AA), fontWeight = FontWeight.Bold)
                    )
                    i = prefixEnd
                }
            }

            if (lineStyle != null) {
                builder.pushStyle(lineStyle)
            }

            while (i < line.length) {
                when {
                    line.startsWith("**", i) -> {
                        val close = line.indexOf("**", i + 2)
                        if (close != -1 && close > i + 2) {
                            skipRange(lineStart + i, lineStart + i + 2)
                            for (k in (i + 2) until close) {
                                emitChar(
                                    lineStart + k,
                                    line[k],
                                    SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFFF5F5F7))
                                )
                            }
                            skipRange(lineStart + close, lineStart + close + 2)
                            i = close + 2
                        } else {
                            emitChar(lineStart + i, line[i])
                            i++
                        }
                    }
                    line.startsWith("~~", i) -> {
                        val close = line.indexOf("~~", i + 2)
                        if (close != -1 && close > i + 2) {
                            skipRange(lineStart + i, lineStart + i + 2)
                            for (k in (i + 2) until close) {
                                emitChar(
                                    lineStart + k,
                                    line[k],
                                    SpanStyle(
                                        textDecoration = TextDecoration.LineThrough,
                                        color = Color(0xFFA1A1AA)
                                    )
                                )
                            }
                            skipRange(lineStart + close, lineStart + close + 2)
                            i = close + 2
                        } else {
                            emitChar(lineStart + i, line[i])
                            i++
                        }
                    }
                    line[i] == '`' -> {
                        val close = line.indexOf('`', i + 1)
                        if (close != -1 && close > i + 1) {
                            skipRange(lineStart + i, lineStart + i + 1)
                            for (k in (i + 1) until close) {
                                emitChar(
                                    lineStart + k,
                                    line[k],
                                    SpanStyle(
                                        fontFamily = FontFamily.Monospace,
                                        background = Color(0xFF1F2026),
                                        color = Color(0xFFE4E4E7)
                                    )
                                )
                            }
                            skipRange(lineStart + close, lineStart + close + 1)
                            i = close + 1
                        } else {
                            emitChar(lineStart + i, line[i])
                            i++
                        }
                    }
                    line[i] == '*' && !(i + 1 < line.length && line[i + 1] == '*') -> {
                        var searchFrom = i + 1
                        var close = -1
                        while (searchFrom < line.length) {
                            val cand = line.indexOf('*', searchFrom)
                            if (cand == -1) break
                            if (cand + 1 < line.length && line[cand + 1] == '*') {
                                searchFrom = cand + 2
                            } else {
                                close = cand
                                break
                            }
                        }
                        if (close != -1 && close > i + 1) {
                            skipRange(lineStart + i, lineStart + i + 1)
                            for (k in (i + 1) until close) {
                                emitChar(
                                    lineStart + k,
                                    line[k],
                                    SpanStyle(fontStyle = FontStyle.Italic)
                                )
                            }
                            skipRange(lineStart + close, lineStart + close + 1)
                            i = close + 1
                        } else {
                            emitChar(lineStart + i, line[i])
                            i++
                        }
                    }
                    else -> {
                        emitChar(lineStart + i, line[i])
                        i++
                    }
                }
            }

            if (lineStyle != null) {
                builder.pop()
            }

            if (lineIdx < lines.lastIndex) {
                emitChar(lineStart + line.length, '\n')
            }
            lineStart += line.length + 1
        }

        val annotated = builder.toAnnotatedString()
        origToTrans[raw.length] = annotated.length
        transToOrig.add(raw.length)

        val transToOrigArr = transToOrig.toIntArray()
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, raw.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrigArr[offset.coerceIn(0, annotated.length)]
            }
        }
        return TransformedText(annotated, mapping)
    }

    fun highlightForEditor(raw: String): AnnotatedString = transformForEditor(raw).text
}

class MarkdownVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return MarkdownParser.transformForEditor(text.text)
    }
}
