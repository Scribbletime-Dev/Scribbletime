package io.github.scribbletime.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

/**
 * A small Markdown subset for diary text:
 * `# Heading`, `## Subheading`, `- bullet`, `- [ ] task`, `- [x] done`, `**bold**`, `*italic*` / `_italic_`.
 * Entries stay plain text in the database, so they remain readable in any export.
 */
object Markdown {
    private val inlinePattern = Regex("""\*\*(.+?)\*\*|\*(.+?)\*|_(.+?)_""")

    fun render(text: String): AnnotatedString = buildAnnotatedString {
        text.lines().forEachIndexed { i, raw ->
            if (i > 0) append("\n")
            when {
                raw.startsWith("## ") ->
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp)) { appendInline(raw.removePrefix("## ")) }
                raw.startsWith("# ") ->
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 21.sp)) { appendInline(raw.removePrefix("# ")) }
                raw.startsWith("- [ ] ") -> {
                    append("☐ ")
                    appendInline(raw.removePrefix("- [ ] "))
                }
                raw.startsWith("- [x] ", ignoreCase = true) -> {
                    append("☑ ")
                    appendInline(raw.substring(6))
                }
                raw.startsWith("- ") || raw.startsWith("* ") -> {
                    append("•  ")
                    appendInline(raw.substring(2))
                }
                else -> appendInline(raw)
            }
        }
    }

    private fun AnnotatedString.Builder.appendInline(line: String) {
        var last = 0
        for (m in inlinePattern.findAll(line)) {
            append(line.substring(last, m.range.first))
            val bold = m.groups[1]?.value
            val italic = m.groups[2]?.value ?: m.groups[3]?.value
            if (bold != null) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
            } else if (italic != null) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(italic) }
            }
            last = m.range.last + 1
        }
        append(line.substring(last))
    }

    /** Markdown markers removed, for previews and snippets. */
    fun plain(text: String): String =
        text.lines().joinToString("\n") { line ->
            line.removePrefix("## ").removePrefix("# ")
                .replace(Regex("""^- \[[ xX]] """), "")
                .replace(Regex("""^[-*] """), "")
        }.replace(inlinePattern) { it.groups[1]?.value ?: it.groups[2]?.value ?: it.groups[3]?.value ?: "" }
}
