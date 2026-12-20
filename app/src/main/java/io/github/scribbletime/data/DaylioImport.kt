package io.github.scribbletime.data

import java.time.LocalDate

/**
 * Parses a Daylio CSV export (Daylio → More → Export entries → CSV).
 * Expected columns: full_date, date, weekday, time, mood, activities, note_title, note.
 * Every Daylio row becomes one Scribbletime note with its own time, mood and tags.
 *
 * Pure Kotlin, so it is covered by unit tests.
 */
object DaylioImport {

    private val moodWords = mapOf(
        "rad" to 5, "great" to 5, "awesome" to 5,
        "good" to 4,
        "meh" to 3, "okay" to 3, "ok" to 3, "neutral" to 3,
        "bad" to 2,
        "awful" to 1, "terrible" to 1,
    )

    fun parse(csv: String): List<Entry> {
        val rows = Csv.parse(csv.removePrefix("\uFEFF"))
        if (rows.isEmpty()) return emptyList()
        val header = rows.first().map { it.trim().lowercase() }
        fun col(name: String) = header.indexOf(name)
        val iDate = col("full_date")
        require(iDate >= 0) { "not a Daylio CSV export (no full_date column)" }
        val iTime = col("time")
        val iMood = col("mood")
        val iActs = col("activities")
        val iTitle = col("note_title")
        val iNote = col("note")

        return rows.drop(1).mapNotNull { row ->
            val date = row.getOrNull(iDate)?.trim()?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: return@mapNotNull null
            val time = parseTime(row.getOrNull(iTime).orEmpty())
            Entry(
                date = date.toString(),
                time = time,
                text = listOf(row.getOrNull(iTitle), row.getOrNull(iNote))
                    .map { cleanNote(it.orEmpty()) }
                    .filter { it.isNotBlank() }
                    .joinToString("\n"),
                mood = moodWords[row.getOrNull(iMood)?.trim()?.lowercase()] ?: 0,
                tags = row.getOrNull(iActs).orEmpty().split("|").map { it.trim() }.filter { it.isNotEmpty() },
            )
        }
    }

    /** "21:10", "9:05 pm", "09:05 AM" → minutes after midnight; 12:00 if unreadable. */
    fun parseTime(raw: String): Int {
        val m = Regex("""(\d{1,2}):(\d{2})\s*([aApP][mM])?""").find(raw.trim()) ?: return 12 * 60
        var h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        val ampm = m.groupValues[3].lowercase()
        if (ampm == "pm" && h < 12) h += 12
        if (ampm == "am" && h == 12) h = 0
        return (h.coerceIn(0, 23) * 60 + min.coerceIn(0, 59))
    }

/** Daylio notes may contain simple HTML. */
    private fun cleanNote(s: String): String =
        s.replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
}

/** Minimal RFC 4180 CSV reader: quoted fields, escaped quotes, newlines inside quotes. */
object Csv {
    fun parse(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        quoted = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> quoted = true
                    ',' -> {
                        row.add(field.toString())
                        field.clear()
                    }
                    '\r' -> Unit
                    '\n' -> {
                        row.add(field.toString())
                        field.clear()
                        if (row.any { it.isNotEmpty() }) rows.add(row)
                        row = mutableListOf()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }
        row.add(field.toString())
        if (row.any { it.isNotEmpty() }) rows.add(row)
        return rows
    }
}
