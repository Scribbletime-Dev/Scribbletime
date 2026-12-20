package io.github.scribbletime.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DaylioImportTest {

    private val csv = "\uFEFF" + """
full_date,date,weekday,time,mood,activities,note_title,note
2026-12-19,December 19,Saturday,21:10,good,"Sport | Friends",,"Gym, then pizza<br>Great evening"
2026-12-19,December 19,Saturday,9:00 am,meh,Work,Morning,"Slow start"
2026-12-18,December 18,Friday,10:30 pm,awful,,,"Bad ""day"" really"
2026-12-17,December 17,Wednesday,20:00,custom mood,Music,,
""".trimStart()

    @Test
    fun everyRowBecomesANote() {
        val notes = DaylioImport.parse(csv)
        assertEquals(4, notes.size)

        val evening = notes[0]
        assertEquals("2026-12-19", evening.date)
        assertEquals(21 * 60 + 10, evening.time)
        assertEquals(4, evening.mood)
        assertEquals(listOf("Sport", "Friends"), evening.tags)
        assertEquals("Gym, then pizza\nGreat evening", evening.text)

        val morning = notes[1]
        assertEquals(9 * 60, morning.time)
        assertEquals(3, morning.mood)
        assertEquals("Morning\nSlow start", morning.text)

        val friday = notes[2]
        assertEquals(22 * 60 + 30, friday.time)
        assertEquals(1, friday.mood)
        assertEquals("Bad \"day\" really", friday.text)

        assertEquals(0, notes[3].mood) // unknown custom mood
        assertEquals(listOf("Music"), notes[3].tags)
    }

    @Test
    fun parseTimeHandles12And24Hour() {
        assertEquals(0, DaylioImport.parseTime("12:00 AM"))
        assertEquals(12 * 60, DaylioImport.parseTime("12:00 pm"))
        assertEquals(13 * 60 + 5, DaylioImport.parseTime("1:05 PM"))
        assertEquals(7 * 60 + 45, DaylioImport.parseTime("07:45"))
        assertEquals(12 * 60, DaylioImport.parseTime("?"))
    }

    @Test
    fun csvHandlesQuotesAndNewlines() {
        val rows = Csv.parse("a,b\n\"x, y\",\"line1\nline2\"\n")
        assertEquals(listOf(listOf("a", "b"), listOf("x, y", "line1\nline2")), rows)
    }
}
