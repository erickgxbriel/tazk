package com.tazk.app.ui.notes

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.tazk.app.domain.RichNoteCodec
import java.io.OutputStream

object NotePdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 48
    private const val MARGIN_Y = 52
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2

    fun export(title: String, markdownContent: String, out: OutputStream) {
        val doc = PdfDocument()
        val plainBody = RichNoteCodec.fromMarkdown(markdownContent).field.text

        val titlePaint = TextPaint().apply {
            color = Color.BLACK
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = TextPaint().apply {
            color = Color.rgb(34, 34, 38)
            textSize = 12f
            isAntiAlias = true
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_Y.toFloat()

        if (title.isNotBlank()) {
            val titleLayout = StaticLayout.Builder
                .obtain(title.trim(), 0, title.trim().length, titlePaint, CONTENT_WIDTH)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            canvas.save()
            canvas.translate(MARGIN_X.toFloat(), y)
            titleLayout.draw(canvas)
            canvas.restore()
            y += titleLayout.height + 18f
        }

        val paragraphs = plainBody.split('\n')
        for (para in paragraphs) {
            val lineText = if (para.isEmpty()) " " else para
            val layout = StaticLayout.Builder
                .obtain(lineText, 0, lineText.length, bodyPaint, CONTENT_WIDTH)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.15f)
                .build()

            if (y + layout.height > PAGE_HEIGHT - MARGIN_Y) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN_Y.toFloat()
            }

            canvas.save()
            canvas.translate(MARGIN_X.toFloat(), y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 4f
        }

        doc.finishPage(page)
        doc.writeTo(out)
        doc.close()
    }
}
