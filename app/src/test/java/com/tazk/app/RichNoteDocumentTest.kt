package com.tazk.app.domain

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RichNoteDocumentTest {

    @Test
    fun `round trip markdown to rich state and back has zero raw markers in display text`() {
        val md = "# Titulo\nTexto **negrito** e *italico* com ~~riscado~~ e `code`\n- [ ] Item 1\n- [x] Item 2\n> Citacao\n- Lista"
        val rich = RichNoteCodec.fromMarkdown(md)
        val display = rich.field.text

        assertFalse(display.contains("# "))
        assertFalse(display.contains("**"))
        assertFalse(display.contains("~~"))
        assertFalse(display.contains("`"))
        assertTrue(display.contains("☐ Item 1"))
        assertTrue(display.contains("☑ Item 2"))
        assertTrue(display.contains("│ Citacao"))
        assertTrue(display.contains("• Lista"))

        val serialized = RichNoteCodec.toMarkdown(rich)
        assertEquals(md, serialized)
    }

    @Test
    fun `toggling bold with no selection activates bold for next typed chars without inserting stars`() {
        var state = RichNoteState(field = TextFieldValue("Ola ", TextRange(4)))
        state = RichNoteCodec.toggleInlineFormat(state, InlineFormat.BOLD)
        assertTrue(InlineFormat.BOLD in state.activeFormats)

        state = RichNoteCodec.applyTextChange(state, TextFieldValue("Ola mundo", TextRange(9)))
        assertEquals("Ola mundo", state.field.text)
        assertEquals("Ola **mundo**", RichNoteCodec.toMarkdown(state))
    }

    @Test
    fun `toggling heading applies H1 without inserting hash characters`() {
        var state = RichNoteState(field = TextFieldValue("Plano", TextRange(5)))
        state = RichNoteCodec.toggleHeading(state, HeadingLevel.H1)
        assertEquals("Plano", state.field.text)
        assertEquals("# Plano", RichNoteCodec.toMarkdown(state))
    }
}
