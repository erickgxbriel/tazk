package com.tazk.app

import com.tazk.app.domain.MarkdownBlock
import com.tazk.app.domain.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun `parses headings checklists quotes bullets code blocks and paragraphs`() {
        val md = """
            # Plano v0.5
            Texto com **negrito**, *italico* e `codigo`.
            - [ ] Criar parser
            - [x] Validar testes
            - Item normal
            > Nota importante
            ```
            val x = 1
            ```
        """.trimIndent()

        val blocks = MarkdownParser.parseBlocks(md)

        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertEquals(1, (blocks[0] as MarkdownBlock.Heading).level)
        assertTrue(blocks[1] is MarkdownBlock.Paragraph)
        assertTrue(blocks[2] is MarkdownBlock.ChecklistItem)
        assertEquals(false, (blocks[2] as MarkdownBlock.ChecklistItem).checked)
        assertTrue(blocks[3] is MarkdownBlock.ChecklistItem)
        assertEquals(true, (blocks[3] as MarkdownBlock.ChecklistItem).checked)
        assertTrue(blocks[4] is MarkdownBlock.BulletItem)
        assertTrue(blocks[5] is MarkdownBlock.Quote)
        assertTrue(blocks[6] is MarkdownBlock.CodeBlock)
        assertEquals("val x = 1", (blocks[6] as MarkdownBlock.CodeBlock).code)
    }

    @Test
    fun `toggleChecklistLine flips unchecked and checked state preserving indentation`() {
        val md = "# Lista\n  - [ ] Item A\n- [x] Item B"
        val afterCheck = MarkdownParser.toggleChecklistLine(md, 1)
        assertEquals("# Lista\n  - [x] Item A\n- [x] Item B", afterCheck)

        val afterUncheck = MarkdownParser.toggleChecklistLine(afterCheck, 2)
        assertEquals("# Lista\n  - [x] Item A\n- [ ] Item B", afterUncheck)

        // Out-of-bounds or non-checklist line is a no-op
        assertEquals(afterUncheck, MarkdownParser.toggleChecklistLine(afterUncheck, 0))
        assertEquals(afterUncheck, MarkdownParser.toggleChecklistLine(afterUncheck, 99))
    }

    @Test
    fun `transformForEditor hides syntax markers and maintains monotonic offset mapping`() {
        val sample = "# Titulo\n## Sub\n**Negrito** *italico* ~~riscado~~ `code`\n- [ ] Tarefa\n- [x] Feita\n> Citacao"
        val transformed = MarkdownParser.transformForEditor(sample)
        val out = transformed.text.text
        assertTrue(out.contains("Titulo"))
        assertTrue(!out.contains("# "))
        assertTrue(!out.contains("**"))
        assertTrue(!out.contains("~~"))
        assertTrue(out.contains("☐ Tarefa"))
        assertTrue(out.contains("☑ Feita"))
        assertTrue(out.contains("│ Citacao"))

        val snippet = MarkdownParser.previewSnippet(sample)
        assertTrue(!snippet.contains("*"))
        assertTrue(!snippet.contains("#"))
        assertTrue(!snippet.contains("~~"))
        assertTrue(!snippet.contains("`"))
        assertTrue(snippet.contains("Negrito italico riscado code"))

        val mapping = transformed.offsetMapping
        var prevT = 0
        for (o in 0..sample.length) {
            val t = mapping.originalToTransformed(o)
            assertTrue("origToTrans out of bounds at $o: $t", t in 0..out.length)
            assertTrue("origToTrans not monotonic at $o: $prevT > $t", t >= prevT)
            prevT = t
        }
        var prevO = 0
        for (t in 0..out.length) {
            val o = mapping.transformedToOriginal(t)
            assertTrue("transToOrig out of bounds at $t: $o", o in 0..sample.length)
            assertTrue("transToOrig not monotonic at $t: $prevO > $o", o >= prevO)
            prevO = o
        }
    }
}
