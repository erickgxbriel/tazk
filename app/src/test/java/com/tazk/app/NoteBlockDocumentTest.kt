package com.tazk.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteBlockDocumentTest {

    @Test
    fun `round trip markdown blocks and inline formats`() {
        val md = """
            # Plano
            - [ ] Tarefa A
            - [x] Tarefa B
            1. Primeiro
            2. Segundo
            - Item
            > Citacao
            ---
            Texto **negrito** *italico* <u>sub</u> ~~risco~~ ==destaque== `code`
        """.trimIndent()

        val blocks = NoteBlockCodec.fromMarkdown(md)
        assertEquals(NoteBlockType.H1, blocks[0].type)
        assertEquals(NoteBlockType.CHECKLIST, blocks[1].type)
        assertFalse(blocks[1].checked)
        assertEquals(NoteBlockType.CHECKLIST, blocks[2].type)
        assertTrue(blocks[2].checked)
        assertEquals(NoteBlockType.NUMBERED, blocks[3].type)
        assertEquals(NoteBlockType.NUMBERED, blocks[4].type)
        assertEquals(NoteBlockType.BULLET, blocks[5].type)
        assertEquals(NoteBlockType.QUOTE, blocks[6].type)
        assertEquals(NoteBlockType.DIVIDER, blocks[7].type)
        assertEquals(NoteBlockType.PLAIN, blocks[8].type)

        assertEquals(md, NoteBlockCodec.toMarkdown(blocks))
    }

    @Test
    fun `splitOnEnter continues checklist and exits when empty`() {
        val loaded = NoteBlockCodec.fromMarkdown("- [ ] Comprar").first()
        val item = loaded.copy(field = loaded.field.copy(selection = androidx.compose.ui.text.TextRange(loaded.field.text.length)))
        val split = NoteBlockCodec.splitOnEnter(item)
        assertEquals(2, split.size)
        assertEquals(NoteBlockType.CHECKLIST, split[0].type)
        assertEquals(NoteBlockType.CHECKLIST, split[1].type)
        assertEquals("", split[1].field.text)

        val exited = NoteBlockCodec.splitOnEnter(split[1])
        assertEquals(1, exited.size)
        assertEquals(NoteBlockType.PLAIN, exited[0].type)
    }
}
