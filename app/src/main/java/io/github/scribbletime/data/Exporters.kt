package io.github.scribbletime.data

import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val MOOD_NAMES = mapOf(1 to "Awful", 2 to "Bad", 3 to "Okay", 4 to "Good", 5 to "Great")

private fun Entry.metaLine(): String =
    listOfNotNull(
        "★".takeIf { starred },
        MOOD_NAMES[mood]?.let { "Mood: $it" },
        tags.takeIf { it.isNotEmpty() }?.joinToString(", ", prefix = "Tags: "),
    ).joinToString(" · ")

private fun dayTitle(date: String): String =
    java.time.LocalDate.parse(date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))

private fun Entry.timeLabel(): String = localTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

/** Notes grouped by day, oldest day first, notes in time order. */
private fun List<Entry>.byDay(): List<Pair<String, List<Entry>>> =
    sortedWith(compareBy({ it.date }, { it.time }, { it.createdAt }))
        .groupBy { it.date }
        .toList()

object MarkdownExport {
    fun write(entries: List<Entry>, out: OutputStream) {
        val text = buildString {
            append("# Scribbletime\n\n")
            entries.byDay().forEach { (date, notes) ->
                append("## ").append(dayTitle(date)).append("\n\n")
                notes.forEach { e ->
                    append("### ").append(e.timeLabel()).append("\n\n")
                    e.metaLine().takeIf { it.isNotEmpty() }?.let { append("*").append(it).append("*\n\n") }
                    if (e.text.isNotBlank()) append(e.text.trim()).append("\n\n")
                    if (e.photos.isNotEmpty()) append("_").append(e.photos.size).append(" photo(s) in the app_\n\n")
                }
            }
        }
        out.write(text.toByteArray())
    }
}

/** A4 PDF of all entries, oldest first, with page breaks inside long entries. */
object PdfExport {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 48

    fun write(entries: List<Entry>, out: OutputStream) {
        val writer = Writer()
        writer.paragraph("Scribbletime", writer.titlePaint, after = 18)
        entries.byDay().forEach { (date, notes) ->
            writer.paragraph(dayTitle(date), writer.headPaint, after = 6)
            notes.forEach { e ->
                val meta = listOf(e.timeLabel(), e.metaLine()).filter { it.isNotEmpty() }.joinToString(" · ")
                writer.paragraph(meta, writer.metaPaint, after = 4)
                if (e.text.isNotBlank()) writer.paragraph(e.text.trim(), writer.bodyPaint, after = 0)
                writer.gap(12)
            }
            writer.gap(12)
        }
        writer.finish(out)
    }

    private class Writer {
        val titlePaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = 24f; typeface = Typeface.DEFAULT_BOLD }
        val headPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
        val metaPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = 10f; color = 0xFF666666.toInt() }
        val bodyPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = 11f; typeface = Typeface.SERIF }

        private val doc = PdfDocument()
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        private var y = 0f
        private val width = PAGE_W - 2 * MARGIN
        private val bottom = (PAGE_H - MARGIN).toFloat()

        init {
            newPage()
        }

        private fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            y = MARGIN.toFloat()
        }

        fun gap(px: Int) {
            y += px
            if (y > bottom) newPage()
        }

        fun paragraph(text: String, paint: TextPaint, after: Int) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.2f)
                .build()
            var line = 0
            while (line < layout.lineCount) {
                val top = layout.getLineTop(line)
                var end = line
                while (end < layout.lineCount && y + (layout.getLineBottom(end) - top) <= bottom) end++
                if (end == line) {
                    if (y > MARGIN) {
                        newPage()
                        continue
                    }
                    end = line + 1 // a single line taller than a page: draw it anyway
                }
                val canvas = page!!.canvas
                val drawnHeight = layout.getLineBottom(end - 1) - top
                canvas.save()
                canvas.translate(MARGIN.toFloat(), y - top)
                canvas.clipRect(0, top, width, top + drawnHeight)
                layout.draw(canvas)
                canvas.restore()
                y += drawnHeight
                line = end
                if (line < layout.lineCount) newPage()
            }
            gap(after)
        }

        fun finish(out: OutputStream) {
            page?.let { doc.finishPage(it) }
            page = null
            doc.writeTo(out)
            doc.close()
        }
    }
}
