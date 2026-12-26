package io.github.scribbletime.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupJsonTest {

    @Test
    fun roundTrip() {
        val notes = listOf(
            Entry(date = "2026-12-19", time = 9 * 60, text = "Morning", mood = 3, tags = listOf("Work"), createdAt = 1, updatedAt = 2),
            Entry(date = "2026-12-19", time = 21 * 60, text = "Evening", mood = 5, photos = listOf("a.jpg"), starred = true, createdAt = 3, updatedAt = 4),
        )
        val decoded = BackupJson.decode(BackupJson.encode(notes))
        assertEquals(notes, decoded)
    }

    @Test
    fun readsVersion1Files() {
        val v1 = """{"format":"scribbletime-backup","version":1,"entries":[
            {"date":"2026-12-01","text":"Old note","mood":4,"updatedAt":1234}]}"""
        val note = BackupJson.decode(v1).single()
        assertEquals("2026-12-01", note.date)
        assertEquals(12 * 60, note.time)
        assertEquals(1234L, note.createdAt) // identity falls back to updatedAt
        assertEquals(emptyList<String>(), note.tags)
        assertEquals(false, note.starred) // older files have no stars
    }
}
